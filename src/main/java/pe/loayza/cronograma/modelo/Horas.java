package pe.loayza.cronograma.modelo;

import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.Locale;

/** Formatos de hora en la zona de Lima. */
public final class Horas {

    public static final ZoneId LIMA = ZoneId.of("America/Lima");
    private static final DateTimeFormatter LEGIBLE =
            DateTimeFormatter.ofPattern("h:mm a", Locale.forLanguageTag("es-PE"));
    private static final DateTimeFormatter CRONOGRAMA =
            DateTimeFormatter.ofPattern("h:mma", Locale.US);
    private static final DateTimeFormatter HH_MM = DateTimeFormatter.ofPattern("HH:mm");

    private Horas() { }

    /** «10:02 a. m.» — para las trabajadoras y el panel. */
    public static String legible(Instant i) {
        return i == null ? "" : LEGIBLE.format(i.atZone(LIMA));
    }

    /** «10:02AM» — el mismo estilo del Excel que ya usan. */
    public static String cronograma(Instant i) {
        return i == null ? "??" : CRONOGRAMA.format(i.atZone(LIMA));
    }

    /** «14:05» — para los campos de hora de los formularios. */
    public static String hhmm(Instant i) {
        return i == null ? "" : HH_MM.format(i.atZone(LIMA));
    }
}
