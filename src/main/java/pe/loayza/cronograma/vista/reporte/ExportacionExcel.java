package pe.loayza.cronograma.vista.reporte;

import org.springframework.stereotype.Component;

/** Creador concreto del Factory Method: produce archivos Excel. */
@Component
public class ExportacionExcel extends Exportacion {

    @Override
    public String clave() {
        return "xlsx";
    }

    @Override
    protected FormatoSalida crearFormato() {
        return new FormatoExcel();
    }
}
