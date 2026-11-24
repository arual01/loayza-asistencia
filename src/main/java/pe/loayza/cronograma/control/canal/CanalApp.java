package pe.loayza.cronograma.control.canal;

import org.springframework.stereotype.Component;

import pe.loayza.cronograma.control.FabricaDeVerificaciones;
import pe.loayza.cronograma.modelo.estado.EstadoEnRevision;
import pe.loayza.cronograma.modelo.estado.EstadoRegistrada;
import pe.loayza.cronograma.modelo.estado.PoliticaDeEstado;
import pe.loayza.cronograma.modelo.verificacion.Verificacion;
import pe.loayza.cronograma.modelo.verificacion.Veredicto;

/**
 * Fábrica concreta: la familia del canal APP (la trabajadora marca desde su celular).
 * Todas las verificaciones antifraude; cualquier duda manda la marcación a revisión.
 */
@Component("canalApp")
public class CanalApp implements FabricaDeCanal {

    private final FabricaDeVerificaciones verificaciones;

    public CanalApp(FabricaDeVerificaciones verificaciones) {
        this.verificaciones = verificaciones;
    }

    @Override
    public String origen() {
        return "APP";
    }

    @Override
    public Verificacion crearVerificaciones() {
        return verificaciones.crearArbolAntifraude();
    }

    @Override
    public PoliticaDeEstado crearPoliticaDeEstado() {
        return v -> v == Veredicto.OK ? EstadoRegistrada.INSTANCIA : EstadoEnRevision.INSTANCIA;
    }
}
