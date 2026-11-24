package pe.loayza.cronograma.modelo.estado;

/**
 * Estado final. No cuenta en el cronograma, pero NO se borra: la evidencia se conserva
 * (principio antifraude 4). Sólo se sale de aquí deshaciendo la acción (Memento).
 */
public final class EstadoRechazada implements EstadoMarcacion {

    public static final EstadoRechazada INSTANCIA = new EstadoRechazada();
    private EstadoRechazada() { }

    @Override public String nombre() { return "RECHAZADA"; }
    @Override public boolean cuentaEnCronograma() { return false; }
}
