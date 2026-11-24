package pe.loayza.cronograma.control;

import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.security.SecureRandom;
import java.time.Instant;
import java.util.Base64;
import java.util.Map;

import javax.imageio.ImageIO;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.google.zxing.BarcodeFormat;
import com.google.zxing.EncodeHintType;
import com.google.zxing.WriterException;
import com.google.zxing.common.BitMatrix;
import com.google.zxing.qrcode.QRCodeWriter;

import pe.loayza.cronograma.config.ReglasNegocio;
import pe.loayza.cronograma.datos.DispositivoRepositorio;
import pe.loayza.cronograma.modelo.FirmaDeDispositivo;

/**
 * Activación de celulares sin IMEI: la administradora genera un código de un solo uso
 * (con su QR), el celular lo canjea enviando su llave pública, y desde entonces firma
 * cada marcación con su llave privada no exportable.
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

    /** QR como imagen PNG en base64, lista para un <img src="data:...">. */
    public String qrComoDataUri(String texto) {
        try {
            BitMatrix m = new QRCodeWriter().encode(texto, BarcodeFormat.QR_CODE, 320, 320,
                    Map.of(EncodeHintType.MARGIN, 1));
            BufferedImage img = new BufferedImage(m.getWidth(), m.getHeight(), BufferedImage.TYPE_INT_RGB);
            for (int x = 0; x < m.getWidth(); x++) {
                for (int y = 0; y < m.getHeight(); y++) {
                    img.setRGB(x, y, m.get(x, y) ? 0x000000 : 0xFFFFFF);
                }
            }
            ByteArrayOutputStream out = new ByteArrayOutputStream();
            ImageIO.write(img, "png", out);
            return "data:image/png;base64," + Base64.getEncoder().encodeToString(out.toByteArray());
        } catch (WriterException | IOException e) {
            throw new IllegalStateException("No se pudo generar el QR", e);
        }
    }
}
