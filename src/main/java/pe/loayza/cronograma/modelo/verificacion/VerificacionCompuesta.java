package pe.loayza.cronograma.modelo.verificacion;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Patrón COMPOSITE — el nodo compuesto.
 *
 * Agrupa verificaciones (hojas u otros grupos) y las trata como una sola. Así se arma el
 * árbol antifraude:
 *
 *   Antifraude
 *   ├── Tiempo     → Frescura de la foto, Intervalo mínimo, Entrada/salida
 *   ├── Ubicación  → Geocerca
 *   └── Identidad  → Celular activado, Trabajadora validada
 *
 * El veredicto del grupo es el PEOR de sus hijas: basta una duda para ir a revisión.
 * Se ejecutan TODAS (no se corta en la primera falla) para que la evidencia esté completa.
 */
public class VerificacionCompuesta implements Verificacion {

    private final String nombre;
    private final List<Verificacion> hijas = new ArrayList<>();

    public VerificacionCompuesta(String nombre) {
        this.nombre = nombre;
    }

    public VerificacionCompuesta agregar(Verificacion hija) {
        hijas.add(hija);
        return this;
    }

    public List<Verificacion> hijas() {
        return Collections.unmodifiableList(hijas);
    }

    @Override
    public String nombre() {
        return nombre;
    }

    @Override
    public ResultadoVerificacion verificar(ContextoVerificacion contexto) {
        Veredicto peor = Veredicto.OK;
        int problemas = 0;
        for (Verificacion hija : hijas) {
            ResultadoVerificacion r = hija.verificar(contexto);
            peor = peor.peor(r.veredicto());
            if (!r.esOk()) problemas++;
        }
        String detalle = problemas == 0 ? "Todo en orden" : problemas + " observación(es)";
        return new ResultadoVerificacion(nombre, peor, detalle);
    }
}
