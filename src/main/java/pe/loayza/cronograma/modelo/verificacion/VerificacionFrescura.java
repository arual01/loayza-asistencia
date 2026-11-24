package pe.loayza.cronograma.modelo.verificacion;

import java.time.Duration;
import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

import pe.loayza.cronograma.datos.TokenCapturaRepositorio;

/**
 * Hoja — vector de fraude 1: «subir una foto vieja de la galería».
 * El servidor entrega un token de un solo uso al momento de tomar la foto; una foto de
 * ayer no tiene token válido, y un token no sirve dos veces.
 */
public class VerificacionFrescura implements Verificacion {

    private final TokenCapturaRepositorio tokens;
    private final Duration vida;

    public VerificacionFrescura(TokenCapturaRepositorio tokens, Duration vida) {
        this.tokens = tokens;
        this.vida = vida;
    }

    @Override public String nombre() { return "Foto reciente"; }

    @Override
    public ResultadoVerificacion verificar(ContextoVerificacion c) {
        String token = c.solicitud().tokenCaptura();
        if (token == null || token.isBlank()) {
            return ResultadoVerificacion.falla(nombre(), "Llegó sin token de captura");
        }
        UUID uuid;
        try {
            uuid = UUID.fromString(token);
        } catch (IllegalArgumentException e) {
            return ResultadoVerificacion.falla(nombre(), "Token de captura inválido");
        }
        Optional<Instant> emitido = tokens.consumir(uuid);
        if (emitido.isEmpty()) {
            return ResultadoVerificacion.falla(nombre(), "Token inexistente o ya usado (posible reenvío)");
        }
        long segundos = Duration.between(emitido.get(), c.ahora()).toSeconds();
        if (segundos > vida.toSeconds()) {
            return ResultadoVerificacion.falla(nombre(),
                    "La foto llegó " + segundos + " s después de abrir la cámara (máx. " + vida.toSeconds() + " s)");
        }
        return ResultadoVerificacion.ok(nombre(), "Tomada hace " + segundos + " s");
    }
}
