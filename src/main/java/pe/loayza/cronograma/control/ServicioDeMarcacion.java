package pe.loayza.cronograma.control;

import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.Optional;

import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import pe.loayza.cronograma.config.ReglasNegocio;
import pe.loayza.cronograma.control.canal.FabricaDeCanal;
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
import pe.loayza.cronograma.modelo.verificacion.ContextoVerificacion;
import pe.loayza.cronograma.modelo.verificacion.ResultadoVerificacion;
import pe.loayza.cronograma.vista.comando.FabricaDeAcciones;
import pe.loayza.cronograma.vista.comando.GestorDeAcciones;
import pe.loayza.cronograma.vista.foto.AlmacenFotos;
import pe.loayza.cronograma.vista.observador.EventoMarcacion;
import pe.loayza.cronograma.vista.observador.PublicadorDeMarcaciones;

/**
 * Patrón FACADE — capa Control.
 *
 * El ÚNICO punto de entrada para registrar asistencia. Los controladores hacen una sola
 * llamada ({@link #marcar} o {@link #registrarManual}) y no conocen ninguno de los pasos:
 *
 *   1. Límite diario          (6 marcaciones por día)
 *   2. Entrada o salida       (la elige ella; el historial sugiere y se verifica)
 *   3. Familia del canal      (Abstract Factory: CanalApp o CanalManual)
 *   4. Verificación           (árbol Composite + Decorator que entrega la familia)
 *   5. Construcción           (Builder, con la hora del SERVIDOR)
 *   6. Estado inicial         (State, según la política de la familia)
 *   7. Persistencia           (foto por el Proxy, marcación, evidencia)
 *   8. Notificación           (Observer: el panel en vivo se entera)
 *
 * Sin esta fachada, cada controlador acumularía la lógica (antipatrón «Big Ball of Mud»).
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
    private final FabricaDeCanal canalApp;
    private final FabricaDeCanal canalManual;
    private final AlmacenFotos fotos;
    private final PublicadorDeMarcaciones publicador;
    private final GestorDeAcciones gestor;
    private final FabricaDeAcciones acciones;

    public ServicioDeMarcacion(ReglasNegocio reglas, TrabajadoraRepositorio trabajadoras, SedeRepositorio sedes,
                               MarcacionRepositorio marcaciones, VerificacionRepositorio verificaciones,
                               DispositivoRepositorio dispositivos, IntentoRepositorio intentos,
                               @Qualifier("canalApp") FabricaDeCanal canalApp,
                               @Qualifier("canalManual") FabricaDeCanal canalManual,
                               AlmacenFotos fotos, PublicadorDeMarcaciones publicador,
                               GestorDeAcciones gestor, FabricaDeAcciones acciones) {
        this.reglas = reglas;
        this.trabajadoras = trabajadoras;
        this.sedes = sedes;
        this.marcaciones = marcaciones;
        this.verificaciones = verificaciones;
        this.dispositivos = dispositivos;
        this.intentos = intentos;
        this.canalApp = canalApp;
        this.canalManual = canalManual;
        this.fotos = fotos;
        this.publicador = publicador;
        this.gestor = gestor;
        this.acciones = acciones;
    }

    // ================================================================ canal APP

    // noRollbackFor: el intento rechazado debe quedar guardado aunque se lance la excepción.
    @Transactional(noRollbackFor = MarcacionRechazadaException.class)
    public RespuestaMarcacion marcar(SolicitudMarcacion s) {
        Instant ahora = Instant.now();                      // la ÚNICA hora con autoridad
        LocalDate hoy = LocalDate.ofInstant(ahora, reglas.zona());
        Trabajadora trabajadora = trabajadora(s.trabajadoraId());
        Sede sede = sede(s.sedeId());

        // 1. Límite diario: el único rechazo de plano, y aun así queda registrado.
        if (marcaciones.contarDelDia(trabajadora.id(), hoy) >= reglas.limiteDiario()) {
            intentos.registrar(trabajadora.id(), sede.id(), "Superó el límite de " + reglas.limiteDiario() + " marcaciones");
            throw new MarcacionRechazadaException("Ya registraste " + reglas.limiteDiario()
                    + " marcaciones hoy. Si necesitas otra, avisa a la administradora.");
        }

        // 2. Entrada o salida: manda lo que ELLA eligió; el historial sólo sugiere y verifica.
        TipoMarcacion esperado = tipoSiguiente(trabajadora.id(), sede.id(), hoy);
        TipoMarcacion tipo = s.tipo() != null ? s.tipo() : esperado;

        // 3 y 4. Familia del canal APP → sus verificaciones
        ContextoVerificacion contexto = new ContextoVerificacion(s, trabajadora, sede, ahora, esperado);
        ResultadoVerificacion veredicto = canalApp.crearVerificaciones().verificar(contexto);

        // 7a. La foto pasa por el Proxy
        long fotoId = fotos.guardar(s.foto(), s.fotoMime() == null ? "image/jpeg" : s.fotoMime());

        // 5 y 6. Builder + estado inicial según la política de la familia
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
                .origen(canalApp.origen())
                .estado(canalApp.crearPoliticaDeEstado().estadoInicial(veredicto.veredicto()))
                .build();

        // 7b. Persistencia con toda su evidencia
        marcaciones.insertar(marcacion);
        verificaciones.guardar(marcacion.id(), contexto.evidencias());
        if (contexto.dispositivoConfirmado() != null) {
            dispositivos.marcarUso(contexto.dispositivoConfirmado());
        }

        // 8. Observer
        notificar(new EventoMarcacion(marcacion, trabajadora, sede, contexto.evidencias()));

        // La trabajadora NUNCA ve «no eres tú» ni «sospechosa»: sólo que quedó registrada.
        return new RespuestaMarcacion(tipo.name(), tipo.legible(), Horas.legible(ahora),
                trabajadora.nombres(), sede.nombre(), marcacion.id());
    }

    // ================================================================ canal MANUAL

    /**
     * La trabajadora no pudo marcar (sin batería, sin señal) y la administradora la registra.
     * Misma tubería, otra FAMILIA (CanalManual), y la acción queda como Command deshacible.
     */
    @Transactional
    public long registrarManual(int trabajadoraId, int sedeId, TipoMarcacion tipo, LocalDate fecha, LocalTime hora,
                                String motivo, String administradora) {
        if (motivo == null || motivo.isBlank()) throw new IllegalArgumentException("Indica el motivo del registro manual");
        Trabajadora trabajadora = trabajadora(trabajadoraId);
        Sede sede = sede(sedeId);
        Instant instante = fecha.atTime(hora).atZone(reglas.zona()).toInstant();
        String nota = "Registro manual: " + motivo.trim();

        SolicitudMarcacion s = new SolicitudMarcacion(trabajadoraId, sedeId, null, null, null, null, null,
                nota, null, null, null, null, tipo);
        ContextoVerificacion contexto = new ContextoVerificacion(s, trabajadora, sede, Instant.now(),
                tipoSiguiente(trabajadoraId, sedeId, fecha));
        ResultadoVerificacion veredicto = canalManual.crearVerificaciones().verificar(contexto);

        Marcacion marcacion = Marcacion.builder()
                .trabajadora(trabajadoraId).sede(sedeId).tipo(tipo)
                .horaServidor(instante).fecha(fecha)
                .nota(nota)
                .origen(canalManual.origen())
                .estado(canalManual.crearPoliticaDeEstado().estadoInicial(veredicto.veredicto()))
                .intervenida(true)
                .build();

        long accionId = gestor.ejecutar(acciones.registroManual(marcacion, motivo.trim()), administradora);
        verificaciones.guardar(marcacion.id(), contexto.evidencias());
        notificar(new EventoMarcacion(marcacion, trabajadora, sede, contexto.evidencias()));
        return accionId;
    }

    // ================================================================ apoyo

    /**
     * Regla de jornadas múltiples: si tiene una entrada abierta EN ESTA SEDE, lo esperado es
     * salida. Si la entrada abierta es de otra sede (olvidó marcar salida y rotó), lo esperado
     * es una entrada nueva aquí; la jornada anterior queda sin cerrar («??» en el cronograma).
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

    private Trabajadora trabajadora(int id) {
        return trabajadoras.buscar(id).orElseThrow(() -> new IllegalArgumentException("Trabajadora no encontrada"));
    }

    private Sede sede(int id) {
        return sedes.buscar(id).orElseThrow(() -> new IllegalArgumentException("Sede no encontrada"));
    }

    /** Observer: se avisa cuando la transacción ya se confirmó, nunca antes. */
    private void notificar(EventoMarcacion evento) {
        if (TransactionSynchronizationManager.isSynchronizationActive()) {
            TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
                @Override
                public void afterCommit() {
                    publicador.notificar(evento);
                }
            });
        } else {
            publicador.notificar(evento);
        }
    }
}
