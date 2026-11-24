package pe.loayza.cronograma.vista.comando;

import pe.loayza.cronograma.datos.MarcacionRepositorio;
import pe.loayza.cronograma.modelo.Marcacion;
import pe.loayza.cronograma.modelo.memento.RecuerdoDeMarcacion;

/**
 * Base de los comandos que modifican una marcación existente.
 *
 * ejecutar():  1) pide a la marcación un Memento de su estado actual,
 *              2) aplica el cambio (que el patrón State valida),
 *              3) guarda.
 * deshacer():  restaura el Memento. Todas las acciones se deshacen igual.
 */
public abstract class AccionSobreMarcacion implements AccionAdministrativa {

    protected final MarcacionRepositorio marcaciones;
    protected long marcacionId;
    protected RecuerdoDeMarcacion recuerdo;

    protected AccionSobreMarcacion(MarcacionRepositorio marcaciones, long marcacionId) {
        this.marcaciones = marcaciones;
        this.marcacionId = marcacionId;
    }

    /** El cambio concreto de cada comando. */
    protected abstract void aplicar(Marcacion m);

    @Override
    public void ejecutar() {
        Marcacion m = cargar();
        this.recuerdo = m.crearRecuerdo();   // Memento ANTES de tocar nada
        aplicar(m);
        marcaciones.actualizar(m);
    }

    @Override
    public void deshacer() {
        if (recuerdo == null) {
            throw new IllegalStateException("No hay estado previo que restaurar");
        }
        Marcacion m = cargar();
        m.restaurar(recuerdo);
        marcaciones.actualizar(m);
    }

    /** Para reconstruir el comando desde el historial guardado en la base de datos. */
    AccionSobreMarcacion conRecuerdo(RecuerdoDeMarcacion r) {
        this.recuerdo = r;
        return this;
    }

    @Override public long marcacionId() { return marcacionId; }
    @Override public RecuerdoDeMarcacion recuerdo() { return recuerdo; }

    protected Marcacion cargar() {
        return marcaciones.buscar(marcacionId)
                .orElseThrow(() -> new IllegalArgumentException("No existe la marcación " + marcacionId));
    }
}
