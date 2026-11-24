package pe.loayza.cronograma.modelo.verificacion;

import java.time.Duration;
import java.time.Instant;
import java.util.Optional;

import pe.loayza.cronograma.datos.MarcacionRepositorio;

/**
 * Hoja — doble envío accidental (tocar dos veces el botón) o entrada y salida seguidas
 * para simular una jornada (vector de fraude 7). No se rechaza: se manda a revisión.
 */
public class VerificacionIntervaloMinimo implements Verificacion {

    private final MarcacionRepositorio marcaciones;
    private final Duration minimo;

    public VerificacionIntervaloMinimo(MarcacionRepositorio marcaciones, Duration minimo) {
        this.marcaciones = marcaciones;
        this.minimo = minimo;
    }

    @Override public String nombre() { return "Tiempo desde la anterior"; }

    @Override
    public ResultadoVerificacion verificar(ContextoVerificacion c) {
        Optional<Instant> ultima = marcaciones.ultimaHora(c.trabajadora().id());
        if (ultima.isEmpty()) {
            return ResultadoVerificacion.ok(nombre(), "Primera marcación registrada");
        }
        Duration entre = Duration.between(ultima.get(), c.ahora());
        if (entre.compareTo(minimo) < 0) {
            return ResultadoVerificacion.duda(nombre(),
                    "Marcó hace sólo " + entre.toSeconds() + " s (posible doble envío)");
        }
        return ResultadoVerificacion.ok(nombre(), "Anterior hace " + entre.toMinutes() + " min");
    }
}
