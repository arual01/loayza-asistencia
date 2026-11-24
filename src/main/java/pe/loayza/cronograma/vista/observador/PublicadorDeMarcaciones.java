package pe.loayza.cronograma.vista.observador;

import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

/**
 * Patrón OBSERVER — el «Sujeto» (publicador) — capa Vista.
 *
 * Mantiene la lista de observadores y les avisa cuando llega una marcación. Hoy los
 * suscritos son el panel en vivo (la laptop de la administradora) y la bitácora de
 * auditoría; mañana puede sumarse un aviso por correo sin tocar una línea del servicio
 * de marcación.
 *
 * Spring entrega al constructor TODOS los beans que implementan el observador, y aquí
 * se suscriben uno por uno de forma explícita.
 */
@Component
public class PublicadorDeMarcaciones {

    private static final Logger log = LoggerFactory.getLogger(PublicadorDeMarcaciones.class);

    private final List<ObservadorDeMarcaciones> observadores = new CopyOnWriteArrayList<>();

    public PublicadorDeMarcaciones(List<ObservadorDeMarcaciones> iniciales) {
        iniciales.forEach(this::suscribir);
    }

    public void suscribir(ObservadorDeMarcaciones o) {
        observadores.add(o);
    }

    public void desuscribir(ObservadorDeMarcaciones o) {
        observadores.remove(o);
    }

    public void notificar(EventoMarcacion evento) {
        for (ObservadorDeMarcaciones o : observadores) {
            try {
                o.alRegistrarse(evento);
            } catch (RuntimeException e) {
                // Un observador que falla no puede tumbar la marcación ni a los demás.
                log.warn("El observador {} falló: {}", o.getClass().getSimpleName(), e.getMessage());
            }
        }
    }
}
