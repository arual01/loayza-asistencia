package pe.loayza.cronograma.modelo.estado;

import java.time.Instant;

import pe.loayza.cronograma.modelo.Marcacion;

/** Aprobada a mano por la administradora. Cuenta, y queda marcada como intervenida. */
public final class EstadoAprobada implements EstadoMarcacion {

    public static final EstadoAprobada INSTANCIA = new EstadoAprobada();
    private EstadoAprobada() { }

    @Override public String nombre() { return "APROBADA"; }
    @Override public boolean cuentaEnCronograma() { return true; }

    @Override public void rechazar(Marcacion m) { m.cambiarEstado(EstadoRechazada.INSTANCIA); }
    @Override public void corregirHora(Marcacion m, Instant h) { m.asignarHora(h); }
}
