package pe.loayza.cronograma.control.canal;

import org.springframework.stereotype.Component;

import pe.loayza.cronograma.modelo.estado.EstadoAprobada;
import pe.loayza.cronograma.modelo.estado.EstadoEnRevision;
import pe.loayza.cronograma.modelo.estado.PoliticaDeEstado;
import pe.loayza.cronograma.modelo.verificacion.Verificacion;
import pe.loayza.cronograma.modelo.verificacion.VerificacionCompuesta;
import pe.loayza.cronograma.modelo.verificacion.VerificacionConEvidencia;
import pe.loayza.cronograma.modelo.verificacion.VerificacionSecuencia;
import pe.loayza.cronograma.modelo.verificacion.VerificacionTrabajadoraValidada;
import pe.loayza.cronograma.modelo.verificacion.Veredicto;

/**
 * Fábrica concreta: la familia del canal MANUAL (la administradora registra porque la
 * trabajadora no pudo marcar). No hay foto, celular ni GPS que verificar: sólo identidad y
 * coherencia de entrada/salida. Como la administradora responde por el registro, queda
 * APROBADA salvo una falla grave (p. ej. trabajadora dada de baja).
 */
@Component("canalManual")
public class CanalManual implements FabricaDeCanal {

    @Override
    public String origen() {
        return "MANUAL";
    }

    @Override
    public Verificacion crearVerificaciones() {
        return new VerificacionCompuesta("Registro manual")
                .agregar(new VerificacionConEvidencia(new VerificacionTrabajadoraValidada()))
                .agregar(new VerificacionConEvidencia(new VerificacionSecuencia()));
    }

    @Override
    public PoliticaDeEstado crearPoliticaDeEstado() {
        return v -> v == Veredicto.FALLA ? EstadoEnRevision.INSTANCIA : EstadoAprobada.INSTANCIA;
    }
}
