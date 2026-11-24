package pe.loayza.cronograma.control;

import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

import org.springframework.stereotype.Component;

import pe.loayza.cronograma.vista.reporte.Exportacion;

/**
 * Capa Control: entrega al panel el CREADOR adecuado (Factory Method) según el formato
 * pedido («xlsx», «csv»).
 *
 * No contiene un {@code switch}: Spring le inyecta todas las subclases de
 * {@link Exportacion} y las indexa por su clave. Un formato nuevo se registra solo.
 */
@Component
public class FabricaDeFormatos {

    private final Map<String, Exportacion> porClave;

    public FabricaDeFormatos(List<Exportacion> exportaciones) {
        this.porClave = exportaciones.stream().collect(Collectors.toMap(Exportacion::clave, Function.identity()));
    }

    public Exportacion obtener(String clave) {
        Exportacion e = porClave.get(clave == null ? "xlsx" : clave.toLowerCase(Locale.ROOT));
        if (e == null) throw new IllegalArgumentException("Formato no soportado: " + clave);
        return e;
    }
}
