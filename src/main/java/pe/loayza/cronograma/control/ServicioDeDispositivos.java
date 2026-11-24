package pe.loayza.cronograma.control;

import java.security.SecureRandom;
import java.time.Instant;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import pe.loayza.cronograma.config.ReglasNegocio;
import pe.loayza.cronograma.datos.DispositivoRepositorio;
import pe.loayza.cronograma.modelo.FirmaDeDispositivo;

/**
 * Activación de celulares sin IMEI: la administradora genera un código de un solo uso
 * (con su QR, ver {@code GeneradorQR}), el celular lo canjea enviando su llave pública, y
 * desde entonces firma cada marcación con su llave privada no exportable.
 */
@Service
public class ServicioDeDispositivos {

    private static final SecureRandom AZAR = new SecureRandom();

    private final DispositivoRepositorio dispositivos;
    private final ReglasNegocio reglas;

    public ServicioDeDispositivos(DispositivoRepositorio dispositivos, ReglasNegocio reglas) {
        this.dispositivos = dispositivos;
        this.reglas = reglas;
    }

    public String generarCodigo(String etiqueta) {
        String codigo = String.format("%06d", AZAR.nextInt(1_000_000));
        dispositivos.crearCodigo(codigo, etiqueta == null ? "" : etiqueta.trim(), Instant.now().plus(reglas.vidaActivacion()));
        return codigo;
    }

    @Transactional
    public int activar(String codigo, String clavePublica) {
        if (!FirmaDeDispositivo.esClaveValida(clavePublica)) {
            throw new IllegalArgumentException("La llave del celular no es válida");
        }
        String etiqueta = dispositivos.consumirCodigo(codigo == null ? "" : codigo.trim())
                .orElseThrow(() -> new IllegalArgumentException("El código venció o ya se usó. Pide uno nuevo."));
        return dispositivos.insertar(clavePublica, etiqueta.isBlank() ? "Celular" : etiqueta);
    }
}
