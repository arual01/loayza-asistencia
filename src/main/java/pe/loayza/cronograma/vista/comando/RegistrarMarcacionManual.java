package pe.loayza.cronograma.vista.comando;

import pe.loayza.cronograma.datos.MarcacionRepositorio;
import pe.loayza.cronograma.modelo.Marcacion;
import pe.loayza.cronograma.modelo.memento.RecuerdoDeMarcacion;

/**
 * Comando concreto: la trabajadora no pudo marcar (sin batería, sin señal) y la
 * administradora registra la marcación a mano. Queda como origen MANUAL —nunca se
 * confunde con una marcación verificada— y con rastro de quién la hizo.
 *
 * Deshacer no la borra: la anula (RECHAZADA), conservando el registro.
 */
public class RegistrarMarcacionManual extends AccionSobreMarcacion {

    private final Marcacion nueva;
    private final String motivo;

    public RegistrarMarcacionManual(MarcacionRepositorio marcaciones, Marcacion nueva, String motivo) {
        super(marcaciones, 0);
        this.nueva = nueva;
        this.motivo = motivo;
    }

    /** Reconstrucción desde el historial, sólo para deshacer. */
    RegistrarMarcacionManual(MarcacionRepositorio marcaciones, long marcacionId) {
        super(marcaciones, marcacionId);
        this.nueva = null;
        this.motivo = "";
    }

    @Override public String tipo() { return "REGISTRO_MANUAL"; }

    @Override
    public String descripcion() {
        String base = "Registró a mano la marcación #" + marcacionId;
        return motivo == null || motivo.isBlank() ? base : base + " — " + motivo;
    }

    @Override
    public void ejecutar() {
        marcaciones.insertar(nueva);
        this.marcacionId = nueva.id();
        // Al deshacer, la marcación queda anulada (no se borra).
        this.recuerdo = new RecuerdoDeMarcacion(nueva.id(), "RECHAZADA", nueva.horaServidor(), true);
    }

    @Override
    protected void aplicar(Marcacion m) {
        // No aplica: este comando crea en vez de modificar.
    }
}
