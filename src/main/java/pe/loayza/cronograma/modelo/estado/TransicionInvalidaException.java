package pe.loayza.cronograma.modelo.estado;

public class TransicionInvalidaException extends RuntimeException {
    public TransicionInvalidaException(String estado, String accion) {
        super("No se puede " + accion + " una marcación en estado " + estado);
    }
}
