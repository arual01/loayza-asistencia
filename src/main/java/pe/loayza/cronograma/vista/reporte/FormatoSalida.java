package pe.loayza.cronograma.vista.reporte;

import java.util.List;

/**
 * Patrón BRIDGE — el «Implementador» — capa Vista.
 *
 * Sabe ESCRIBIR (títulos, encabezados, filas) en un formato concreto, pero no sabe
 * QUÉ se reporta. El «qué» lo pone la jerarquía {@link Reporte}.
 *
 * Así hay 2 reportes × 2 formatos = 4 combinaciones con sólo 4 clases concretas, en vez
 * de 4 clases fijas (ExcelSemanal, CsvSemanal, ExcelDelDia, CsvDelDia) que se
 * multiplicarían con cada formato o reporte nuevo.
 */
public interface FormatoSalida {

    void titulo(String texto);

    void encabezados(List<String> columnas);

    void fila(List<String> celdas);

    /** Filas de totales (p. ej. MAÑANA / TARDE), que algunos formatos resaltan. */
    void filaTotal(List<String> celdas);

    void espacio();

    byte[] terminar();

    String tipoContenido();

    String extension();
}
