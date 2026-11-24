package pe.loayza.cronograma.vista.comando;

import java.time.Instant;

import pe.loayza.cronograma.datos.MarcacionRepositorio;
import pe.loayza.cronograma.modelo.Horas;
import pe.loayza.cronograma.modelo.Marcacion;

/** Comando concreto: corrige la hora (p. ej. una salida que no se marcó a tiempo). */
public class CorregirHora extends AccionSobreMarcacion {

    private final Instant nuevaHora;

    public CorregirHora(MarcacionRepositorio marcaciones, long marcacionId, Instant nuevaHora) {
        super(marcaciones, marcacionId);
        this.nuevaHora = nuevaHora;
    }

    @Override public String tipo() { return "CORREGIR_HORA"; }

    @Override
    public String descripcion() {
        String antes = recuerdo == null ? "?" : Horas.legible(recuerdo.horaServidor());
        return "Corrigió la hora de la marcación #" + marcacionId + ": " + antes + " → "
                + (nuevaHora == null ? "?" : Horas.legible(nuevaHora));
    }

    @Override
    protected void aplicar(Marcacion m) {
        m.corregirHora(nuevaHora);
    }
}
