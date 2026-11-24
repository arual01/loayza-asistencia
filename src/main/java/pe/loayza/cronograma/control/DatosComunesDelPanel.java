package pe.loayza.cronograma.control;

import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ModelAttribute;

import pe.loayza.cronograma.config.ReglasNegocio;

/** Pone la ruta base del panel a disposición de todas las plantillas. */
@ControllerAdvice(assignableTypes = {PanelController.class, PanelCronogramaController.class,
        PanelAdministracionController.class})
public class DatosComunesDelPanel {

    private final ReglasNegocio reglas;

    public DatosComunesDelPanel(ReglasNegocio reglas) {
        this.reglas = reglas;
    }

    @ModelAttribute("base")
    public String base() {
        return reglas.baseAdmin();
    }
}
