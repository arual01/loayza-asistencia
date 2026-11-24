package pe.loayza.cronograma.control;

import java.time.Instant;
import java.time.LocalDate;
import java.util.Optional;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import pe.loayza.cronograma.config.ReglasNegocio;
import pe.loayza.cronograma.datos.DispositivoRepositorio;
import pe.loayza.cronograma.datos.IntentoRepositorio;
import pe.loayza.cronograma.datos.MarcacionRepositorio;
import pe.loayza.cronograma.datos.SedeRepositorio;
import pe.loayza.cronograma.datos.TrabajadoraRepositorio;
import pe.loayza.cronograma.datos.VerificacionRepositorio;
import pe.loayza.cronograma.modelo.Horas;
import pe.loayza.cronograma.modelo.Marcacion;
import pe.loayza.cronograma.modelo.Sede;
import pe.loayza.cronograma.modelo.SolicitudMarcacion;
import pe.loayza.cronograma.modelo.TipoMarcacion;
import pe.loayza.cronograma.modelo.Trabajadora;
import pe.loayza.cronograma.modelo.estado.EstadoEnRevision;
import pe.loayza.cronograma.modelo.estado.EstadoRegistrada;
import pe.loayza.cronograma.modelo.verificacion.ContextoVerificacion;
import pe.loayza.cronograma.modelo.verificacion.ResultadoVerificacion;
import pe.loayza.cronograma.modelo.verificacion.Veredicto;
import pe.loayza.cronograma.vista.foto.AlmacenFotos;
import pe.loayza.cronograma.vista.observador.EventoMarcacion;
import pe.loayza.cronograma.vista.observador.PublicadorDeMarcaciones;

/**
 * Patrón FACADE — capa Control.
 *
 * El ÚNICO punto de entrada para marcar asistencia. El controlador REST hace una sola
 * llamada, {@link #marcar}, y no conoce ninguno de los pasos de la tubería:
 *
 *   1. Límite diario          (6 marcaciones por día)
 *   2. Entrada o salida       (la elige ella; el historial sugiere y se verifica)
 *   3. Verificación           (árbol Composite + Decorator, armado por la Factory)
 *   4. Construcción           (Builder, con la hora del SERVIDOR)
 *   5. Estado inicial         (State: REGISTRADA o EN_REVISION)
 *   6. Persistencia           (foto por el Proxy, marcación, evidencia)
 *   7. Notificación           (Observer: el panel en vivo se entera)
 *
 * Sin esta fachada, el controlador acumularía toda la lógica (antipatrón «Big Ball of Mud»).
 */
@Service
public class ServicioDeMarcacion {

    private final ReglasNegocio reglas;
    private final TrabajadoraRepositorio trabajadoras;
    private final SedeRepositorio sedes;
    private final MarcacionRepositorio marcaciones;
    private final VerificacionRepositorio verificaciones;
    private final DispositivoRepositorio dispositivos;
    private final IntentoRepositorio intentos;
    private final FabricaDeVerificaciones fabrica;
    private final AlmacenFotos fotos;
    private final PublicadorDeMarcaciones publicador;

    public ServicioDeMarcacion(ReglasNegocio reglas, TrabajadoraRepositorio trabajadoras, SedeRepositorio sedes,
                               MarcacionRepositorio marcaciones, VerificacionRepositorio verificaciones,
                               DispositivoRepositorio dispositivos, IntentoRepositorio intentos,
                               FabricaDeVerificaciones fabrica, AlmacenFotos fotos,
                               PublicadorDeMarcaciones publicador) {
        this.reglas = reglas;
        this.trabajadoras = trabajadoras;
        this.sedes = sedes;
        this.marcaciones = marcaciones;
        this.verificaciones = verificaciones;
        this.dispositivos = dispositivos;
        this.intentos = intentos;
        this.fabrica = fabrica;
        this.fotos = fotos;
        this.publicador = publicador;
    }

