package pe.loayza.cronograma.datos;

import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Repository;

@Repository
public class TokenCapturaRepositorio {

    private final JdbcTemplate jdbc;

    public TokenCapturaRepositorio(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    public UUID emitir() {
        UUID token = UUID.randomUUID();
        jdbc.update("INSERT INTO token_captura (token) VALUES (?)", token);
        return token;
    }

    /** Marca el token como usado de forma atómica: dos envíos con el mismo token no pasan. */
    public Optional<Instant> consumir(UUID token) {
        return jdbc.query("UPDATE token_captura SET usado = TRUE WHERE token = ? AND NOT usado RETURNING emitido_en",
                (rs, n) -> Sql.instante(rs, "emitido_en"), token).stream().findFirst();
    }

    /** Limpieza diaria de tokens viejos. */
    @Scheduled(cron = "0 30 4 * * *", zone = "America/Lima")
    public void limpiar() {
        jdbc.update("DELETE FROM token_captura WHERE emitido_en < now() - interval '2 days'");
    }
}
