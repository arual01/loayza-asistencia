package pe.loayza.cronograma.control;

import java.time.LocalDate;
import java.util.List;

import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;

import pe.loayza.cronograma.config.ReglasNegocio;
import pe.loayza.cronograma.datos.SedeRepositorio;
import pe.loayza.cronograma.modelo.Sede;
import pe.loayza.cronograma.modelo.cronograma.RejillaSemanal;
import pe.loayza.cronograma.vista.reporte.ReporteSemanalSede;

/** Cronograma semanal por sede y su exportación (Bridge + Factory). */
@Controller
@RequestMapping("/${loayza.admin.ruta}/cronograma")
public class PanelCronogramaController {

    private final ServicioDeCronograma cronograma;
    private final SedeRepositorio sedes;
    private final FabricaDeFormatos formatos;
    private final ReglasNegocio reglas;

    public PanelCronogramaController(ServicioDeCronograma cronograma, SedeRepositorio sedes,
                                     FabricaDeFormatos formatos, ReglasNegocio reglas) {
        this.cronograma = cronograma;
        this.sedes = sedes;
        this.formatos = formatos;
        this.reglas = reglas;
    }

    @GetMapping
    public String ver(@RequestParam(required = false) Integer sede,
                      @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate semana,
                      Model model) {
        List<Sede> activas = sedes.activas();
        model.addAttribute("sedes", activas);
        model.addAttribute("seccion", "cronograma");
        if (activas.isEmpty()) return "panel/cronograma";
        int sedeId = sede == null ? activas.get(0).id() : sede;
        LocalDate lunes = ServicioDeCronograma.lunesDe(semana == null ? LocalDate.now(reglas.zona()) : semana);
        RejillaSemanal rejilla = cronograma.construir(sedeId, lunes);
        model.addAttribute("sedeId", sedeId);
        model.addAttribute("lunes", lunes);
        model.addAttribute("anterior", lunes.minusWeeks(1));
        model.addAttribute("siguiente", lunes.plusWeeks(1));
        model.addAttribute("rejilla", rejilla);
        return "panel/cronograma";
    }

    @GetMapping("/exportar")
    public ResponseEntity<byte[]> exportar(@RequestParam int sede,
                                           @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate semana,
                                           @RequestParam(defaultValue = "xlsx") String formato) {
        RejillaSemanal rejilla = cronograma.construir(sede, semana);
        return PanelController.descarga(new ReporteSemanalSede(formatos.crear(formato), rejilla));
    }
}
