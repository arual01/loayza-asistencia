package pe.loayza.cronograma.vista.foto;

import org.springframework.dao.EmptyResultDataAccessException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

/** El «Sujeto real» del Proxy: guarda y lee los bytes de la foto en PostgreSQL. */
@Component("almacenFotosReal")
public class AlmacenFotosBD implements AlmacenFotos {

    private final JdbcTemplate jdbc;

    public AlmacenFotosBD(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    @Override
    public long guardar(byte[] contenido, String tipoMime) {
        return jdbc.queryForObject("INSERT INTO foto (contenido, tipo_mime, bytes) VALUES (?,?,?) RETURNING id",
                Long.class, contenido, tipoMime, contenido.length);
    }

    @Override
    public Foto obtener(long id) {
        try {
            return jdbc.queryForObject("SELECT id, contenido, tipo_mime FROM foto WHERE id = ?",
                    (rs, n) -> new Foto(rs.getLong("id"), rs.getBytes("contenido"), rs.getString("tipo_mime")), id);
        } catch (EmptyResultDataAccessException e) {
            return null;
        }
    }
}
