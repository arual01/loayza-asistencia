package pe.loayza.cronograma.modelo.cronograma;

import java.time.LocalDate;
import java.time.format.TextStyle;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;

import pe.loayza.cronograma.modelo.CalendarioFeriadosPeru;

/**
 * Patrón PROTOTYPE — capa Modelo.
 *
 * La rejilla semanal (lunes a domingo, cabeceras «LUNES 2», feriados, etiqueta del mes)
 * es IDÉNTICA para las 7 sedes en una misma semana. Se construye una vez —consultando el
 * calendario de feriados— y luego se CLONA para cada sede con {@link #clonar()}, en vez de
 * recalcular todo siete veces.
 *
 * La copia es PROFUNDA: cada sede recibe sus propias filas y conteos, así que llenar la
 * rejilla de Lince nunca altera la de Miraflores.
 */
public class RejillaSemanal {

    private static final Locale ES = Locale.forLanguageTag("es-PE");

    private final LocalDate lunes;
    private final List<LocalDate> dias;
    private final List<String> cabeceras;
    private final List<String> feriados;          // nombre del feriado o null, por día
    private final String etiquetaMes;
    private String sede = "";
    private List<FilaRejilla> filas = new ArrayList<>();
    private int[] manana = new int[7];
    private int[] tarde = new int[7];

    /** Construcción «costosa»: sólo la hace el prototipo base de cada semana. */
    public static RejillaSemanal base(LocalDate lunes) {
        return new RejillaSemanal(lunes);
    }

    private RejillaSemanal(LocalDate lunes) {
        this.lunes = lunes;
        List<LocalDate> d = new ArrayList<>();
        List<String> c = new ArrayList<>();
        List<String> f = new ArrayList<>();
        CalendarioFeriadosPeru calendario = CalendarioFeriadosPeru.getInstance();
        for (int i = 0; i < 7; i++) {
            LocalDate dia = lunes.plusDays(i);
            d.add(dia);
            c.add(dia.getDayOfWeek().getDisplayName(TextStyle.FULL, ES).toUpperCase(ES) + " " + dia.getDayOfMonth());
            f.add(calendario.nombre(dia).orElse(null));
        }
        this.dias = Collections.unmodifiableList(d);
        this.cabeceras = Collections.unmodifiableList(c);
        this.feriados = Collections.unmodifiableList(f);
        String mesIni = lunes.getMonth().getDisplayName(TextStyle.FULL, ES).toUpperCase(ES);
        String mesFin = lunes.plusDays(6).getMonth().getDisplayName(TextStyle.FULL, ES).toUpperCase(ES);
        this.etiquetaMes = mesIni.equals(mesFin) ? mesIni : mesIni + " - " + mesFin;
    }

    /** Constructor de copia: base del clon. */
    private RejillaSemanal(RejillaSemanal o) {
        this.lunes = o.lunes;
        this.dias = o.dias;              // inmutables: se pueden compartir
        this.cabeceras = o.cabeceras;
        this.feriados = o.feriados;
        this.etiquetaMes = o.etiquetaMes;
        this.sede = o.sede;
        this.filas = new ArrayList<>();
        for (FilaRejilla f : o.filas) this.filas.add(f.copiar());
        this.manana = o.manana.clone();
        this.tarde = o.tarde.clone();
    }

    /** La operación del patrón: devuelve una copia profunda e independiente. */
    public RejillaSemanal clonar() {
        return new RejillaSemanal(this);
    }

    public void asignarSede(String sede) { this.sede = sede; }
    public void agregarFila(FilaRejilla fila) { this.filas.add(fila); }
    public void asignarConteo(int dia, int m, int t) { manana[dia] = m; tarde[dia] = t; }

    public LocalDate lunes() { return lunes; }
    public List<LocalDate> dias() { return dias; }
    public List<String> cabeceras() { return cabeceras; }
    public String feriado(int dia) { return feriados.get(dia); }
    public String etiquetaMes() { return etiquetaMes; }
    public String sede() { return sede; }
    public List<FilaRejilla> filas() { return filas; }
    public int manana(int dia) { return manana[dia]; }
    public int tarde(int dia) { return tarde[dia]; }
}
