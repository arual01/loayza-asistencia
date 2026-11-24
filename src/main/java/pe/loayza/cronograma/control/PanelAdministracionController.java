package pe.loayza.cronograma.control;

import java.security.Principal;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalTime;

import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import pe.loayza.cronograma.config.ReglasNegocio;
import pe.loayza.cronograma.datos.DispositivoRepositorio;
import pe.loayza.cronograma.datos.SedeRepositorio;
import pe.loayza.cronograma.datos.TrabajadoraRepositorio;
import pe.loayza.cronograma.modelo.Marcacion;
import pe.loayza.cronograma.modelo.TipoMarcacion;
import pe.loayza.cronograma.modelo.estado.EstadoAprobada;
import pe.loayza.cronograma.vista.comando.FabricaDeAcciones;
import pe.loayza.cronograma.vista.comando.GestorDeAcciones;

/** Padrón, sedes, celulares y registro manual. Sólo para administradoras. */
@Controller
@RequestMapping("/${loayza.admin.ruta}")
public class PanelAdministracionController {

    private final ReglasNegocio reglas;
    private final TrabajadoraRepositorio trabajadoras;
    private final SedeRepositorio sedes;
    private final DispositivoRepositorio dispositivos;
    private final ServicioDeDispositivos servicioDispositivos;
    private final GestorDeAcciones gestor;
    private final FabricaDeAcciones acciones;

    public PanelAdministracionController(ReglasNegocio reglas, TrabajadoraRepositorio trabajadoras, SedeRepositorio sedes,
                                         DispositivoRepositorio dispositivos, ServicioDeDispositivos servicioDispositivos,
                                         GestorDeAcciones gestor, FabricaDeAcciones acciones) {
        this.reglas = reglas;
        this.trabajadoras = trabajadoras;
        this.sedes = sedes;
        this.dispositivos = dispositivos;
        this.servicioDispositivos = servicioDispositivos;
        this.gestor = gestor;
        this.acciones = acciones;
    }

    // ------------------------------------------------------------ padrón

    @GetMapping("/padron")
    public String padron(Model model) {
        model.addAttribute("trabajadoras", trabajadoras.todas());
        model.addAttribute("sedes", sedes.todas());
        model.addAttribute("hoy", LocalDate.now(reglas.zona()));
        model.addAttribute("ahora", LocalTime.now(reglas.zona()).withSecond(0).withNano(0));
        model.addAttribute("seccion", "padron");
        return "panel/padron";
    }

    @PostMapping("/padron")
    public String agregar(@RequestParam String nombres, @RequestParam String apellidos, @RequestParam String rol,
                          @RequestParam Integer sedeId, RedirectAttributes ra) {
        return hacer(() -> {
            if (nombres.isBlank()) throw new IllegalArgumentException("Falta el nombre");
            trabajadoras.insertar(nombres.trim(), apellidos.trim(), rolValido(rol), sedeId, "ACTIVA");
        }, "Trabajadora agregada", "padron", ra);
    }

    @PostMapping("/padron/{id}")
    public String editar(@PathVariable int id, @RequestParam String nombres, @RequestParam String apellidos,
                         @RequestParam String rol, @RequestParam Integer sedeId, RedirectAttributes ra) {
        return hacer(() -> trabajadoras.actualizar(id, nombres.trim(), apellidos.trim(), rolValido(rol), sedeId),
                "Datos actualizados", "padron", ra);
    }

    @PostMapping("/padron/{id}/estado")
    public String estado(@PathVariable int id, @RequestParam String estado, RedirectAttributes ra) {
        return hacer(() -> {
            if (!estado.matches("ACTIVA|BAJA")) throw new IllegalArgumentException("Estado inválido");
            trabajadoras.cambiarEstado(id, estado);
        }, "ACTIVA".equals(estado) ? "Trabajadora validada / activa" : "Trabajadora dada de baja", "padron", ra);
    }

