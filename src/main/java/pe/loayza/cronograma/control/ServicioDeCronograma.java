package pe.loayza.cronograma.control;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.time.temporal.TemporalAdjusters;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

import org.springframework.stereotype.Service;

import pe.loayza.cronograma.config.ReglasNegocio;
import pe.loayza.cronograma.datos.ProcedimientosAlmacenados;
import pe.loayza.cronograma.datos.ProcedimientosAlmacenados.ConteoTurno;
import pe.loayza.cronograma.datos.ProcedimientosAlmacenados.Jornada;
import pe.loayza.cronograma.datos.SedeRepositorio;
import pe.loayza.cronograma.datos.TrabajadoraRepositorio;
import pe.loayza.cronograma.modelo.Horas;
import pe.loayza.cronograma.modelo.Sede;
import pe.loayza.cronograma.modelo.Trabajadora;
import pe.loayza.cronograma.modelo.cronograma.FilaRejilla;
import pe.loayza.cronograma.modelo.cronograma.RejillaSemanal;

/**
 * Arma el cronograma semanal de una sede:
 *   - clona la rejilla base de la semana (Prototype),
 *   - la llena con las jornadas que empareja el stored procedure,
 *   - y pone al pie los conteos MAÑANA/TARDE recalculados por la base de datos.
 * Nunca inventa un dato: si falta una hora, escribe «??».
 */
@Service
public class ServicioDeCronograma {

    /** Registro de prototipos: una rejilla base por semana. */
    private final Map<LocalDate, RejillaSemanal> prototipos = new ConcurrentHashMap<>();

    private final ProcedimientosAlmacenados procedimientos;
    private final TrabajadoraRepositorio trabajadoras;
    private final SedeRepositorio sedes;
    private final ReglasNegocio reglas;

    public ServicioDeCronograma(ProcedimientosAlmacenados procedimientos, TrabajadoraRepositorio trabajadoras,
                                SedeRepositorio sedes, ReglasNegocio reglas) {
        this.procedimientos = procedimientos;
        this.trabajadoras = trabajadoras;
        this.sedes = sedes;
        this.reglas = reglas;
    }

    public static LocalDate lunesDe(LocalDate dia) {
        return dia.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY));
    }

    public RejillaSemanal construir(int sedeId, LocalDate cualquierDia) {
        LocalDate lunes = lunesDe(cualquierDia);
        Sede sede = sedes.buscar(sedeId).orElseThrow(() -> new IllegalArgumentException("Sede no encontrada"));

        RejillaSemanal rejilla = prototipos.computeIfAbsent(lunes, RejillaSemanal::base).clonar();
        rejilla.asignarSede(sede.nombre());

        Map<Integer, FilaRejilla> filas = new LinkedHashMap<>();
        for (Trabajadora t : trabajadoras.paraRejilla(sedeId, lunes)) {
            FilaRejilla fila = new FilaRejilla(t.id(), t.nombreCompleto(), t.rol());
            filas.put(t.id(), fila);
            rejilla.agregarFila(fila);
        }

        List<Jornada> jornadas = procedimientos.jornadasSemana(sedeId, lunes);
        for (Jornada j : jornadas) {
            FilaRejilla fila = filas.get(j.trabajadoraId());
            if (fila == null) continue;
            int dia = (int) ChronoUnit.DAYS.between(lunes, j.fecha());
            fila.agregarJornada(dia, Horas.cronograma(j.entrada()) + " - " + Horas.cronograma(j.salida()));
        }

        for (int d = 0; d < 7; d++) {
            if (rejilla.feriado(d) != null) {
                for (FilaRejilla f : rejilla.filas()) f.ponerSiVacia(d, "FERIADO");
            }
        }

        for (ConteoTurno c : procedimientos.conteoTurnos(sedeId, lunes, reglas.corteTarde())) {
            int dia = (int) ChronoUnit.DAYS.between(lunes, c.fecha());
            rejilla.asignarConteo(dia, c.manana(), c.tarde());
        }
        return rejilla;
    }
}
