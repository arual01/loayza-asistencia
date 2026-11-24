package pe.loayza.cronograma.config;

import java.time.Duration;
import java.time.LocalTime;
import java.time.ZoneId;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

/**
 * Todas las reglas numéricas del negocio en un solo lugar, con nombre.
 * Evita el antipatrón «Magic Numbers»: ningún 6, 200 o 180 vive suelto en el código.
 */
@Component
public class ReglasNegocio {

    private final ZoneId zona;
    private final String rutaAdmin;
    private final int limiteDiario;
    private final Duration intervaloMinimo;
    private final Duration vidaToken;
    private final double precisionMaxima;
    private final Duration vidaActivacion;
    private final LocalTime corteTarde;

    public ReglasNegocio(
            @Value("${loayza.zona-horaria}") String zona,
            @Value("${loayza.admin.ruta}") String rutaAdmin,
            @Value("${loayza.marcacion.limite-diario}") int limiteDiario,
            @Value("${loayza.marcacion.intervalo-minimo-minutos}") int intervaloMinimo,
            @Value("${loayza.marcacion.token-vida-segundos}") int vidaToken,
            @Value("${loayza.geocerca.precision-maxima-metros}") double precisionMaxima,
            @Value("${loayza.activacion.vida-minutos}") int vidaActivacion,
            @Value("${loayza.cronograma.hora-corte-tarde}") String corteTarde) {
        this.zona = ZoneId.of(zona);
        this.rutaAdmin = rutaAdmin.replaceAll("^/+|/+$", "");
        this.limiteDiario = limiteDiario;
        this.intervaloMinimo = Duration.ofMinutes(intervaloMinimo);
        this.vidaToken = Duration.ofSeconds(vidaToken);
        this.precisionMaxima = precisionMaxima;
        this.vidaActivacion = Duration.ofMinutes(vidaActivacion);
        this.corteTarde = LocalTime.parse(corteTarde);
    }

    public ZoneId zona() { return zona; }
    public String rutaAdmin() { return rutaAdmin; }
    public String baseAdmin() { return "/" + rutaAdmin; }
    public int limiteDiario() { return limiteDiario; }
    public Duration intervaloMinimo() { return intervaloMinimo; }
    public Duration vidaToken() { return vidaToken; }
    public double precisionMaxima() { return precisionMaxima; }
    public Duration vidaActivacion() { return vidaActivacion; }
    public LocalTime corteTarde() { return corteTarde; }
}
