package pe.loayza.cronograma.vista.reporte;

import org.springframework.stereotype.Component;

/** Creador concreto del Factory Method: produce archivos CSV. */
@Component
public class ExportacionCsv extends Exportacion {

    @Override
    public String clave() {
        return "csv";
    }

    @Override
    protected FormatoSalida crearFormato() {
        return new FormatoCsv();
    }
}
