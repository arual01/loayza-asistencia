package pe.loayza.cronograma.vista.reporte;

import java.util.ArrayList;
import java.util.List;

import pe.loayza.cronograma.modelo.cronograma.FilaRejilla;
import pe.loayza.cronograma.modelo.cronograma.RejillaSemanal;

/**
 * Abstracción refinada del Bridge: el cronograma semanal de una sede, en el mismo
 * formato que ya conoce la empresa (HORARIO PERSONAL ..., una fila por trabajadora,
 * conteos MAÑANA/TARDE al pie). La diferencia: los conteos los calcula la base de datos.
 */
public class ReporteSemanalSede extends Reporte {

    private final RejillaSemanal rejilla;

    public ReporteSemanalSede(FormatoSalida formato, RejillaSemanal rejilla) {
        super(formato);
        this.rejilla = rejilla;
    }

    @Override
    protected void construir() {
        formato.titulo(rejilla.etiquetaMes());
        formato.titulo("HORARIO PERSONAL " + rejilla.sede().toUpperCase());
        List<String> cab = new ArrayList<>();
        cab.add("PERSONAL");
        cab.add("ROL");
        cab.addAll(rejilla.cabeceras());
        formato.encabezados(cab);
        for (FilaRejilla f : rejilla.filas()) {
            List<String> fila = new ArrayList<>();
            fila.add(f.nombre().toUpperCase());
            fila.add("CAJERA".equals(f.rol()) ? "CAJERA" : "PODÓLOGA");
            for (int d = 0; d < 7; d++) fila.add(f.celda(d));
            formato.fila(fila);
        }
        List<String> manana = new ArrayList<>(List.of("MAÑANA", ""));
        List<String> tarde = new ArrayList<>(List.of("TARDE", ""));
        for (int d = 0; d < 7; d++) {
            manana.add(String.valueOf(rejilla.manana(d)));
            tarde.add(String.valueOf(rejilla.tarde(d)));
        }
        formato.filaTotal(manana);
        formato.filaTotal(tarde);
    }

    @Override
    protected String nombreBase() {
        return "Cronograma_" + rejilla.sede().replace(' ', '_') + "_" + rejilla.lunes();
    }
}
