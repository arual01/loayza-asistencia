package pe.loayza.cronograma.vista.comando;

import java.util.List;

import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import pe.loayza.cronograma.datos.AccionRepositorio;
import pe.loayza.cronograma.datos.AccionRepositorio.RegistroAccion;

/**
 * Patrón COMMAND — el «Invocador».
 * Patrón MEMENTO — el «Cuidador».
 *
 * Ejecuta los comandos que pide el panel, guarda cada uno en el historial junto con su
 * Memento (sin mirar dentro), y los deshace cuando la administradora se equivoca.
 */
@Component
public class GestorDeAcciones {

    private final AccionRepositorio historial;
    private final FabricaDeAcciones fabrica;

    public GestorDeAcciones(AccionRepositorio historial, FabricaDeAcciones fabrica) {
        this.historial = historial;
        this.fabrica = fabrica;
    }

    @Transactional
    public long ejecutar(AccionAdministrativa accion, String administradora) {
        accion.ejecutar();
        return historial.registrar(accion.tipo(), accion.marcacionId(), administradora,
                accion.descripcion(), accion.recuerdo().serializar());
    }

    @Transactional
    public void deshacer(long accionId) {
        RegistroAccion registro = historial.buscar(accionId)
                .orElseThrow(() -> new IllegalArgumentException("No existe la acción " + accionId));
        if (registro.deshecha()) {
            throw new IllegalStateException("Esa acción ya fue deshecha");
        }
        long ultima = historial.ultimaVigente(registro.marcacionId()).orElse(-1L);
        if (ultima != accionId) {
            throw new IllegalStateException("Primero deshaz la acción más reciente sobre esa marcación");
        }
        fabrica.reconstruir(registro).deshacer();
        historial.marcarDeshecha(accionId);
    }

    public java.util.Optional<RegistroAccion> buscar(long accionId) {
        return historial.buscar(accionId);
    }

    public List<RegistroAccion> recientes(int limite) {
        return historial.recientes(limite);
    }
}
