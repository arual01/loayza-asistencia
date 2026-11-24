package pe.loayza.cronograma.control;

import java.io.IOException;
import java.time.Instant;
import java.util.List;
import java.util.Locale;
import java.util.Map;

import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import pe.loayza.cronograma.datos.SedeRepositorio;
import pe.loayza.cronograma.datos.TokenCapturaRepositorio;
import pe.loayza.cronograma.datos.TrabajadoraRepositorio;
import pe.loayza.cronograma.modelo.SolicitudMarcacion;
import pe.loayza.cronograma.modelo.TipoMarcacion;
import pe.loayza.cronograma.modelo.Trabajadora;

/**
 * API pública del enlace global (la app de las trabajadoras). No hay login: la identidad
 * se declara eligiendo el nombre de la lista, y todo lo demás se verifica en el servidor.
 * Esta API NUNCA devuelve fotos: sólo las recibe.
 */
@RestController
@RequestMapping("/api")
public class ApiController {

    private static final int MAX_FOTO = 6 * 1024 * 1024;

    private final ServicioDeMarcacion servicio;
    private final ServicioDeDispositivos dispositivos;
    private final SedeRepositorio sedes;
    private final TrabajadoraRepositorio trabajadoras;
    private final TokenCapturaRepositorio tokens;

    public ApiController(ServicioDeMarcacion servicio, ServicioDeDispositivos dispositivos, SedeRepositorio sedes,
                         TrabajadoraRepositorio trabajadoras, TokenCapturaRepositorio tokens) {
        this.servicio = servicio;
        this.dispositivos = dispositivos;
        this.sedes = sedes;
        this.trabajadoras = trabajadoras;
        this.tokens = tokens;
    }

    @GetMapping("/sedes")
    public List<Map<String, Object>> sedes() {
        return sedes.activas().stream()
                .map(s -> Map.<String, Object>of("id", s.id(), "nombre", s.nombre())).toList();
    }

    @GetMapping("/trabajadoras")
    public List<Map<String, Object>> trabajadoras() {
        return trabajadoras.paraMarcacion().stream().map(t -> Map.<String, Object>of(
                "id", t.id(),
                "nombre", t.nombreCompleto(),
                "sedeId", t.sedeId() == null ? 0 : t.sedeId(),
                "rol", t.rolLegible())).toList();
    }

    /** Botón «+»: una trabajadora nueva se registra sola y queda POR VALIDAR. */
    @PostMapping("/trabajadoras")
    public Map<String, Object> registrarse(@RequestBody Map<String, Object> cuerpo) {
        String nombres = limpiar((String) cuerpo.get("nombres"));
        String apellidos = limpiar((String) cuerpo.get("apellidos"));
        int sedeId = ((Number) cuerpo.getOrDefault("sedeId", 0)).intValue();
        if (nombres.isEmpty() || apellidos.isEmpty()) {
            throw new IllegalArgumentException("Escribe tu nombre y tu apellido");
        }
        sedes.buscar(sedeId).orElseThrow(() -> new IllegalArgumentException("Elige tu sede primero"));
        // Si ya existe con el mismo nombre completo, se reutiliza: evita duplicados por doble toque.
        for (Trabajadora t : trabajadoras.paraMarcacion()) {
            if (t.nombreCompleto().equalsIgnoreCase(nombres + " " + apellidos)) {
                return Map.of("id", t.id(), "nombre", t.nombreCompleto());
            }
        }
        int id = trabajadoras.insertar(nombres, apellidos, "PODOLOGA", sedeId, "POR_VALIDAR");
        return Map.of("id", id, "nombre", nombres + " " + apellidos);
    }

    /** Lo que dirá el botón: ENVIAR ENTRADA o ENVIAR SALIDA. */
    @GetMapping("/siguiente")
    public Map<String, String> siguiente(@RequestParam int trabajadora, @RequestParam int sede) {
        TipoMarcacion tipo = servicio.tipoSiguienteHoy(trabajadora, sede);
        return Map.of("tipo", tipo.name(), "legible", tipo.legible());
    }

    /** Token de frescura: se pide en el instante de tomar la foto. */
    @PostMapping("/captura/token")
    public Map<String, String> token() {
        return Map.of("token", tokens.emitir().toString());
    }

    @PostMapping(value = "/marcaciones", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public RespuestaMarcacion marcar(@RequestParam("foto") MultipartFile foto,
                                     @RequestParam int trabajadoraId,
                                     @RequestParam int sedeId,
                                     @RequestParam(required = false) String token,
                                     @RequestParam(required = false) Double latitud,
                                     @RequestParam(required = false) Double longitud,
                                     @RequestParam(required = false) Double precision,
                                     @RequestParam(required = false) Long horaDispositivo,
                                     @RequestParam(required = false) String nota,
                                     @RequestParam(required = false) Integer dispositivoId,
                                     @RequestParam(required = false) String firma,
                                     @RequestParam(required = false) String tipo) throws IOException {
        if (foto.isEmpty() || foto.getSize() > MAX_FOTO) {
            throw new IllegalArgumentException("La foto no llegó bien. Inténtalo otra vez.");
        }
        String mime = foto.getContentType() == null ? "image/jpeg" : foto.getContentType();
        if (!mime.startsWith("image/")) {
            throw new IllegalArgumentException("El archivo no es una foto");
        }
        SolicitudMarcacion s = new SolicitudMarcacion(trabajadoraId, sedeId, token, latitud, longitud, precision,
                horaDispositivo == null ? null : Instant.ofEpochMilli(horaDispositivo),
                nota == null ? "" : nota.trim(), dispositivoId, firma, foto.getBytes(), mime, tipoElegido(tipo));
        return servicio.marcar(s);
    }

    @PostMapping("/dispositivos/activar")
    public Map<String, Object> activar(@RequestBody Map<String, String> cuerpo) {
        int id = dispositivos.activar(cuerpo.get("codigo"), cuerpo.get("clavePublica"));
        return Map.of("dispositivoId", id);
    }

    // ---------------------------------------------------------------- errores

    @ExceptionHandler(MarcacionRechazadaException.class)
    public ResponseEntity<Map<String, String>> rechazada(MarcacionRechazadaException e) {
        return ResponseEntity.status(HttpStatus.CONFLICT).body(Map.of("mensaje", e.getMessage()));
    }

    @ExceptionHandler(IllegalArgumentException.class)
    public ResponseEntity<Map<String, String>> invalida(IllegalArgumentException e) {
        return ResponseEntity.badRequest().body(Map.of("mensaje", e.getMessage()));
    }

    private static TipoMarcacion tipoElegido(String tipo) {
        if (tipo == null || tipo.isBlank()) return null;
        try {
            return TipoMarcacion.valueOf(tipo.trim().toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException e) {
            throw new IllegalArgumentException("Elige entrada o salida");
        }
    }

    private static String limpiar(String texto) {
        if (texto == null) return "";
        String t = texto.trim().replaceAll("\\s+", " ");
        if (t.length() > 60) t = t.substring(0, 60);
        // «MARY p» → «Mary P»: vocabulario normalizado desde el origen
        StringBuilder sb = new StringBuilder();
        for (String p : t.split(" ")) {
            if (p.isEmpty()) continue;
            sb.append(p.substring(0, 1).toUpperCase(Locale.ROOT)).append(p.substring(1).toLowerCase(Locale.ROOT)).append(' ');
        }
        return sb.toString().trim();
    }
}
