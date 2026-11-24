package pe.loayza.cronograma.vista.reporte;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;

import pe.loayza.cronograma.datos.MarcacionRepositorio.VistaMarcacion;
import pe.loayza.cronograma.modelo.cronograma.RejillaSemanal;
import pe.loayza.cronograma.modelo.verificacion.ResultadoVerificacion;

/**
 * Patrón FACTORY METHOD — el «Creador» — capa Vista.
 *
 * Sabe armar los reportes (cronograma semanal, marcaciones del día), pero deja que cada
 * SUBCLASE decida qué formato crear, a través del método fábrica {@link #crearFormato()}.
 *
 *   Exportacion (creador)          FormatoSalida (producto)
 *   ├── ExportacionExcel  ──crea──► FormatoExcel
 *   └── ExportacionCsv    ──crea──► FormatoCsv
 *
 * Añadir PDF = una subclase {@code ExportacionPdf} + un {@code FormatoPdf}. Ni esta clase
 * ni los controladores cambian.
 *
 * Además conecta con el BRIDGE: el formato creado es el «implementador» que recibe el
 * reporte (la «abstracción»).
 */
public abstract class Exportacion {

    /** Nombre con el que el panel la pide: «xlsx», «csv». */
    public abstract String clave();

    /** EL MÉTODO FÁBRICA: cada subclase crea su propio formato. */
    protected abstract FormatoSalida crearFormato();

    public Reporte cronograma(RejillaSemanal rejilla) {
        return new ReporteSemanalSede(crearFormato(), rejilla);
    }

    public Reporte marcacionesDelDia(LocalDate fecha, List<VistaMarcacion> marcaciones,
                                     Map<Long, List<ResultadoVerificacion>> evidencias) {
        return new ReporteMarcacionesDelDia(crearFormato(), fecha, marcaciones, evidencias);
    }
}