    /** Registro manual (Command): cuando la trabajadora no pudo marcar. */
    @PostMapping("/manual")
    public String manual(@RequestParam int trabajadoraId, @RequestParam int sedeId, @RequestParam String tipo,
                         @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fecha,
                         @RequestParam String hora, @RequestParam String motivo, Principal quien, RedirectAttributes ra) {
        return hacer(() -> {
            if (motivo.isBlank()) throw new IllegalArgumentException("Indica el motivo del registro manual");
            Instant instante = fecha.atTime(LocalTime.parse(hora)).atZone(reglas.zona()).toInstant();
            Marcacion m = Marcacion.builder()
                    .trabajadora(trabajadoraId).sede(sedeId)
                    .tipo(TipoMarcacion.valueOf(tipo))
                    .horaServidor(instante).fecha(fecha)
                    .nota("Registro manual: " + motivo.trim())
                    .origen("MANUAL")
                    .estado(EstadoAprobada.INSTANCIA)
                    .intervenida(true)
                    .build();
            gestor.ejecutar(acciones.registroManual(m, motivo.trim()), quien.getName());
        }, "Marcación manual registrada", "padron", ra);
    }

    // ------------------------------------------------------------ sedes

    @GetMapping("/sedes")
    public String sedes(Model model) {
        model.addAttribute("sedes", sedes.todas());
        model.addAttribute("seccion", "sedes");
        return "panel/sedes";
    }

    @PostMapping("/sedes")
    public String agregarSede(@RequestParam String nombre, @RequestParam(defaultValue = "") String direccion,
                              @RequestParam(required = false) Double latitud, @RequestParam(required = false) Double longitud,
                              @RequestParam(defaultValue = "200") int radio, RedirectAttributes ra) {
        return hacer(() -> {
            if (nombre.isBlank()) throw new IllegalArgumentException("Falta el nombre de la sede");
            sedes.insertar(nombre.trim(), direccion.trim(), latitud, longitud, radio);
        }, "Sede agregada", "sedes", ra);
    }

    @PostMapping("/sedes/{id}")
    public String editarSede(@PathVariable int id, @RequestParam String nombre, @RequestParam(defaultValue = "") String direccion,
                             @RequestParam(required = false) Double latitud, @RequestParam(required = false) Double longitud,
                             @RequestParam(defaultValue = "200") int radio,
                             @RequestParam(defaultValue = "false") boolean activa, RedirectAttributes ra) {
        return hacer(() -> sedes.actualizar(id, nombre.trim(), direccion.trim(), latitud, longitud, radio, activa),
                "Sede actualizada", "sedes", ra);
    }

    // ------------------------------------------------------------ celulares

    @GetMapping("/celulares")
    public String celulares(Model model) {
        model.addAttribute("dispositivos", dispositivos.listar());
        model.addAttribute("vidaMinutos", reglas.vidaActivacion().toMinutes());
        model.addAttribute("seccion", "celulares");
        return "panel/celulares";
    }

    @PostMapping("/celulares/codigo")
    public String codigo(@RequestParam(defaultValue = "") String etiqueta, RedirectAttributes ra) {
        String codigo = servicioDispositivos.generarCodigo(etiqueta);
        String enlace = ServletUriComponentsBuilder.fromCurrentContextPath()
                .path("/").queryParam("activar", codigo).build().toUriString();
        ra.addFlashAttribute("codigo", codigo);
        ra.addFlashAttribute("enlace", enlace);
        ra.addFlashAttribute("qr", servicioDispositivos.qrComoDataUri(enlace));
        ra.addFlashAttribute("etiqueta", etiqueta);
        return "redirect:" + reglas.baseAdmin() + "/celulares";
    }

    @PostMapping("/celulares/{id}/revocar")
    public String revocar(@PathVariable int id, RedirectAttributes ra) {
        return hacer(() -> dispositivos.revocar(id), "Celular dado de baja", "celulares", ra);
    }

    // ------------------------------------------------------------ util

    private static String rolValido(String rol) {
        return "CAJERA".equals(rol) ? "CAJERA" : "PODOLOGA";
    }

    private String hacer(Runnable accion, String exito, String volver, RedirectAttributes ra) {
        try {
            accion.run();
            ra.addFlashAttribute("ok", exito);
        } catch (RuntimeException e) {
            ra.addFlashAttribute("error", e.getMessage());
        }
        return "redirect:" + reglas.baseAdmin() + "/" + volver;
    }
}
