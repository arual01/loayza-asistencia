package pe.loayza.cronograma.modelo.verificacion;

import pe.loayza.cronograma.modelo.TipoMarcacion;

/**
 * Hoja — ¿lo que eligió (entrada o salida) cuadra con su historial del día?
 *
 * La trabajadora DECIDE si marca entrada o salida; el sistema no se lo impone. Pero si
 * elige una salida sin haber marcado entrada en esa sede, o una segunda entrada sin
 * salida, se registra igual y va a revisión con la observación. Nunca se bloquea.
 *
 * Ejemplo de extensibilidad del Composite: esta regla se añadió escribiendo sólo esta
 * clase y una línea en {@code FabricaDeVerificaciones}.
 */
public class VerificacionSecuencia implements Verificacion {

    @Override public String nombre() { return "Entrada / salida"; }

    @Override
    public ResultadoVerificacion verificar(ContextoVerificacion c) {
        TipoMarcacion elegido = c.solicitud().tipo();
        TipoMarcacion esperado = c.tipoEsperado();
        if (elegido == null) {
            return ResultadoVerificacion.ok(nombre(), esperado.legible() + " (asignada por el sistema)");
        }
        if (elegido == esperado) {
            return ResultadoVerificacion.ok(nombre(), elegido.legible() + " elegida, coincide con su historial");
        }
        String detalle = elegido == TipoMarcacion.SALIDA
                ? "Marcó salida sin entrada previa en esta sede hoy"
                : "Marcó entrada teniendo una entrada sin salida en esta sede";
        return ResultadoVerificacion.duda(nombre(), detalle);
    }
}
