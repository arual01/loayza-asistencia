package pe.loayza.cronograma.vista.foto;

import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.context.annotation.Primary;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;

/**
 * Patrón PROXY de protección — capa Vista.
 *
 * Se interpone entre quien pide una foto y el almacén real. Son rostros de personas
 * reales: SÓLO una administradora autenticada puede verlos, y cada acceso queda
 * registrado (quién, qué foto, cuándo).
 *
 * Las trabajadoras sí pueden GUARDAR (subir su foto al marcar), pero nunca LEER: ni la
 * suya ni la de nadie. Esa asimetría la impone el proxy, no cada controlador.
 *
 * Al ser {@code @Primary}, Spring inyecta este proxy en todo el sistema; nadie recibe el
 * almacén real por accidente.
 */
@Primary
@Component
public class AlmacenFotosProtegido implements AlmacenFotos {

    private final AlmacenFotos real;
    private final JdbcTemplate jdbc;

    public AlmacenFotosProtegido(@Qualifier("almacenFotosReal") AlmacenFotos real, JdbcTemplate jdbc) {
        this.real = real;
        this.jdbc = jdbc;
    }

    @Override
    public long guardar(byte[] contenido, String tipoMime) {
        if (contenido == null || contenido.length == 0) {
            throw new IllegalArgumentException("La foto está vacía");
        }
        return real.guardar(contenido, tipoMime);
    }

    @Override
    public Foto obtener(long id) {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        boolean esAdmin = auth != null && auth.isAuthenticated()
                && auth.getAuthorities().stream().anyMatch(a -> a.getAuthority().equals("ROLE_ADMIN"));
        if (!esAdmin) {
            throw new AccessDeniedException("Sólo una administradora puede ver las fotos");
        }
        jdbc.update("INSERT INTO acceso_foto (foto_id, administradora) VALUES (?,?)", id, auth.getName());
        return real.obtener(id);
    }
}
