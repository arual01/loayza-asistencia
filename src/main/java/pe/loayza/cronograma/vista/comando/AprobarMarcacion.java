package pe.loayza.cronograma.vista.comando;

import pe.loayza.cronograma.datos.MarcacionRepositorio;
import pe.loayza.cronograma.modelo.Marcacion;

/** Comando concreto: la administradora revisó la evidencia y aprueba. */
public class AprobarMarcacion extends AccionSobreMarcacion {

    public AprobarMarcacion(MarcacionRepositorio marcaciones, long marcacionId) {
        super(marcaciones, marcacionId);
    }

    @Override public String tipo() { return "APROBAR"; }
    @Override public String descripcion() { return "Aprobó la marcación #" + marcacionId; }

    @Override
    protected void aplicar(Marcacion m) {
        m.aprobar();
    }
}
