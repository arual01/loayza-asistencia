package pe.loayza.cronograma.datos;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.List;
import java.util.Optional;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

import pe.loayza.cronograma.modelo.Sede;

@Repository
public class SedeRepositorio {

    private final JdbcTemplate jdbc;

    public SedeRepositorio(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    public List<Sede> activas() {
        return jdbc.query("SELECT * FROM sede WHERE activa ORDER BY nombre", this::mapear);
    }

    public List<Sede> todas() {
        return jdbc.query("SELECT * FROM sede ORDER BY activa DESC, nombre", this::mapear);
    }

    public Optional<Sede> buscar(int id) {
        return jdbc.query("SELECT * FROM sede WHERE id = ?", this::mapear, id).stream().findFirst();
    }

    public void insertar(String nombre, String direccion, Double lat, Double lon, int radio) {
        jdbc.update("INSERT INTO sede (nombre, direccion, latitud, longitud, radio_m) VALUES (?,?,?,?,?)",
                nombre, direccion, lat, lon, radio);
    }

    public void actualizar(int id, String nombre, String direccion, Double lat, Double lon, int radio, boolean activa) {
        jdbc.update("UPDATE sede SET nombre=?, direccion=?, latitud=?, longitud=?, radio_m=?, activa=? WHERE id=?",
                nombre, direccion, lat, lon, radio, activa, id);
    }

    private Sede mapear(ResultSet rs, int n) throws SQLException {
        return new Sede(rs.getInt("id"), rs.getString("nombre"), rs.getString("direccion"),
                Sql.decimal(rs, "latitud"), Sql.decimal(rs, "longitud"), rs.getInt("radio_m"), rs.getBoolean("activa"));
    }
}
