package pe.loayza.cronograma.datos;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

import pe.loayza.cronograma.modelo.Trabajadora;

@Repository
public class TrabajadoraRepositorio {

    private static final String SELECT =
            "SELECT t.*, s.nombre AS sede_nombre FROM trabajadora t LEFT JOIN sede s ON s.id = t.sede_id ";

    private final JdbcTemplate jdbc;

    public TrabajadoraRepositorio(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    public Optional<Trabajadora> buscar(int id) {
        return jdbc.query(SELECT + "WHERE t.id = ?", this::mapear, id).stream().findFirst();
    }

    /** Quienes pueden aparecer en la lista de la app (no las dadas de baja). */
    public List<Trabajadora> paraMarcacion() {
        return jdbc.query(SELECT + "WHERE t.estado <> 'BAJA' ORDER BY t.nombres, t.apellidos", this::mapear);
    }

    public List<Trabajadora> todas() {
        return jdbc.query(SELECT + "ORDER BY CASE t.estado WHEN 'POR_VALIDAR' THEN 0 WHEN 'ACTIVA' THEN 1 ELSE 2 END, "
                + "s.nombre, t.nombres, t.apellidos", this::mapear);
    }

    /** Filas del cronograma: las de la sede + quienes marcaron allí esa semana (rotación). */
    public List<Trabajadora> paraRejilla(int sedeId, LocalDate lunes) {
        return jdbc.query(SELECT + "WHERE (t.sede_id = ? AND t.estado <> 'BAJA') OR t.id IN ("
                + " SELECT trabajadora_id FROM marcacion WHERE sede_id = ? AND fecha BETWEEN ? AND ?"
                + " AND estado IN ('REGISTRADA','APROBADA'))"
                + " ORDER BY t.rol DESC, t.nombres, t.apellidos",
                this::mapear, sedeId, sedeId, lunes, lunes.plusDays(6));
    }

    public int insertar(String nombres, String apellidos, String rol, Integer sedeId, String estado) {
        return jdbc.queryForObject(
                "INSERT INTO trabajadora (nombres, apellidos, rol, sede_id, estado) VALUES (?,?,?,?,?) RETURNING id",
                Integer.class, nombres, apellidos, rol, sedeId, estado);
    }

    public void cambiarEstado(int id, String estado) {
        jdbc.update("UPDATE trabajadora SET estado = ? WHERE id = ?", estado, id);
    }

    public void actualizar(int id, String nombres, String apellidos, String rol, Integer sedeId) {
        jdbc.update("UPDATE trabajadora SET nombres=?, apellidos=?, rol=?, sede_id=? WHERE id=?",
                nombres, apellidos, rol, sedeId, id);
    }

    private Trabajadora mapear(ResultSet rs, int n) throws SQLException {
        return new Trabajadora(rs.getInt("id"), rs.getString("nombres"), rs.getString("apellidos"),
                rs.getString("rol"), Sql.entero(rs, "sede_id"), rs.getString("sede_nombre"), rs.getString("estado"));
    }
}
