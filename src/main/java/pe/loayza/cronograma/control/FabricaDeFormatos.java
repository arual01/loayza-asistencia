package pe.loayza.cronograma.control;

import org.springframework.stereotype.Component;

import pe.loayza.cronograma.vista.reporte.FormatoCsv;
import pe.loayza.cronograma.vista.reporte.FormatoExcel;
import pe.loayza.cronograma.vista.reporte.FormatoSalida;

/**
 * Patrón FACTORY — capa Control.
 *
 * El panel pide un formato por su nombre («xlsx», «csv») y recibe el objeto listo,
 * sin conocer las clases concretas. Un formato nuevo (PDF) se añade aquí y en una clase
 * nueva; ningún controlador cambia.
 */
@Component
public class FabricaDeFormatos {

    public FormatoSalida crear(String clave) {
        return switch (clave == null ? "xlsx" : clave.toLowerCase()) {
            case "csv" -> new FormatoCsv();
            case "xlsx", "excel" -> new FormatoExcel();
            default -> throw new IllegalArgumentException("Formato no soportado: " + clave);
        };
    }
}
