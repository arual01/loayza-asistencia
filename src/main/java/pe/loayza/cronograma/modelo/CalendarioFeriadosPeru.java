package pe.loayza.cronograma.modelo;

import java.time.LocalDate;
import java.time.Month;
import java.util.Collections;
import java.util.Map;
import java.util.Optional;
import java.util.TreeMap;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Patrón SINGLETON — capa Modelo.
 *
 * Los feriados nacionales del Perú son UNO SOLO para todo el sistema: todas las sedes,
 * todas las semanas y todos los reportes consultan el mismo calendario. Tener dos
 * instancias no tiene sentido y duplicaría el cálculo de la Semana Santa.
 *
 *  - Constructor privado: nadie puede hacer {@code new CalendarioFeriadosPeru()}.
 *  - {@link #getInstance()} con doble verificación + {@code volatile}: seguro aunque
 *    lleguen varias marcaciones a la vez (varios hilos del servidor).
 *  - Carga perezosa por año: cada año se calcula una sola vez y queda en caché.
 */
public final class CalendarioFeriadosPeru {

    private static volatile CalendarioFeriadosPeru instancia;

    private final Map<Integer, Map<LocalDate, String>> porAnio = new ConcurrentHashMap<>();

    private CalendarioFeriadosPeru() { }

    public static CalendarioFeriadosPeru getInstance() {
        CalendarioFeriadosPeru local = instancia;
        if (local == null) {
            synchronized (CalendarioFeriadosPeru.class) {
                local = instancia;
                if (local == null) {
                    instancia = local = new CalendarioFeriadosPeru();
                }
            }
        }
        return local;
    }

    public boolean esFeriado(LocalDate dia) {
        return feriadosDe(dia.getYear()).containsKey(dia);
    }

    public Optional<String> nombre(LocalDate dia) {
        return Optional.ofNullable(feriadosDe(dia.getYear()).get(dia));
    }

    public Map<LocalDate, String> feriadosDe(int anio) {
        return porAnio.computeIfAbsent(anio, CalendarioFeriadosPeru::calcular);
    }

    private static Map<LocalDate, String> calcular(int anio) {
        Map<LocalDate, String> f = new TreeMap<>();
        f.put(LocalDate.of(anio, Month.JANUARY, 1), "Año Nuevo");
        LocalDate pascua = domingoDePascua(anio);
        f.put(pascua.minusDays(3), "Jueves Santo");
        f.put(pascua.minusDays(2), "Viernes Santo");
        f.put(LocalDate.of(anio, Month.MAY, 1), "Día del Trabajo");
        f.put(LocalDate.of(anio, Month.JUNE, 7), "Batalla de Arica y Día de la Bandera");
        f.put(LocalDate.of(anio, Month.JUNE, 29), "San Pedro y San Pablo");
        f.put(LocalDate.of(anio, Month.JULY, 23), "Día de la Fuerza Aérea del Perú");
        f.put(LocalDate.of(anio, Month.JULY, 28), "Fiestas Patrias");
        f.put(LocalDate.of(anio, Month.JULY, 29), "Fiestas Patrias");
        f.put(LocalDate.of(anio, Month.AUGUST, 6), "Batalla de Junín");
        f.put(LocalDate.of(anio, Month.AUGUST, 30), "Santa Rosa de Lima");
        f.put(LocalDate.of(anio, Month.OCTOBER, 8), "Combate de Angamos");
        f.put(LocalDate.of(anio, Month.NOVEMBER, 1), "Todos los Santos");
        f.put(LocalDate.of(anio, Month.DECEMBER, 8), "Inmaculada Concepción");
        f.put(LocalDate.of(anio, Month.DECEMBER, 9), "Batalla de Ayacucho");
        f.put(LocalDate.of(anio, Month.DECEMBER, 25), "Navidad");
        return Collections.unmodifiableMap(f);
    }

    /** Algoritmo de Meeus/Jones/Butcher para el calendario gregoriano. */
    static LocalDate domingoDePascua(int y) {
        int a = y % 19, b = y / 100, c = y % 100, d = b / 4, e = b % 4;
        int f = (b + 8) / 25, g = (b - f + 1) / 3, h = (19 * a + b - d - g + 15) % 30;
        int i = c / 4, k = c % 4, l = (32 + 2 * e + 2 * i - h - k) % 7;
        int m = (a + 11 * h + 22 * l) / 451;
        int mes = (h + l - 7 * m + 114) / 31, dia = ((h + l - 7 * m + 114) % 31) + 1;
        return LocalDate.of(y, mes, dia);
    }
}
