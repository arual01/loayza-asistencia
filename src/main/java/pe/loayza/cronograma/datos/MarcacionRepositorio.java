package pe.loayza.cronograma.datos;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

import pe.loayza.cronograma.modelo.Horas;
import pe.loayza.cronograma.modelo.Marcacion;
import pe.loayza.cronograma.modelo.TipoMarcacion;
import pe.loayza.cronograma.modelo.estado.Estados;

@Repository
public class MarcacionRepositorio {

    private static final String VISTA = """
            SELECT m.id, m.hora_servidor, m.fecha, m.trabajadora_id, m.sede_id, m.tipo, m.estado, m.foto_id,
                   m.origen, m.intervenida, m.nota, m.precision_m,
                   t.nombres || ' ' || t.apellidos AS trabajadora, t.rol, s.nombre AS sede
            FROM marcacion m
            JOIN trabajadora t ON t.id = m.trabajadora_id
            JOIN sede s ON s.id = m.sede_id
            """;

    private final JdbcTemplate jdbc;

    public MarcacionRepositorio(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    public void insertar(Marcacion m) {
        Long id = jdbc.queryForObject("""
                INSERT INTO marcacion (trabajadora_id, sede_id, tipo, hora_servidor, fecha, hora_dispositivo,
                    latitud, longitud, precision_m, dispositivo_id, foto_id, nota, estado, origen, intervenida)
                VALUES (?,?,?,?,?,?,?,?,?,?,?,?,?,?,?) RETURNING id""", Long.class,
                m.trabajadoraId(), m.sedeId(), m.tipo().name(), Sql.ts(m.horaServidor()), m.fecha(),
                Sql.ts(m.horaDispositivo()), m.latitud(), m.longitud(), m.precisionM(), m.dispositivoId(),
                m.fotoId(), m.nota(), m.estado().nombre(), m.origen(), m.intervenida());
        m.asignarId(id);
    }

    public Optional<Marcacion> buscar(long id) {
        return jdbc.query("SELECT * FROM marcacion WHERE id = ?", this::mapear, id).stream().findFirst();
    }

    /** Persiste lo que pueden cambiar State y Memento: estado, hora e intervención. */
    public void actualizar(Marcacion m) {
        jdbc.update("UPDATE marcacion SET estado = ?, hora_servidor = ?, intervenida = ? WHERE id = ?",
                m.estado().nombre(), Sql.ts(m.horaServidor()), m.intervenida(), m.id());
    }

    public int contarDelDia(int trabajadoraId, LocalDate fecha) {
        return jdbc.queryForObject("SELECT COUNT(*) FROM marcacion WHERE trabajadora_id = ? AND fecha = ? "
                + "AND estado <> 'RECHAZADA'", Integer.class, trabajadoraId, fecha);
    }

    public Optional<Marcacion> ultimaDelDia(int trabajadoraId, LocalDate fecha) {
        return jdbc.query("SELECT * FROM marcacion WHERE trabajadora_id = ? AND fecha = ? AND estado <> 'RECHAZADA' "
                + "ORDER BY hora_servidor DESC LIMIT 1", this::mapear, trabajadoraId, fecha).stream().findFirst();
    }

    public Optional<Instant> ultimaHora(int trabajadoraId) {
        return jdbc.query("SELECT MAX(hora_servidor) AS h FROM marcacion WHERE trabajadora_id = ? "
                + "AND estado <> 'RECHAZADA' AND origen = 'APP'", (rs, n) -> Sql.instante(rs, "h"), trabajadoraId)
                .stream().filter(java.util.Objects::nonNull).findFirst();
    }

    public List<VistaMarcacion> delDia(LocalDate fecha, Integer sedeId) {
        if (sedeId == null) {
            return jdbc.query(VISTA + " WHERE m.fecha = ? ORDER BY m.hora_servidor DESC", this::vista, fecha);
        }
        return jdbc.query(VISTA + " WHERE m.fecha = ? AND m.sede_id = ? ORDER BY m.hora_servidor DESC",
                this::vista, fecha, sedeId);
    }

    public List<VistaMarcacion> enRevision() {
        return jdbc.query(VISTA + " WHERE m.estado = 'EN_REVISION' ORDER BY m.hora_servidor", this::vista);
    }

    public Optional<VistaMarcacion> vistaPorId(long id) {
        return jdbc.query(VISTA + " WHERE m.id = ?", this::vista, id).stream().findFirst();
    }

    private Marcacion mapear(ResultSet rs, int n) throws SQLException {
        return Marcacion.builder()
                .id(rs.getLong("id"))
                .trabajadora(rs.getInt("trabajadora_id"))
                .sede(rs.getInt("sede_id"))
                .tipo(TipoMarcacion.valueOf(rs.getString("tipo")))
                .horaServidor(Sql.instante(rs, "hora_servidor"))
                .fecha(Sql.fecha(rs, "fecha"))
                .horaDispositivo(Sql.instante(rs, "hora_dispositivo"))
                .ubicacion(Sql.decimal(rs, "latitud"), Sql.decimal(rs, "longitud"), Sql.decimal(rs, "precision_m"))
                .dispositivo(Sql.entero(rs, "dispositivo_id"))
                .foto(Sql.largo(rs, "foto_id"))
                .nota(rs.getString("nota"))
                .origen(rs.getString("origen"))
                .estado(Estados.desde(rs.getString("estado")))
                .intervenida(rs.getBoolean("intervenida"))
                .build();
    }

    private VistaMarcacion vista(ResultSet rs, int n) throws SQLException {
        return new VistaMarcacion(rs.getLong("id"), Sql.instante(rs, "hora_servidor"), Sql.fecha(rs, "fecha"),
                rs.getInt("trabajadora_id"), rs.getString("trabajadora"), rs.getString("rol"),
                rs.getInt("sede_id"), rs.getString("sede"), rs.getString("tipo"), rs.getString("estado"),
                Sql.largo(rs, "foto_id"), rs.getString("origen"), rs.getBoolean("intervenida"),
                rs.getString("nota"), Sql.decimal(rs, "precision_m"));
    }

    /** Proyección de lectura para el panel (no carga la foto: sólo su id). */
    public record VistaMarcacion(long id, Instant hora, LocalDate fecha, int trabajadoraId, String trabajadora,
                                 String rol, int sedeId, String sede, String tipo, String estado, Long fotoId,
                                 String origen, boolean intervenida, String nota, Double precisionM) {
        public String horaLegible() { return Horas.legible(hora); }
        public String hhmm() { return Horas.hhmm(hora); }
        public String tipoLegible() { return "ENTRADA".equals(tipo) ? "Entrada" : "Salida"; }
        public String rolLegible() { return "CAJERA".equals(rol) ? "Cajera" : "Podóloga"; }
        public String estadoLegible() {
            return switch (estado) {
                case "REGISTRADA" -> "Registrada";
                case "EN_REVISION" -> "En revisión";
                case "APROBADA" -> "Aprobada";
                default -> "Rechazada";
            };
        }
    }
}
