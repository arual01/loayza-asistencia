package pe.loayza.cronograma.modelo.verificacion;

import pe.loayza.cronograma.modelo.Trabajadora;

/**
 * Hoja — ¿la persona está confirmada en el padrón?
 * Quien se registró con el botón «+» marca igual (nadie se queda sin asistencia el primer
 * día), pero su marcación espera a que la administradora confirme que es real.
 */
public class VerificacionTrabajadoraValidada implements Verificacion {

    @Override public String nombre() { return "Trabajadora validada"; }

    @Override
    public ResultadoVerificacion verificar(ContextoVerificacion c) {
        Trabajadora t = c.trabajadora();
        if (t.deBaja()) {
            return ResultadoVerificacion.falla(nombre(), "Figura como dada de baja");
        }
        if (t.porValidar()) {
            return ResultadoVerificacion.duda(nombre(), "Se registró sola; falta validarla en el padrón");
        }
        return ResultadoVerificacion.ok(nombre(), t.rolLegible() + " del padrón");
    }
}
