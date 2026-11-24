package pe.loayza.cronograma.modelo.verificacion;

import pe.loayza.cronograma.modelo.Sede;
import pe.loayza.cronograma.modelo.SolicitudMarcacion;

/**
 * Hoja — vector de fraude 3: «falsear el GPS» / marcar lejos de la sede.
 *
 * Geocerca sensible a la PRECISIÓN que declara el celular: 5 de las 7 sedes están en
 * pisos altos (Lince piso 12, Miraflores piso 6) donde el GPS es malo. Ninguna fila
 * rechaza: fuera de la cerca la marcación va a revisión, no a la basura.
 *
 *   distancia + precisión ≤ radio  → OK (dentro con seguridad)
 *   distancia − precisión ≤ radio  → OK (plausible, se anota)
 *   distancia − precisión > radio  → FALLA (fuera → revisión)
 *   precisión > máximo o sin GPS   → DUDA (indeterminado → revisión)
 */
public class VerificacionGeocerca implements Verificacion {

    private final double precisionMaxima;

    public VerificacionGeocerca(double precisionMaxima) {
        this.precisionMaxima = precisionMaxima;
    }

    @Override public String nombre() { return "Ubicación en la sede"; }

    @Override
    public ResultadoVerificacion verificar(ContextoVerificacion c) {
        SolicitudMarcacion s = c.solicitud();
        Sede sede = c.sede();
        if (s.latitud() == null || s.longitud() == null) {
            return ResultadoVerificacion.duda(nombre(), "El celular no envió ubicación");
        }
        if (!sede.tieneCoordenadas()) {
            return ResultadoVerificacion.duda(nombre(), "La sede no tiene coordenadas configuradas");
        }
        double precision = s.precisionM() == null ? precisionMaxima + 1 : s.precisionM();
        if (precision > precisionMaxima) {
            return ResultadoVerificacion.duda(nombre(), "Ubicación imprecisa (±" + Math.round(precision) + " m)");
        }
        double distancia = sede.distanciaA(s.latitud(), s.longitud());
        long d = Math.round(distancia), p = Math.round(precision);
        if (distancia + precision <= sede.radioM()) {
            return ResultadoVerificacion.ok(nombre(), "Dentro: a " + d + " m (±" + p + " m)");
        }
        if (distancia - precision <= sede.radioM()) {
            return ResultadoVerificacion.ok(nombre(), "Plausible: a " + d + " m (±" + p + " m)");
        }
        return ResultadoVerificacion.falla(nombre(), "Fuera de la sede: a " + d + " m (±" + p + " m)");
    }
}
