package pe.loayza.cronograma.modelo;

import java.time.Instant;
import java.time.LocalDate;
import java.util.Objects;

import pe.loayza.cronograma.modelo.estado.EstadoMarcacion;
import pe.loayza.cronograma.modelo.estado.Estados;
import pe.loayza.cronograma.modelo.memento.RecuerdoDeMarcacion;

/**
 * Una marcación de asistencia (entrada o salida) con toda su evidencia.
 *
 * Esta clase participa en TRES patrones:
 *  - BUILDER  (Modelo):  se arma por etapas con {@link #builder()}, porque junta datos de
 *                        tres fuentes — el celular, el servidor y las verificaciones.
 *  - STATE    (Modelo):  es el «Contexto»; delega aprobar/rechazar/corregir en su
 *                        {@link EstadoMarcacion} actual, que decide si la transición es legal.
 *  - MEMENTO  (Vista):   es el «Originador»; crea y restaura {@link RecuerdoDeMarcacion}
 *                        para que la administradora pueda deshacer sus acciones.
 */
public class Marcacion {

    private Long id;
    private final int trabajadoraId;
    private final int sedeId;
    private final TipoMarcacion tipo;
    private Instant horaServidor;
    private final LocalDate fecha;
    private final Instant horaDispositivo;
    private final Double latitud;
    private final Double longitud;
    private final Double precisionM;
    private final Integer dispositivoId;
    private final Long fotoId;
    private final String nota;
    private final String origen;
    private EstadoMarcacion estado;
    private boolean intervenida;

    private Marcacion(Builder b) {
        this.id = b.id;
        this.trabajadoraId = b.trabajadoraId;
        this.sedeId = b.sedeId;
        this.tipo = b.tipo;
        this.horaServidor = b.horaServidor;
        this.fecha = b.fecha;
        this.horaDispositivo = b.horaDispositivo;
        this.latitud = b.latitud;
        this.longitud = b.longitud;
        this.precisionM = b.precisionM;
        this.dispositivoId = b.dispositivoId;
        this.fotoId = b.fotoId;
        this.nota = b.nota == null ? "" : b.nota;
        this.origen = b.origen;
        this.estado = b.estado;
        this.intervenida = b.intervenida;
    }

    public static Builder builder() {
        return new Builder();
    }

    // ------------------------------------------------------------------ STATE
    // La marcación no decide nada: pregunta a su estado.

    public void aprobar() { estado.aprobar(this); }
    public void rechazar() { estado.rechazar(this); }
    public void corregirHora(Instant nueva) { estado.corregirHora(this, nueva); }
    public boolean cuentaEnCronograma() { return estado.cuentaEnCronograma(); }

    /** Lo usan los estados concretos para hacer la transición. */
    public void cambiarEstado(EstadoMarcacion nuevo) {
        this.estado = Objects.requireNonNull(nuevo);
        this.intervenida = true;
    }

    /** Lo usan los estados concretos cuando la corrección de hora es legal. */
    public void asignarHora(Instant nueva) {
        this.horaServidor = Objects.requireNonNull(nueva);
        this.intervenida = true;
    }

    // ---------------------------------------------------------------- MEMENTO

    public RecuerdoDeMarcacion crearRecuerdo() {
        return new RecuerdoDeMarcacion(id, estado.nombre(), horaServidor, intervenida);
    }

    public void restaurar(RecuerdoDeMarcacion recuerdo) {
        if (!Objects.equals(recuerdo.marcacionId(), id)) {
            throw new IllegalArgumentException("El recuerdo no pertenece a esta marcación");
        }
        this.estado = Estados.desde(recuerdo.estado());
        this.horaServidor = recuerdo.horaServidor();
        this.intervenida = recuerdo.intervenida();
    }

    // ---------------------------------------------------------------- getters

    public Long id() { return id; }
    public void asignarId(long id) { this.id = id; }
    public int trabajadoraId() { return trabajadoraId; }
    public int sedeId() { return sedeId; }
    public TipoMarcacion tipo() { return tipo; }
    public Instant horaServidor() { return horaServidor; }
    public LocalDate fecha() { return fecha; }
    public Instant horaDispositivo() { return horaDispositivo; }
    public Double latitud() { return latitud; }
    public Double longitud() { return longitud; }
    public Double precisionM() { return precisionM; }
    public Integer dispositivoId() { return dispositivoId; }
    public Long fotoId() { return fotoId; }
    public String nota() { return nota; }
    public String origen() { return origen; }
    public EstadoMarcacion estado() { return estado; }
    public boolean intervenida() { return intervenida; }

    // ---------------------------------------------------------------- BUILDER

    public static final class Builder {
        private Long id;
        private int trabajadoraId;
        private int sedeId;
        private TipoMarcacion tipo;
        private Instant horaServidor;
        private LocalDate fecha;
        private Instant horaDispositivo;
        private Double latitud;
        private Double longitud;
        private Double precisionM;
        private Integer dispositivoId;
        private Long fotoId;
        private String nota;
        private String origen = "APP";
        private EstadoMarcacion estado;
        private boolean intervenida;

        private Builder() { }

        public Builder id(Long v) { this.id = v; return this; }
        public Builder trabajadora(int v) { this.trabajadoraId = v; return this; }
        public Builder sede(int v) { this.sedeId = v; return this; }
        public Builder tipo(TipoMarcacion v) { this.tipo = v; return this; }
        /** La hora con autoridad: la pone el servidor, nunca el celular. */
        public Builder horaServidor(Instant v) { this.horaServidor = v; return this; }
        public Builder fecha(LocalDate v) { this.fecha = v; return this; }
        public Builder horaDispositivo(Instant v) { this.horaDispositivo = v; return this; }
        public Builder ubicacion(Double lat, Double lon, Double precision) {
            this.latitud = lat; this.longitud = lon; this.precisionM = precision; return this;
        }
        public Builder dispositivo(Integer v) { this.dispositivoId = v; return this; }
        public Builder foto(Long v) { this.fotoId = v; return this; }
        public Builder nota(String v) { this.nota = v; return this; }
        public Builder origen(String v) { this.origen = v; return this; }
        public Builder estado(EstadoMarcacion v) { this.estado = v; return this; }
        public Builder intervenida(boolean v) { this.intervenida = v; return this; }

        /** Valida que la marcación esté completa antes de existir. */
        public Marcacion build() {
            if (trabajadoraId <= 0) throw new IllegalStateException("Falta la trabajadora");
            if (sedeId <= 0) throw new IllegalStateException("Falta la sede");
            Objects.requireNonNull(tipo, "Falta el tipo (entrada/salida)");
            Objects.requireNonNull(horaServidor, "Falta la hora del servidor");
            Objects.requireNonNull(fecha, "Falta la fecha");
            Objects.requireNonNull(estado, "Falta el estado inicial");
            if (nota != null && nota.length() > 300) nota = nota.substring(0, 300);
            return new Marcacion(this);
        }
    }
}
