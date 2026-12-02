package pe.loayza.cronograma.control;

import java.security.Principal;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import java.util.Map;

import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.CacheControl;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseBody;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import pe.loayza.cronograma.config.ReglasNegocio;
import pe.loayza.cronograma.datos.IntentoRepositorio;
import pe.loayza.cronograma.datos.MarcacionRepositorio;
import pe.loayza.cronograma.datos.MarcacionRepositorio.VistaMarcacion;
import pe.loayza.cronograma.datos.ProcedimientosAlmacenados;
import pe.loayza.cronograma.datos.VerificacionRepositorio;
import pe.loayza.cronograma.modelo.verificacion.ResultadoVerificacion;
import pe.loayza.cronograma.vista.comando.FabricaDeAcciones;
import pe.loayza.cronograma.vista.comando.GestorDeAcciones;
import pe.loayza.cronograma.vista.foto.AlmacenFotos;
import pe.loayza.cronograma.vista.observador.PanelEnVivo;
import pe.loayza.cronograma.vista.reporte.Reporte;

/** Panel de la administradora: en vivo, revisión y acciones (Command). */
@Controller
@RequestMapping("/${loayza.admin.ruta}")
public class PanelController {

    private final ReglasNegocio reglas;
    private final MarcacionRepositorio marcaciones;
    private final VerificacionRepositorio verificaciones;
    private final ProcedimientosAlmacenados procedimientos;
    private final IntentoRepositorio intentos;
    private final PanelEnVivo panelEnVivo;
    private final AlmacenFotos fotos;
    private final GestorDeAcciones gestor;
    private final FabricaDeAcciones acciones;
    private final FabricaDeFormatos formatos;

    public PanelController(ReglasNegocio reglas, MarcacionRepositorio marcaciones, VerificacionRepositorio verificaciones,
                           ProcedimientosAlmacenados procedimientos, IntentoRepositorio intentos, PanelEnVivo panelEnVivo,
                           AlmacenFotos fotos, GestorDeAcciones gestor, FabricaDeAcciones acciones,
                           FabricaDeFormatos formatos) {
        this.reglas = reglas;
        this.marcaciones = marcaciones;
        this.verificaciones = verificaciones;
        this.procedimientos = procedimientos;
        this.intentos = intentos;
        this.panelEnVivo = panelEnVivo;
        this.fotos = fotos;
        this.gestor = gestor;
        this.acciones = acciones;
        this.formatos = formatos;
    }

    /** Si ya hay sesión (p. ej. volvió atrás tras ingresar), no muestra el login otra vez. */
    @GetMapping("/login")
    public String login(Principal quien) {
        return quien != null ? "redirect:" + reglas.baseAdmin() : "panel/login";
    }

    @GetMapping({"", "/"})
    public String inicio(@RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fecha,
                         Model model) {
        LocalDate hoy = LocalDate.now(reglas.zona());
        LocalDate dia = fecha == null ? hoy : fecha;
        List<VistaMarcacion> lista = marcaciones.delDia(dia, null);
        model.addAttribute("fecha", dia);
        model.addAttribute("esHoy", dia.equals(hoy));
        model.addAttribute("resumen", procedimientos.resumenDelDia(dia));
        model.addAttribute("marcaciones", lista);
        model.addAttribute("evidencias", evidenciasDe(lista));
        model.addAttribute("rechazos", intentos.delDia(dia));
        model.addAttribute("pendientes", marcaciones.enRevision().size());
        model.addAttribute("seccion", "inicio");
        return "panel/inicio";
    }

