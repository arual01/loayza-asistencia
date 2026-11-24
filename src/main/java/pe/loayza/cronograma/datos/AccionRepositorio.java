package pe.loayza.cronograma.datos;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.Instant;
import java.util.List;
import java.util.Optional;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

import pe.loayza.cronograma.modelo.Horas;

/** Historial persistente del patrón Command (con el Memento de cada acción). */
@Repository
public class AccionRepositorio {

    private final JdbcTemplate jdbc;

    public AccionRepositorio(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    public long registrar(String tipo, long marcacionId, String admin, String descripcion, String recuerdo) {
        return jdbc.queryForObject("INSERT INTO accion_admin (tipo, marcacion_id, administradora, descripcion, recuerdo) "
                + "VALUES (?,?,?,?,?) RETURNING id", Long.class, tipo, marcacionId, admin, descripcion, recuerdo);
    }

    public Optional<RegistroAccion> buscar(long id) {
        return jdbc.query(SELECT + "WHERE a.id = ?", this::mapear, id).stream().findFirst();
    }

    /** Sólo se puede deshacer la ÚLTIMA acción vigente sobre una marcación. */
    public Optional<Long> ultimaVigente(long marcacionId) {
        return jdbc.query("SELECT id FROM accion_admin WHERE marcacion_id = ? AND NOT deshecha ORDER BY id DESC LIMIT 1",
                (rs, n) -> rs.getLong(1), marcacionId).stream().findFirst();
    }

    public void marcarDeshecha(long id) {
        jdbc.update("UPDATE accion_admin SET deshecha = TRUE WHERE id = ?", id);
    }

    public List<RegistroAccion> recientes(int limite) {
        return jdbc.query(SELECT + "ORDER BY a.id DESC LIMIT ?", this::mapear, limite);
    }

    private static final String SELECT = """
            SELECT a.*, t.nombres || ' ' || t.apellidos AS trabajadora
            FROM accion_admin a
            JOIN marcacion m ON m.id = a.marcacion_id
            JOIN trabajadora t ON t.id = m.trabajadora_id
            """;

    private RegistroAccion mapear(ResultSet rs, int n) throws SQLException {
        return new RegistroAccion(rs.getLong("id"), rs.getString("tipo"), rs.getLong("marcacion_id"),
                rs.getString("administradora"), Sql.instante(rs, "realizada_en"), rs.getString("descripcion"),
                rs.getString("recuerdo"), rs.getBoolean("deshecha"), rs.getString("trabajadora"));
    }

    public record RegistroAccion(long id, String tipo, long marcacionId, String administradora, Instant realizadaEn,
                                 String descripcion, String recuerdo, boolean deshecha, String trabajadora) {
        public String cuando() {
            return realizadaEn.atZone(Horas.LIMA).toLocalDate() + " " + Horas.legible(realizadaEn);
        }
    }
}
