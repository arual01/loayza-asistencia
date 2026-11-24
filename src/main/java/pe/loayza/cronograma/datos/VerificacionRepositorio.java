package pe.loayza.cronograma.datos;

import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

import pe.loayza.cronograma.modelo.verificacion.ResultadoVerificacion;
import pe.loayza.cronograma.modelo.verificacion.Veredicto;

@Repository
public class VerificacionRepositorio {

    private final JdbcTemplate jdbc;

    public VerificacionRepositorio(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    public void guardar(long marcacionId, List<ResultadoVerificacion> resultados) {
        jdbc.batchUpdate("INSERT INTO verificacion_resultado (marcacion_id, nombre, resultado, detalle) VALUES (?,?,?,?)",
                resultados, resultados.size(), (ps, r) -> {
                    ps.setLong(1, marcacionId);
                    ps.setString(2, r.nombre());
                    ps.setString(3, r.veredicto().name());
                    ps.setString(4, r.detalle().length() > 300 ? r.detalle().substring(0, 300) : r.detalle());
                });
    }

    public Map<Long, List<ResultadoVerificacion>> porMarcaciones(Collection<Long> ids) {
        Map<Long, List<ResultadoVerificacion>> mapa = new HashMap<>();
        if (ids.isEmpty()) return mapa;
        String in = String.join(",", ids.stream().map(String::valueOf).toList());
        jdbc.query("SELECT * FROM verificacion_resultado WHERE marcacion_id IN (" + in + ") ORDER BY id", rs -> {
            mapa.computeIfAbsent(rs.getLong("marcacion_id"), k -> new ArrayList<>())
                    .add(new ResultadoVerificacion(rs.getString("nombre"),
                            Veredicto.valueOf(rs.getString("resultado")), rs.getString("detalle")));
        });
        return mapa;
    }
}
