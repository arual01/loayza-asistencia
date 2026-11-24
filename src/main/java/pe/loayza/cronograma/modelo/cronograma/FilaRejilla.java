package pe.loayza.cronograma.modelo.cronograma;

/** Una fila del cronograma: una trabajadora y lo que pasó cada día de la semana. */
public class FilaRejilla {

    private final int trabajadoraId;
    private final String nombre;
    private final String rol;
    private final String[] celdas;

    public FilaRejilla(int trabajadoraId, String nombre, String rol) {
        this(trabajadoraId, nombre, rol, new String[] {"", "", "", "", "", "", ""});
    }

    private FilaRejilla(int trabajadoraId, String nombre, String rol, String[] celdas) {
        this.trabajadoraId = trabajadoraId;
        this.nombre = nombre;
        this.rol = rol;
        this.celdas = celdas;
    }

    FilaRejilla copiar() {
        return new FilaRejilla(trabajadoraId, nombre, rol, celdas.clone());
    }

    /** Varias jornadas el mismo día (rotación) se muestran separadas por « / ». */
    public void agregarJornada(int dia, String texto) {
        celdas[dia] = celdas[dia].isEmpty() ? texto : celdas[dia] + " / " + texto;
    }

    public void ponerSiVacia(int dia, String texto) {
        if (celdas[dia].isEmpty()) celdas[dia] = texto;
    }

    public int trabajadoraId() { return trabajadoraId; }
    public String nombre() { return nombre; }
    public String rol() { return rol; }
    public String celda(int dia) { return celdas[dia]; }
    public String[] celdas() { return celdas.clone(); }
}
