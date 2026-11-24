package pe.loayza.cronograma.modelo.estado;

/** Traduce el nombre guardado en la base de datos al objeto estado correspondiente. */
public final class Estados {

    private Estados() { }

    public static EstadoMarcacion desde(String nombre) {
        return switch (nombre) {
            case "REGISTRADA" -> EstadoRegistrada.INSTANCIA;
            case "EN_REVISION" -> EstadoEnRevision.INSTANCIA;
            case "APROBADA" -> EstadoAprobada.INSTANCIA;
            case "RECHAZADA" -> EstadoRechazada.INSTANCIA;
            default -> throw new IllegalArgumentException("Estado desconocido: " + nombre);
        };
    }
}
