package pe.loayza.cronograma.modelo.verificacion;

import java.time.Instant;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import pe.loayza.cronograma.modelo.Sede;
import pe.loayza.cronograma.modelo.SolicitudMarcacion;
import pe.loayza.cronograma.modelo.TipoMarcacion;
import pe.loayza.cronograma.modelo.Trabajadora;

/** Lo que cada verificación necesita mirar, y donde se acumula la evidencia. */
public class ContextoVerificacion {

    private final SolicitudMarcacion solicitud;
    private final Trabajadora trabajadora;
    private final Sede sede;
    private final Instant ahora;
    private final TipoMarcacion tipoEsperado;
    private final List<ResultadoVerificacion> evidencias = new ArrayList<>();
    private Integer dispositivoConfirmado;

    public ContextoVerificacion(SolicitudMarcacion solicitud, Trabajadora trabajadora, Sede sede, Instant ahora,
                                TipoMarcacion tipoEsperado) {
        this.solicitud = solicitud;
        this.trabajadora = trabajadora;
        this.sede = sede;
        this.ahora = ahora;
        this.tipoEsperado = tipoEsperado;
    }

    /** Lo que el historial del día sugiere (entrada si no tiene una jornada abierta aquí). */
    public TipoMarcacion tipoEsperado() { return tipoEsperado; }

    public SolicitudMarcacion solicitud() { return solicitud; }
    public Trabajadora trabajadora() { return trabajadora; }
    public Sede sede() { return sede; }
    public Instant ahora() { return ahora; }

    public void registrarEvidencia(ResultadoVerificacion r) { evidencias.add(r); }
    public List<ResultadoVerificacion> evidencias() { return Collections.unmodifiableList(evidencias); }

    /** Sólo se guarda el celular en la marcación si su firma fue verificada. */
    public void confirmarDispositivo(Integer id) { this.dispositivoConfirmado = id; }
    public Integer dispositivoConfirmado() { return dispositivoConfirmado; }
}
