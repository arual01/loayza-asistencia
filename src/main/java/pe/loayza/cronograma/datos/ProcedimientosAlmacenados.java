package pe.loayza.cronograma.datos;

import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

/**
 * Puerta de entrada a los stored procedures de PostgreSQL
 * (definidos en resources/db/migration/V2__procedimientos.sql).
 *
 * Los cálculos agregados —emparejar entradas con salidas y contar personal por turno—
 * viven en la base de datos: se recalculan SIEMPRE, nunca se copian.
 */
@Repository
public class ProcedimientosAlmacenados {

    private final JdbcTemplate jdbc;

    public ProcedimientosAlmacenados(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    public List<Jornada> jornadasSemana(int sedeId, LocalDate lunes) {
        return jdbc.query("SELECT * FROM sp_jornadas_semana(?, ?)",
                (rs, n) -> new Jornada(rs.getInt("trabajadora_id"), Sql.fecha(rs, "fecha"),
                        Sql.instante(rs, "entrada"), Sql.instante(rs, "salida")),
                sedeId, lunes);
    }

    public List<ConteoTurno> conteoTurnos(int sedeId, LocalDate lunes, LocalTime corte) {
        return jdbc.query("SELECT * FROM sp_conteo_turnos(?, ?, ?)",
                (rs, n) -> new ConteoTurno(Sql.fecha(rs, "fecha"), rs.getInt("manana"), rs.getInt("tarde")),
                sedeId, lunes, corte);
    }

    public List<ResumenSede> resumenDelDia(LocalDate fecha) {
        return jdbc.query("SELECT * FROM sp_resumen_del_dia(?)",
                (rs, n) -> new ResumenSede(rs.getInt("sede_id"), rs.getString("sede"), rs.getInt("marcaciones"),
                        rs.getInt("en_revision"), rs.getInt("presentes")),
                fecha);
    }

    public record Jornada(int trabajadoraId, LocalDate fecha, Instant entrada, Instant salida) { }

    public record ConteoTurno(LocalDate fecha, int manana, int tarde) { }

    public record ResumenSede(int sedeId, String sede, int marcaciones, int enRevision, int presentes) { }
}
