package pe.loayza.cronograma.vista.observador;

import java.io.IOException;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CopyOnWriteArrayList;

import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import pe.loayza.cronograma.modelo.Horas;
import pe.loayza.cronograma.modelo.Marcacion;
import pe.loayza.cronograma.modelo.verificacion.ResultadoVerificacion;

/**
 * Observador concreto: empuja cada marcación nueva al navegador de la administradora,
 * en vivo, mediante Server-Sent Events. Es lo que se ve en la exposición: la trabajadora
 * toca ENVIAR en el celular y la tarjeta aparece en la laptop sin recargar la página.
 */
@Component
public class PanelEnVivo implements ObservadorDeMarcaciones {

    private final List<SseEmitter> conexiones = new CopyOnWriteArrayList<>();

    /** Cada pestaña del panel abierta es una conexión. */
    public SseEmitter conectar() {
        SseEmitter emitter = new SseEmitter(0L);
        conexiones.add(emitter);
        emitter.onCompletion(() -> conexiones.remove(emitter));
        emitter.onTimeout(() -> conexiones.remove(emitter));
        emitter.onError(e -> conexiones.remove(emitter));
        try {
            emitter.send(SseEmitter.event().comment("conectado"));
        } catch (IOException e) {
            conexiones.remove(emitter);
        }
        return emitter;
    }

    @Override
    public void alRegistrarse(EventoMarcacion e) {
        Marcacion m = e.marcacion();
        Map<String, Object> datos = new LinkedHashMap<>();
        datos.put("id", m.id());
        datos.put("hora", Horas.legible(m.horaServidor()));
        datos.put("trabajadora", e.trabajadora().nombreCompleto());
        datos.put("rol", e.trabajadora().rolLegible());
        datos.put("sede", e.sede().nombre());
        datos.put("sedeId", e.sede().id());
        datos.put("tipo", m.tipo().legible());
        datos.put("estado", m.estado().nombre());
        datos.put("fotoId", m.fotoId());
        datos.put("nota", m.nota());
        datos.put("alertas", e.evidencias().stream().filter(r -> !r.esOk()).map(ResultadoVerificacion::detalle).toList());
        enviar("marcacion", datos);
    }

    /** Latido cada 25 s para que ningún proxy corte la conexión por inactividad. */
    @Scheduled(fixedRate = 25_000)
    public void latido() {
        for (SseEmitter emitter : conexiones) {
            try {
                emitter.send(SseEmitter.event().comment("latido"));
            } catch (Exception ex) {
                conexiones.remove(emitter);
            }
        }
    }

    private void enviar(String nombre, Object datos) {
        for (SseEmitter emitter : conexiones) {
            try {
                emitter.send(SseEmitter.event().name(nombre).data(datos));
            } catch (Exception ex) {
                conexiones.remove(emitter);
            }
        }
    }
}
