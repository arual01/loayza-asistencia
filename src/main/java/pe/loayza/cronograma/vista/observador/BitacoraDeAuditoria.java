package pe.loayza.cronograma.vista.observador;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import pe.loayza.cronograma.modelo.Horas;

/** Observador concreto: deja una línea de auditoría por cada marcación recibida. */
@Component
public class BitacoraDeAuditoria implements ObservadorDeMarcaciones {

    private static final Logger log = LoggerFactory.getLogger("AUDITORIA");

    @Override
    public void alRegistrarse(EventoMarcacion e) {
        log.info("Marcación #{} | {} | {} | {} | {} | {}", e.marcacion().id(), Horas.legible(e.marcacion().horaServidor()),
                e.trabajadora().nombreCompleto(), e.sede().nombre(), e.marcacion().tipo(), e.marcacion().estado().nombre());
    }
}
