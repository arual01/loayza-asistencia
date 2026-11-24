package pe.loayza.cronograma.modelo.estado;

import java.time.Instant;

import pe.loayza.cronograma.modelo.Marcacion;

/** Pasó todas las verificaciones. Cuenta en el cronograma; la auditoría aún puede rechazarla. */
public final class EstadoRegistrada implements EstadoMarcacion {

    public static final EstadoRegistrada INSTANCIA = new EstadoRegistrada();
    private EstadoRegistrada() { }

    @Override public String nombre() { return "REGISTRADA"; }
    @Override public boolean cuentaEnCronograma() { return true; }

    @Override public void rechazar(Marcacion m) { m.cambiarEstado(EstadoRechazada.INSTANCIA); }
    @Override public void corregirHora(Marcacion m, Instant h) { m.asignarHora(h); }
}
