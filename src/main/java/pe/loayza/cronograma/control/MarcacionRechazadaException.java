package pe.loayza.cronograma.control;

/** Único caso en que una marcación se rechaza de plano: superar el límite diario. */
public class MarcacionRechazadaException extends RuntimeException {
    public MarcacionRechazadaException(String mensaje) {
        super(mensaje);
    }
}
