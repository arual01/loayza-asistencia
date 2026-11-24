package pe.loayza.cronograma.modelo.memento;

import java.time.Instant;

/**
 * Patrón MEMENTO — capa Vista (soporte del deshacer de la administradora).
 *
 * Instantánea inmutable del estado de una marcación ANTES de una intervención.
 *  - Originador: {@code Marcacion} (crea y restaura el recuerdo).
 *  - Cuidador:   {@code GestorDeAcciones} (lo guarda en la base de datos sin mirar dentro).
 */
public record RecuerdoDeMarcacion(Long marcacionId, String estado, Instant horaServidor, boolean intervenida) {

    /** Forma compacta para guardarlo en la tabla accion_admin. */
    public String serializar() {
        return marcacionId + "|" + estado + "|" + horaServidor.toEpochMilli() + "|" + intervenida;
    }

    public static RecuerdoDeMarcacion deserializar(String texto) {
        String[] p = texto.split("\\|");
        return new RecuerdoDeMarcacion(Long.parseLong(p[0]), p[1],
                Instant.ofEpochMilli(Long.parseLong(p[2])), Boolean.parseBoolean(p[3]));
    }
}
