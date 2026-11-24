package pe.loayza.cronograma.vista.reporte;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.util.List;

import org.apache.poi.ss.usermodel.BorderStyle;
import org.apache.poi.ss.usermodel.CellStyle;
import org.apache.poi.ss.usermodel.FillPatternType;
import org.apache.poi.ss.usermodel.Font;
import org.apache.poi.ss.usermodel.IndexedColors;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;

/** Implementador concreto del Bridge: escribe en Excel (.xlsx) con Apache POI. */
public class FormatoExcel implements FormatoSalida {

    private final XSSFWorkbook libro = new XSSFWorkbook();
    private final Sheet hoja = libro.createSheet("Cronograma");
    private final CellStyle estiloTitulo;
    private final CellStyle estiloEncabezado;
    private final CellStyle estiloCelda;
    private final CellStyle estiloTotal;
    private int filaActual = 0;
    private int columnas = 1;

    public FormatoExcel() {
        Font negrita = libro.createFont();
        negrita.setBold(true);
        Font grande = libro.createFont();
        grande.setBold(true);
        grande.setFontHeightInPoints((short) 14);

        estiloTitulo = libro.createCellStyle();
        estiloTitulo.setFont(grande);

        estiloEncabezado = conBordes(libro.createCellStyle());
        estiloEncabezado.setFont(negrita);
        estiloEncabezado.setFillForegroundColor(IndexedColors.GREY_25_PERCENT.getIndex());
        estiloEncabezado.setFillPattern(FillPatternType.SOLID_FOREGROUND);

        estiloCelda = conBordes(libro.createCellStyle());
        estiloCelda.setWrapText(true);

        estiloTotal = conBordes(libro.createCellStyle());
        estiloTotal.setFont(negrita);
        estiloTotal.setFillForegroundColor(IndexedColors.LIGHT_CORNFLOWER_BLUE.getIndex());
        estiloTotal.setFillPattern(FillPatternType.SOLID_FOREGROUND);
    }

    private static CellStyle conBordes(CellStyle s) {
        s.setBorderTop(BorderStyle.THIN);
        s.setBorderBottom(BorderStyle.THIN);
        s.setBorderLeft(BorderStyle.THIN);
        s.setBorderRight(BorderStyle.THIN);
        return s;
    }

    @Override public void titulo(String texto) { escribir(List.of(texto), estiloTitulo); }
    @Override public void encabezados(List<String> c) { columnas = Math.max(columnas, c.size()); escribir(c, estiloEncabezado); }
    @Override public void fila(List<String> c) { escribir(c, estiloCelda); }
    @Override public void filaTotal(List<String> c) { escribir(c, estiloTotal); }
    @Override public void espacio() { filaActual++; }

    private void escribir(List<String> celdas, CellStyle estilo) {
        Row row = hoja.createRow(filaActual++);
        for (int i = 0; i < celdas.size(); i++) {
            var cell = row.createCell(i);
            String v = celdas.get(i);
            if (v != null && v.matches("\\d+")) cell.setCellValue(Integer.parseInt(v));
            else cell.setCellValue(v == null ? "" : v);
            cell.setCellStyle(estilo);
        }
    }

    @Override
    public byte[] terminar() {
        // Anchos fijos (en 1/256 de carácter): autoSizeColumn necesita fuentes del sistema,
        // que un contenedor de servidor no siempre tiene.
        for (int i = 0; i < columnas; i++) {
            hoja.setColumnWidth(i, (i == 0 ? 28 : 20) * 256);
        }
        try (libro; ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            libro.write(out);
            return out.toByteArray();
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    @Override public String tipoContenido() { return "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"; }
    @Override public String extension() { return "xlsx"; }
}
