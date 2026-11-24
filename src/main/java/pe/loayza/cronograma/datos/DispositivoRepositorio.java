package pe.loayza.cronograma.datos;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.Instant;
import java.util.List;
import java.util.Optional;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

import pe.loayza.cronograma.modelo.Horas;

@Repository
public class DispositivoRepositorio {

    private final JdbcTemplate jdbc;

    public DispositivoRepositorio(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    // --- códigos de activación (QR) ---

    public void crearCodigo(String codigo, String etiqueta, Instant expira) {
        jdbc.update("INSERT INTO codigo_activacion (codigo, etiqueta, expira_en) VALUES (?,?,?)",
                codigo, etiqueta, Sql.ts(expira));
    }

    /** Canjea un código: sólo una vez y sólo si no venció. Devuelve la etiqueta. */
    public Optional<String> consumirCodigo(String codigo) {
        return jdbc.query("UPDATE codigo_activacion SET usado = TRUE WHERE codigo = ? AND NOT usado "
                + "AND expira_en > now() RETURNING etiqueta", (rs, n) -> rs.getString(1), codigo).stream().findFirst();
    }

    // --- dispositivos ---

    public int insertar(String clavePublica, String etiqueta) {
        return jdbc.queryForObject("INSERT INTO dispositivo (clave_publica, etiqueta) VALUES (?,?) RETURNING id",
                Integer.class, clavePublica, etiqueta);
    }

    public Optional<Dispositivo> buscar(int id) {
        return jdbc.query("SELECT * FROM dispositivo WHERE id = ?", this::mapear, id).stream().findFirst();
    }

    public List<Dispositivo> listar() {
        return jdbc.query("SELECT * FROM dispositivo ORDER BY revocado, activado_en DESC", this::mapear);
    }

    public void marcarUso(int id) {
        jdbc.update("UPDATE dispositivo SET ultimo_uso = now() WHERE id = ?", id);
    }

    public void revocar(int id) {
        jdbc.update("UPDATE dispositivo SET revocado = TRUE WHERE id = ?", id);
    }

    private Dispositivo mapear(ResultSet rs, int n) throws SQLException {
        return new Dispositivo(rs.getInt("id"), rs.getString("clave_publica"), rs.getString("etiqueta"),
                Sql.instante(rs, "activado_en"), Sql.instante(rs, "ultimo_uso"), rs.getBoolean("revocado"));
    }

    public record Dispositivo(int id, String clavePublica, String etiqueta, Instant activadoEn,
                              Instant ultimoUso, boolean revocado) {
        public String activadoLegible() {
            return activadoEn == null ? "" : activadoEn.atZone(Horas.LIMA).toLocalDate() + " " + Horas.legible(activadoEn);
        }
        public String usoLegible() {
            return ultimoUso == null ? "nunca" : ultimoUso.atZone(Horas.LIMA).toLocalDate() + " " + Horas.legible(ultimoUso);
        }
    }
}
