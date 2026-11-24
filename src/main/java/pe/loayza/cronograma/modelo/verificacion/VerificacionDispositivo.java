package pe.loayza.cronograma.modelo.verificacion;

import java.util.Optional;

import pe.loayza.cronograma.datos.DispositivoRepositorio;
import pe.loayza.cronograma.datos.DispositivoRepositorio.Dispositivo;
import pe.loayza.cronograma.modelo.FirmaDeDispositivo;
import pe.loayza.cronograma.modelo.SolicitudMarcacion;

/**
 * Hoja — ¿viene de un celular activado por la administradora?
 *
 * Modo SEÑAL: un celular no activado puede marcar, pero la marcación va a revisión.
 * La prueba no es un identificador que se pueda copiar (como un IMEI, que el navegador
 * ni siquiera expone), sino una FIRMA hecha con una llave privada no exportable que
 * vive sólo dentro de ese celular.
 */
public class VerificacionDispositivo implements Verificacion {

    private final DispositivoRepositorio dispositivos;

    public VerificacionDispositivo(DispositivoRepositorio dispositivos) {
        this.dispositivos = dispositivos;
    }

    @Override public String nombre() { return "Celular activado"; }

    @Override
    public ResultadoVerificacion verificar(ContextoVerificacion c) {
        SolicitudMarcacion s = c.solicitud();
        if (s.dispositivoId() == null || s.firma() == null || s.firma().isBlank()) {
            return ResultadoVerificacion.duda(nombre(), "Celular no activado");
        }
        Optional<Dispositivo> d = dispositivos.buscar(s.dispositivoId());
        if (d.isEmpty()) {
            return ResultadoVerificacion.falla(nombre(), "Celular desconocido");
        }
        if (d.get().revocado()) {
            return ResultadoVerificacion.falla(nombre(), "Celular dado de baja: " + d.get().etiqueta());
        }
        boolean firmaValida = FirmaDeDispositivo.verificar(d.get().clavePublica(), s.tokenCaptura(), s.firma());
        if (!firmaValida) {
            return ResultadoVerificacion.falla(nombre(), "La firma no corresponde a " + d.get().etiqueta());
        }
        c.confirmarDispositivo(d.get().id());
        return ResultadoVerificacion.ok(nombre(), d.get().etiqueta());
    }
}
