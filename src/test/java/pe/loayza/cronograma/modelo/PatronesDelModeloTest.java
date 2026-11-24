package pe.loayza.cronograma.modelo;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.Instant;
import java.time.LocalDate;
import java.util.List;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import pe.loayza.cronograma.modelo.cronograma.FilaRejilla;
import pe.loayza.cronograma.modelo.cronograma.RejillaSemanal;
import pe.loayza.cronograma.modelo.estado.EstadoEnRevision;
import pe.loayza.cronograma.modelo.estado.EstadoRegistrada;
import pe.loayza.cronograma.modelo.estado.TransicionInvalidaException;
import pe.loayza.cronograma.modelo.memento.RecuerdoDeMarcacion;
import pe.loayza.cronograma.modelo.verificacion.ContextoVerificacion;
import pe.loayza.cronograma.modelo.verificacion.ResultadoVerificacion;
import pe.loayza.cronograma.modelo.verificacion.Veredicto;
import pe.loayza.cronograma.modelo.verificacion.Verificacion;
import pe.loayza.cronograma.modelo.verificacion.VerificacionCompuesta;
import pe.loayza.cronograma.modelo.verificacion.VerificacionConEvidencia;
import pe.loayza.cronograma.modelo.verificacion.VerificacionGeocerca;
import pe.loayza.cronograma.modelo.verificacion.VerificacionTrabajadoraValidada;

/** Casos de prueba de los patrones de la capa Modelo (sin base de datos). */
class PatronesDelModeloTest {

    private static final Sede MIRAFLORES = new Sede(7, "Miraflores", "Av. Larco 345", -12.120938, -77.028813, 200, true);
    private static final Trabajadora DANIELA = new Trabajadora(1, "Daniela", "Ríos", "PODOLOGA", 7, "Miraflores", "ACTIVA");

    private static Marcacion marcacion(Instant hora) {
        return Marcacion.builder().id(10L).trabajadora(1).sede(7).tipo(TipoMarcacion.ENTRADA)
                .horaServidor(hora).fecha(LocalDate.of(2026, 11, 24)).estado(EstadoEnRevision.INSTANCIA).build();
    }

    private static ContextoVerificacion contexto(Trabajadora t, Double lat, Double lon, Double precision) {
        return contexto(t, lat, lon, precision, null, TipoMarcacion.ENTRADA);
    }

    private static ContextoVerificacion contexto(Trabajadora t, Double lat, Double lon, Double precision,
                                                 TipoMarcacion elegido, TipoMarcacion esperado) {
        SolicitudMarcacion s = new SolicitudMarcacion(t.id(), 7, null, lat, lon, precision, null, "", null, null,
                new byte[1], "image/jpeg", elegido);
        return new ContextoVerificacion(s, t, MIRAFLORES, Instant.now(), esperado);
    }

    @Test
    @DisplayName("Secuencia: ella elige; una salida sin entrada previa va a revisión, no se bloquea")
    void secuencia() {
        var v = new pe.loayza.cronograma.modelo.verificacion.VerificacionSecuencia();
        assertEquals(Veredicto.OK, v.verificar(contexto(DANIELA, null, null, null, TipoMarcacion.SALIDA, TipoMarcacion.SALIDA)).veredicto());
        assertEquals(Veredicto.DUDA, v.verificar(contexto(DANIELA, null, null, null, TipoMarcacion.SALIDA, TipoMarcacion.ENTRADA)).veredicto());
        assertEquals(Veredicto.OK, v.verificar(contexto(DANIELA, null, null, null, null, TipoMarcacion.ENTRADA)).veredicto());
    }

    @Test
    @DisplayName("Builder: no deja crear una marcación incompleta")
    void builderValida() {
        assertThrows(NullPointerException.class, () -> Marcacion.builder().trabajadora(1).sede(7).build());
    }

    @Test
    @DisplayName("State: EN_REVISION → aprobar → APROBADA, y queda intervenida")
    void stateAprobar() {
        Marcacion m = marcacion(Instant.parse("2026-11-24T15:02:00Z"));
        assertFalse(m.cuentaEnCronograma());
        m.aprobar();
        assertEquals("APROBADA", m.estado().nombre());
        assertTrue(m.cuentaEnCronograma());
        assertTrue(m.intervenida());
    }

