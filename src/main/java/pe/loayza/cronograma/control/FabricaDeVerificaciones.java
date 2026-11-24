package pe.loayza.cronograma.control;

import org.springframework.stereotype.Component;

import pe.loayza.cronograma.config.ReglasNegocio;
import pe.loayza.cronograma.datos.DispositivoRepositorio;
import pe.loayza.cronograma.datos.MarcacionRepositorio;
import pe.loayza.cronograma.datos.TokenCapturaRepositorio;
import pe.loayza.cronograma.modelo.verificacion.Verificacion;
import pe.loayza.cronograma.modelo.verificacion.VerificacionCompuesta;
import pe.loayza.cronograma.modelo.verificacion.VerificacionConEvidencia;
import pe.loayza.cronograma.modelo.verificacion.VerificacionDispositivo;
import pe.loayza.cronograma.modelo.verificacion.VerificacionFrescura;
import pe.loayza.cronograma.modelo.verificacion.VerificacionGeocerca;
import pe.loayza.cronograma.modelo.verificacion.VerificacionIntervaloMinimo;
import pe.loayza.cronograma.modelo.verificacion.VerificacionSecuencia;
import pe.loayza.cronograma.modelo.verificacion.VerificacionTrabajadoraValidada;

/**
 * Patrón FACTORY — capa Control.
 *
 * Arma el árbol antifraude (Composite) y envuelve cada hoja con su Decorator de
 * evidencia. Quien usa el árbol no sabe cómo se construye ni cuántas reglas tiene:
 * añadir una verificación es tocar SÓLO este método.
 */
@Component
public class FabricaDeVerificaciones {

    private final ReglasNegocio reglas;
    private final TokenCapturaRepositorio tokens;
    private final MarcacionRepositorio marcaciones;
    private final DispositivoRepositorio dispositivos;

    public FabricaDeVerificaciones(ReglasNegocio reglas, TokenCapturaRepositorio tokens,
                                   MarcacionRepositorio marcaciones, DispositivoRepositorio dispositivos) {
        this.reglas = reglas;
        this.tokens = tokens;
        this.marcaciones = marcaciones;
        this.dispositivos = dispositivos;
    }

    public Verificacion crearArbolAntifraude() {
        return new VerificacionCompuesta("Antifraude")
                .agregar(new VerificacionCompuesta("Tiempo")
                        .agregar(conEvidencia(new VerificacionFrescura(tokens, reglas.vidaToken())))
                        .agregar(conEvidencia(new VerificacionIntervaloMinimo(marcaciones, reglas.intervaloMinimo())))
                        .agregar(conEvidencia(new VerificacionSecuencia())))
                .agregar(new VerificacionCompuesta("Ubicación")
                        .agregar(conEvidencia(new VerificacionGeocerca(reglas.precisionMaxima()))))
                .agregar(new VerificacionCompuesta("Identidad")
                        .agregar(conEvidencia(new VerificacionDispositivo(dispositivos)))
                        .agregar(conEvidencia(new VerificacionTrabajadoraValidada())));
    }

    private static Verificacion conEvidencia(Verificacion v) {
        return new VerificacionConEvidencia(v);
    }
}
