package pe.loayza.cronograma.vista.comando;

import java.time.Instant;

import org.springframework.stereotype.Component;

import pe.loayza.cronograma.datos.AccionRepositorio.RegistroAccion;
import pe.loayza.cronograma.datos.MarcacionRepositorio;
import pe.loayza.cronograma.modelo.Marcacion;
import pe.loayza.cronograma.modelo.memento.RecuerdoDeMarcacion;

/**
 * Crea los comandos del panel y los RECONSTRUYE desde el historial guardado, para poder
 * deshacer una acción aunque el servidor se haya reiniciado entre medio.
 */
@Component
public class FabricaDeAcciones {

    private final MarcacionRepositorio marcaciones;

    public FabricaDeAcciones(MarcacionRepositorio marcaciones) {
        this.marcaciones = marcaciones;
    }

    public AccionAdministrativa aprobar(long marcacionId) {
        return new AprobarMarcacion(marcaciones, marcacionId);
    }

    public AccionAdministrativa rechazar(long marcacionId) {
        return new RechazarMarcacion(marcaciones, marcacionId);
    }

    public AccionAdministrativa corregirHora(long marcacionId, Instant nuevaHora) {
        return new CorregirHora(marcaciones, marcacionId, nuevaHora);
    }

    public AccionAdministrativa registroManual(Marcacion nueva, String motivo) {
        return new RegistrarMarcacionManual(marcaciones, nueva, motivo);
    }

    public AccionAdministrativa reconstruir(RegistroAccion r) {
        RecuerdoDeMarcacion recuerdo = RecuerdoDeMarcacion.deserializar(r.recuerdo());
        AccionSobreMarcacion accion = switch (r.tipo()) {
            case "APROBAR" -> new AprobarMarcacion(marcaciones, r.marcacionId());
            case "RECHAZAR" -> new RechazarMarcacion(marcaciones, r.marcacionId());
            case "CORREGIR_HORA" -> new CorregirHora(marcaciones, r.marcacionId(), null);
            case "REGISTRO_MANUAL" -> new RegistrarMarcacionManual(marcaciones, r.marcacionId());
            default -> throw new IllegalArgumentException("Acción desconocida: " + r.tipo());
        };
        return accion.conRecuerdo(recuerdo);
    }
}
