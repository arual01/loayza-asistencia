package pe.loayza.cronograma.modelo.estado;

import java.time.Instant;

import pe.loayza.cronograma.modelo.Marcacion;

/**
 * Patrón STATE — capa Modelo.
 *
 * Cada estado de una marcación tiene su propio comportamiento. Las transiciones
 * ilegales (p. ej. aprobar algo ya RECHAZADO) son imposibles: el estado lanza
 * {@link TransicionInvalidaException} en vez de depender de un switch repetido por el código.
 *
 *   REGISTRADA ─┬─────────────────────→ RECHAZADA
 *   EN_REVISION ┼──→ APROBADA ─────────→ RECHAZADA
 *               └─────────────────────→ RECHAZADA
 */
public interface EstadoMarcacion {

    String nombre();

    /** ¿Esta marcación aparece en el cronograma? */
    boolean cuentaEnCronograma();

    default void aprobar(Marcacion m) {
        throw new TransicionInvalidaException(nombre(), "aprobar");
    }

    default void rechazar(Marcacion m) {
        throw new TransicionInvalidaException(nombre(), "rechazar");
    }

    default void corregirHora(Marcacion m, Instant nuevaHora) {
        throw new TransicionInvalidaException(nombre(), "corregir la hora");
    }
}