    /** Observer: la página se suscribe aquí y recibe cada marcación nueva al instante. */
    @GetMapping(value = "/en-vivo", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    public SseEmitter enVivo() {
        return panelEnVivo.conectar();
    }

    /** Las fotos SIEMPRE pasan por el Proxy de protección. */
    @GetMapping("/fotos/{id}")
    public ResponseEntity<byte[]> foto(@PathVariable long id) {
        AlmacenFotos.Foto foto = fotos.obtener(id);
        if (foto == null) return ResponseEntity.notFound().build();
        return ResponseEntity.ok()
                .contentType(MediaType.parseMediaType(foto.tipoMime()))
                .cacheControl(CacheControl.noStore())
                .body(foto.contenido());
    }

    @GetMapping("/revision")
    public String revision(Model model) {
        List<VistaMarcacion> lista = marcaciones.enRevision();
        model.addAttribute("marcaciones", lista);
        model.addAttribute("evidencias", evidenciasDe(lista));
        model.addAttribute("acciones", gestor.recientes(15));
        model.addAttribute("pendientes", lista.size());
        model.addAttribute("seccion", "revision");
        return "panel/revision";
    }

    // ------------------------------------------------------------ COMMAND

    @PostMapping("/marcaciones/{id}/aprobar")
    public String aprobar(@PathVariable long id, @RequestParam(defaultValue = "revision") String volver,
                          Principal quien, RedirectAttributes ra) {
        return ejecutar(() -> gestor.ejecutar(acciones.aprobar(id), quien.getName()), "Marcación aprobada", volver, ra);
    }

    @PostMapping("/marcaciones/{id}/rechazar")
    public String rechazar(@PathVariable long id, @RequestParam(defaultValue = "revision") String volver,
                           Principal quien, RedirectAttributes ra) {
        return ejecutar(() -> gestor.ejecutar(acciones.rechazar(id), quien.getName()), "Marcación rechazada", volver, ra);
    }

    @PostMapping("/marcaciones/{id}/corregir")
    public String corregir(@PathVariable long id, @RequestParam String hora,
                           @RequestParam(defaultValue = "revision") String volver, Principal quien, RedirectAttributes ra) {
        return ejecutar(() -> {
            VistaMarcacion m = marcaciones.vistaPorId(id).orElseThrow(() -> new IllegalArgumentException("No existe"));
            var nueva = m.fecha().atTime(LocalTime.parse(hora)).atZone(reglas.zona()).toInstant();
            gestor.ejecutar(acciones.corregirHora(id, nueva), quien.getName());
        }, "Hora corregida", volver, ra);
    }

    @PostMapping("/acciones/{id}/deshacer")
    public String deshacer(@PathVariable long id, RedirectAttributes ra) {
        return ejecutar(() -> gestor.deshacer(id), "Acción deshecha", "revision", ra);
    }

    // ------------------------------------------------------------ COMMAND sin recargar la página
    // Mismas rutas, pero cuando el panel llama con fetch (cabecera X-Requested-With: fetch)
    // responde JSON: la administradora aprueba en serie sin perder su lugar en la lista.

    @PostMapping(value = "/marcaciones/{id}/aprobar", headers = "X-Requested-With=fetch")
    @ResponseBody
    public ResponseEntity<Map<String, Object>> aprobarJson(@PathVariable long id, Principal quien) {
        return json(() -> gestor.ejecutar(acciones.aprobar(id), quien.getName()), "Aprobada", null);
    }

    @PostMapping(value = "/marcaciones/{id}/rechazar", headers = "X-Requested-With=fetch")
    @ResponseBody
    public ResponseEntity<Map<String, Object>> rechazarJson(@PathVariable long id, Principal quien) {
        return json(() -> gestor.ejecutar(acciones.rechazar(id), quien.getName()), "Rechazada", null);
    }

    @PostMapping(value = "/marcaciones/{id}/corregir", headers = "X-Requested-With=fetch")
    @ResponseBody
    public ResponseEntity<Map<String, Object>> corregirJson(@PathVariable long id, @RequestParam String hora,
                                                            Principal quien) {
        return json(() -> {
            VistaMarcacion m = marcaciones.vistaPorId(id).orElseThrow(() -> new IllegalArgumentException("No existe"));
            var nueva = m.fecha().atTime(LocalTime.parse(hora)).atZone(reglas.zona()).toInstant();
            return gestor.ejecutar(acciones.corregirHora(id, nueva), quien.getName());
        }, "Hora corregida", id);
    }

    @PostMapping(value = "/acciones/{id}/deshacer", headers = "X-Requested-With=fetch")
    @ResponseBody
    public ResponseEntity<Map<String, Object>> deshacerJson(@PathVariable long id) {
        try {
            gestor.deshacer(id);
            return ResponseEntity.ok(Map.of("ok", true, "mensaje", "Acción deshecha"));
        } catch (RuntimeException e) {
            return ResponseEntity.badRequest().body(Map.of("ok", false, "mensaje", String.valueOf(e.getMessage())));
        }
    }

    private ResponseEntity<Map<String, Object>> json(java.util.function.Supplier<Long> accion, String mensaje,
                                                     Long marcacionParaHora) {
        try {
            long accionId = accion.get();
            Map<String, Object> r = new java.util.LinkedHashMap<>();
            r.put("ok", true);
            r.put("mensaje", mensaje);
            r.put("accionId", accionId);
            gestor.buscar(accionId).ifPresent(a -> {
                r.put("descripcion", a.descripcion());
                r.put("cuando", a.cuando());
                r.put("quien", a.administradora());
            });
            if (marcacionParaHora != null) {
                marcaciones.vistaPorId(marcacionParaHora).ifPresent(m -> r.put("hora", m.horaLegible()));
            }
            return ResponseEntity.ok(r);
        } catch (RuntimeException e) {
            return ResponseEntity.badRequest().body(Map.of("ok", false, "mensaje", String.valueOf(e.getMessage())));
        }
    }

    // ------------------------------------------------------------ BRIDGE

    @GetMapping("/exportar/dia")
    public ResponseEntity<byte[]> exportarDia(@RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fecha,
                                              @RequestParam(defaultValue = "xlsx") String formato) {
        List<VistaMarcacion> lista = marcaciones.delDia(fecha, null);
        // Factory Method: la exportación elegida crea su propio formato; Bridge: el reporte lo usa.
        return descarga(formatos.obtener(formato).marcacionesDelDia(fecha, lista, evidenciasDe(lista)));
    }

    static ResponseEntity<byte[]> descarga(Reporte reporte) {
        byte[] bytes = reporte.generar();
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"" + reporte.nombreArchivo() + "\"")
                .contentType(MediaType.parseMediaType(reporte.tipoContenido()))
                .body(bytes);
    }

    private Map<Long, List<ResultadoVerificacion>> evidenciasDe(List<VistaMarcacion> lista) {
        return verificaciones.porMarcaciones(lista.stream().map(VistaMarcacion::id).toList());
    }

    private String ejecutar(Runnable accion, String exito, String volver, RedirectAttributes ra) {
        try {
            accion.run();
            ra.addFlashAttribute("ok", exito);
        } catch (RuntimeException e) {
            ra.addFlashAttribute("error", e.getMessage());
        }
        String destino = "inicio".equals(volver) ? "" : "/" + volver.replaceAll("[^a-z]", "");
        return "redirect:" + reglas.baseAdmin() + destino;
    }
}