    @Test
    @DisplayName("State: una marcación RECHAZADA no se puede aprobar")
    void stateTransicionIlegal() {
        Marcacion m = marcacion(Instant.now());
        m.rechazar();
        assertThrows(TransicionInvalidaException.class, m::aprobar);
    }

    @Test
    @DisplayName("Memento: deshacer devuelve el estado y la hora anteriores")
    void memento() {
        Instant original = Instant.parse("2026-11-24T15:02:00Z");
        Marcacion m = marcacion(original);
        RecuerdoDeMarcacion recuerdo = m.crearRecuerdo();
        m.corregirHora(Instant.parse("2026-11-24T14:00:00Z"));
        m.aprobar();
        m.restaurar(RecuerdoDeMarcacion.deserializar(recuerdo.serializar()));
        assertEquals("EN_REVISION", m.estado().nombre());
        assertEquals(original, m.horaServidor());
        assertFalse(m.intervenida());
    }

    @Test
    @DisplayName("Composite + Decorator: el grupo da el peor veredicto y se guarda la evidencia de cada hoja")
    void compositeYDecorator() {
        Verificacion siempreOk = new Verificacion() {
            public String nombre() { return "Siempre OK"; }
            public ResultadoVerificacion verificar(ContextoVerificacion c) { return ResultadoVerificacion.ok(nombre(), "bien"); }
        };
        Trabajadora nueva = new Trabajadora(2, "Ana", "Pérez", "PODOLOGA", 7, "Miraflores", "POR_VALIDAR");
        Verificacion arbol = new VerificacionCompuesta("Antifraude")
                .agregar(new VerificacionConEvidencia(siempreOk))
                .agregar(new VerificacionCompuesta("Identidad")
                        .agregar(new VerificacionConEvidencia(new VerificacionTrabajadoraValidada())));
        ContextoVerificacion c = contexto(nueva, null, null, null);
        assertEquals(Veredicto.DUDA, arbol.verificar(c).veredicto());
        assertEquals(2, c.evidencias().size());
    }

    @Test
    @DisplayName("Geocerca: dentro de Miraflores = OK; en Los Olivos = FALLA (a revisión, no rechazo)")
    void geocerca() {
        VerificacionGeocerca g = new VerificacionGeocerca(500);
        assertEquals(Veredicto.OK, g.verificar(contexto(DANIELA, -12.12095, -77.02880, 30.0)).veredicto());
        assertEquals(Veredicto.FALLA, g.verificar(contexto(DANIELA, -11.990812, -77.067188, 30.0)).veredicto());
        assertEquals(Veredicto.DUDA, g.verificar(contexto(DANIELA, null, null, null)).veredicto());
    }

    @Test
    @DisplayName("Singleton: siempre la misma instancia; Semana Santa 2026 calculada")
    void singleton() {
        assertSame(CalendarioFeriadosPeru.getInstance(), CalendarioFeriadosPeru.getInstance());
        assertTrue(CalendarioFeriadosPeru.getInstance().esFeriado(LocalDate.of(2026, 4, 2)));   // Jueves Santo
        assertTrue(CalendarioFeriadosPeru.getInstance().esFeriado(LocalDate.of(2026, 7, 28)));  // Fiestas Patrias
        assertFalse(CalendarioFeriadosPeru.getInstance().esFeriado(LocalDate.of(2026, 11, 24)));
    }

    @Test
    @DisplayName("Prototype: el clon es independiente del prototipo")
    void prototype() {
        RejillaSemanal base = RejillaSemanal.base(LocalDate.of(2026, 7, 27));
        RejillaSemanal lince = base.clonar();
        RejillaSemanal surco = base.clonar();
        lince.asignarSede("Lince");
        lince.agregarFila(new FilaRejilla(1, "Daniela Ríos", "PODOLOGA"));
        assertNotSame(lince, surco);
        assertTrue(surco.filas().isEmpty());
        assertEquals(List.of("LUNES 27", "MARTES 28", "MIÉRCOLES 29", "JUEVES 30", "VIERNES 31", "SÁBADO 1", "DOMINGO 2"),
                lince.cabeceras());
        assertEquals("Fiestas Patrias", lince.feriado(1));
    }

    @Test
    @DisplayName("Estados: REGISTRADA cuenta en el cronograma; EN_REVISION no")
    void cuentaEnCronograma() {
        assertTrue(EstadoRegistrada.INSTANCIA.cuentaEnCronograma());
        assertFalse(EstadoEnRevision.INSTANCIA.cuentaEnCronograma());
    }
}
