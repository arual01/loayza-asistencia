package pe.loayza.cronograma.vista.comando;

import pe.loayza.cronograma.datos.MarcacionRepositorio;
import pe.loayza.cronograma.modelo.Marcacion;

/** Comando concreto: rechaza la marcación. No la borra — la evidencia se conserva. */
public class RechazarMarcacion extends AccionSobreMarcacion {

    public RechazarMarcacion(MarcacionRepositorio marcaciones, long marcacionId) {
        super(marcaciones, marcacionId);
    }

    @Override public String tipo() { return "RECHAZAR"; }
    @Override public String descripcion() { return "Rechazó la marcación #" + marcacionId; }

    @Override
    protected void aplicar(Marcacion m) {
        m.rechazar();
    }
}
