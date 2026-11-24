package pe.loayza.cronograma.vista.reporte;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;

import pe.loayza.cronograma.datos.MarcacionRepositorio.VistaMarcacion;
import pe.loayza.cronograma.modelo.verificacion.ResultadoVerificacion;

/** Abstracción refinada del Bridge: todas las marcaciones de un día, con sus alertas. */
public class ReporteMarcacionesDelDia extends Reporte {

    private final LocalDate fecha;
    private final List<VistaMarcacion> marcaciones;
    private final Map<Long, List<ResultadoVerificacion>> evidencias;

    public ReporteMarcacionesDelDia(FormatoSalida formato, LocalDate fecha, List<VistaMarcacion> marcaciones,
                                    Map<Long, List<ResultadoVerificacion>> evidencias) {
        super(formato);
        this.fecha = fecha;
        this.marcaciones = marcaciones;
        this.evidencias = evidencias;
    }

    @Override
    protected void construir() {
        formato.titulo("MARCACIONES DEL " + fecha);
        formato.encabezados(List.of("HORA", "TRABAJADORA", "ROL", "SEDE", "TIPO", "ESTADO", "ORIGEN", "ALERTAS", "NOTA"));
        for (VistaMarcacion m : marcaciones) {
            String alertas = evidencias.getOrDefault(m.id(), List.of()).stream()
                    .filter(r -> !r.esOk()).map(ResultadoVerificacion::detalle)
                    .reduce((a, b) -> a + " | " + b).orElse("");
            formato.fila(List.of(m.horaLegible(), m.trabajadora(), m.rolLegible(), m.sede(), m.tipoLegible(),
                    m.estado(), m.origen(), alertas, m.nota()));
        }
    }

    @Override
    protected String nombreBase() {
        return "Marcaciones_" + fecha;
    }
}
