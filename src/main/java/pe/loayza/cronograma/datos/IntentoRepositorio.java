package pe.loayza.cronograma.datos;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

/** Intentos rechazados (p. ej. la 7.ª marcación del día): quedan registrados, nunca se pierden. */
@Repository
public class IntentoRepositorio {

    private final JdbcTemplate jdbc;

    public IntentoRepositorio(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    public void registrar(Integer trabajadoraId, Integer sedeId, String motivo) {
        jdbc.update("INSERT INTO intento_rechazado (trabajadora_id, sede_id, motivo) VALUES (?,?,?)",
                trabajadoraId, sedeId, motivo);
    }

    public int delDia(java.time.LocalDate fecha) {
        return jdbc.queryForObject("SELECT COUNT(*) FROM intento_rechazado "
                + "WHERE (ocurrido_en AT TIME ZONE 'America/Lima')::date = ?", Integer.class, fecha);
    }
}
