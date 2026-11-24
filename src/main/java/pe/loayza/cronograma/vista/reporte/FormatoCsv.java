package pe.loayza.cronograma.vista.reporte;

import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.stream.Collectors;

/** Implementador concreto del Bridge: CSV con «;» (el separador que usa Excel en español). */
public class FormatoCsv implements FormatoSalida {

    private final StringBuilder sb = new StringBuilder("﻿"); // BOM: Excel lee bien las tildes

    @Override public void titulo(String texto) { linea(List.of(texto)); }
    @Override public void encabezados(List<String> c) { linea(c); }
    @Override public void fila(List<String> c) { linea(c); }
    @Override public void filaTotal(List<String> c) { linea(c); }
    @Override public void espacio() { sb.append("\r\n"); }

    private void linea(List<String> celdas) {
        sb.append(celdas.stream().map(FormatoCsv::escapar).collect(Collectors.joining(";"))).append("\r\n");
    }

    private static String escapar(String v) {
        if (v == null) return "";
        if (v.contains(";") || v.contains("\"") || v.contains("\n")) {
            return "\"" + v.replace("\"", "\"\"") + "\"";
        }
        return v;
    }

    @Override public byte[] terminar() { return sb.toString().getBytes(StandardCharsets.UTF_8); }
    @Override public String tipoContenido() { return "text/csv; charset=UTF-8"; }
    @Override public String extension() { return "csv"; }
}