    // noRollbackFor: el intento rechazado debe quedar guardado aunque se lance la excepción.
    @Transactional(noRollbackFor = MarcacionRechazadaException.class)
    public RespuestaMarcacion marcar(SolicitudMarcacion s) {
        Instant ahora = Instant.now();                      // la ÚNICA hora con autoridad
        LocalDate hoy = LocalDate.ofInstant(ahora, reglas.zona());

        Trabajadora trabajadora = trabajadoras.buscar(s.trabajadoraId())
                .orElseThrow(() -> new IllegalArgumentException("Trabajadora no encontrada"));
        Sede sede = sedes.buscar(s.sedeId())
                .orElseThrow(() -> new IllegalArgumentException("Sede no encontrada"));

        // 1. Límite diario: el único rechazo de plano, y aun así queda registrado.
        if (marcaciones.contarDelDia(trabajadora.id(), hoy) >= reglas.limiteDiario()) {
            intentos.registrar(trabajadora.id(), sede.id(), "Superó el límite de " + reglas.limiteDiario() + " marcaciones");
            throw new MarcacionRechazadaException("Ya registraste " + reglas.limiteDiario()
                    + " marcaciones hoy. Si necesitas otra, avisa a la administradora.");
        }

        // 2. Entrada o salida: manda lo que ELLA eligió; el historial sólo sugiere y verifica.
        TipoMarcacion esperado = tipoSiguiente(trabajadora.id(), sede.id(), hoy);
        TipoMarcacion tipo = s.tipo() != null ? s.tipo() : esperado;

        // 3. Verificaciones antifraude
        ContextoVerificacion contexto = new ContextoVerificacion(s, trabajadora, sede, ahora, esperado);
        ResultadoVerificacion veredicto = fabrica.crearArbolAntifraude().verificar(contexto);

        // 6a. La foto pasa por el Proxy
        long fotoId = fotos.guardar(s.foto(), s.fotoMime() == null ? "image/jpeg" : s.fotoMime());

        // 4 y 5. Builder + estado inicial (State)
        Marcacion marcacion = Marcacion.builder()
                .trabajadora(trabajadora.id())
                .sede(sede.id())
                .tipo(tipo)
                .horaServidor(ahora)
                .fecha(hoy)
                .horaDispositivo(s.horaDispositivo())
                .ubicacion(s.latitud(), s.longitud(), s.precisionM())
                .dispositivo(contexto.dispositivoConfirmado())
                .foto(fotoId)
                .nota(s.nota())
                .estado(veredicto.veredicto() == Veredicto.OK ? EstadoRegistrada.INSTANCIA : EstadoEnRevision.INSTANCIA)
                .build();

        // 6b. Persistencia con toda su evidencia
        marcaciones.insertar(marcacion);
        verificaciones.guardar(marcacion.id(), contexto.evidencias());
        if (contexto.dispositivoConfirmado() != null) {
            dispositivos.marcarUso(contexto.dispositivoConfirmado());
        }

        // 7. Observer: se avisa cuando la transacción ya se confirmó
        EventoMarcacion evento = new EventoMarcacion(marcacion, trabajadora, sede, contexto.evidencias());
        alConfirmar(() -> publicador.notificar(evento));

        // La trabajadora NUNCA ve «no eres tú» ni «sospechosa»: sólo que quedó registrada.
        return new RespuestaMarcacion(tipo.name(), tipo.legible(), Horas.legible(ahora),
                trabajadora.nombres(), sede.nombre(), marcacion.id());
    }

    /**
     * Regla de jornadas múltiples: si tiene una entrada abierta EN ESTA SEDE, toca salida.
     * Si la entrada abierta es de otra sede (olvidó marcar salida y rotó), es una entrada
     * nueva aquí; la jornada anterior queda sin cerrar y se ve en el cronograma como «??».
     */
    public TipoMarcacion tipoSiguiente(int trabajadoraId, int sedeId, LocalDate fecha) {
        Optional<Marcacion> ultima = marcaciones.ultimaDelDia(trabajadoraId, fecha);
        if (ultima.isPresent() && ultima.get().tipo() == TipoMarcacion.ENTRADA && ultima.get().sedeId() == sedeId) {
            return TipoMarcacion.SALIDA;
        }
        return TipoMarcacion.ENTRADA;
    }

    public TipoMarcacion tipoSiguienteHoy(int trabajadoraId, int sedeId) {
        return tipoSiguiente(trabajadoraId, sedeId, LocalDate.now(reglas.zona()));
    }

    private static void alConfirmar(Runnable accion) {
        if (TransactionSynchronizationManager.isSynchronizationActive()) {
            TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
                @Override
                public void afterCommit() {
                    accion.run();
                }
            });
        } else {
            accion.run();
        }
    }
}
