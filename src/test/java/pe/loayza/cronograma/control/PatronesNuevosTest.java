package pe.loayza.cronograma.control;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.util.List;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import pe.loayza.cronograma.control.canal.CanalManual;
import pe.loayza.cronograma.control.canal.FabricaDeCanal;
import pe.loayza.cronograma.modelo.cronograma.FilaRejilla;
import pe.loayza.cronograma.modelo.cronograma.RejillaSemanal;
import pe.loayza.cronograma.modelo.verificacion.Veredicto;
import pe.loayza.cronograma.vista.qr.AdaptadorZxing;
import pe.loayza.cronograma.vista.qr.GeneradorQR;
import pe.loayza.cronograma.vista.reporte.ExportacionCsv;
import pe.loayza.cronograma.vista.reporte.ExportacionExcel;
import pe.loayza.cronograma.vista.reporte.Reporte;

/** Casos de prueba de Factory Method, Abstract Factory y Adapter. */
class PatronesNuevosTest {

    private static RejillaSemanal rejilla() {
        RejillaSemanal r = RejillaSemanal.base(LocalDate.of(2026, 11, 23)).clonar();
        r.asignarSede("Miraflores");
        FilaRejilla f = new FilaRejilla(1, "Daniela Ríos", "PODOLOGA");
        f.agregarJornada(0, "10:02AM - 8:15PM");
        r.agregarFila(f);
        return r;
    }

    @Test
    @DisplayName("Factory Method: cada exportación crea su propio formato")
    void factoryMethod() {
        Reporte csv = new ExportacionCsv().cronograma(rejilla());
        String texto = new String(csv.generar(), StandardCharsets.UTF_8);
        assertTrue(csv.nombreArchivo().endsWith(".csv"));
        assertTrue(texto.contains("DANIELA RÍOS;PODÓLOGA;10:02AM - 8:15PM"));

        Reporte xlsx = new ExportacionExcel().cronograma(rejilla());
        byte[] bytes = xlsx.generar();
        assertTrue(xlsx.nombreArchivo().endsWith(".xlsx"));
        assertEquals('P', bytes[0]);   // un .xlsx es un ZIP: empieza con «PK»
        assertEquals('K', bytes[1]);
    }

    @Test
    @DisplayName("Factory registry: la fábrica entrega el creador por su clave")
    void fabricaDeFormatos() {
        FabricaDeFormatos f = new FabricaDeFormatos(List.of(new ExportacionExcel(), new ExportacionCsv()));
        assertTrue(f.obtener("CSV") instanceof ExportacionCsv);
        assertTrue(f.obtener(null) instanceof ExportacionExcel);
    }

    @Test
    @DisplayName("Abstract Factory: la familia manual aprueba lo que la de la app mandaría a revisión")
    void abstractFactory() {
        FabricaDeCanal manual = new CanalManual();
        assertEquals("MANUAL", manual.origen());
        assertEquals("APROBADA", manual.crearPoliticaDeEstado().estadoInicial(Veredicto.DUDA).nombre());
        assertEquals("EN_REVISION", manual.crearPoliticaDeEstado().estadoInicial(Veredicto.FALLA).nombre());
        assertEquals("Registro manual", manual.crearVerificaciones().nombre());
    }

    @Test
    @DisplayName("Adapter: ZXing queda detrás de la interfaz GeneradorQR")
    void adapter() {
        GeneradorQR qr = new AdaptadorZxing();
        assertTrue(qr.comoImagen("https://ejemplo.pe/?activar=123456").startsWith("data:image/png;base64,"));
    }
}
