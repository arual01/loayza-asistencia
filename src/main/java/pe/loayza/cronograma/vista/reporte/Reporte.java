package pe.loayza.cronograma.vista.reporte;

/**
 * Patrón BRIDGE — la «Abstracción» — capa Vista.
 *
 * Decide QUÉ se reporta y en qué orden; delega el CÓMO se escribe en el
 * {@link FormatoSalida} que recibe (el «puente»). Reporte y formato varían de forma
 * independiente: un reporte nuevo funciona con todos los formatos, y un formato nuevo
 * (PDF, por ejemplo) sirve para todos los reportes.
 */
public abstract class Reporte {

    protected final FormatoSalida formato;

    protected Reporte(FormatoSalida formato) {
        this.formato = formato;
    }

    /** Método plantilla: construir el contenido y cerrar el archivo. */
    public final byte[] generar() {
        construir();
        return formato.terminar();
    }

    protected abstract void construir();

    protected abstract String nombreBase();

    public String nombreArchivo() {
        return nombreBase() + "." + formato.extension();
    }

    public String tipoContenido() {
        return formato.tipoContenido();
    }
}
