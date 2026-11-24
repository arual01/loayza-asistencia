package pe.loayza.cronograma.modelo.estado;

import java.time.Instant;

import pe.loayza.cronograma.modelo.Marcacion;

/**
 * Alguna verificación dudó. NO cuenta en el cronograma hasta que la administradora decida.
 * «Rechazar es peor que revisar»: nada sospechoso se descarta ni se acepta en silencio.
 */
public final class EstadoEnRevision implements EstadoMarcacion {

    public static final EstadoEnRevision INSTANCIA = new EstadoEnRevision();
    private EstadoEnRevision() { }

    @Override public String nombre() { return "EN_REVISION"; }
    @Override public boolean cuentaEnCronograma() { return false; }

    @Override public void aprobar(Marcacion m) { m.cambiarEstado(EstadoAprobada.INSTANCIA); }
    @Override public void rechazar(Marcacion m) { m.cambiarEstado(EstadoRechazada.INSTANCIA); }
    @Override public void corregirHora(Marcacion m, Instant h) { m.asignarHora(h); }
}
