package pe.loayza.cronograma.modelo.verificacion;

/**
 * Patrón DECORATOR — capa Modelo.
 *
 * Envuelve CUALQUIER verificación y le añade una responsabilidad sin modificarla:
 * guardar su resultado como evidencia de la marcación (principio antifraude 4: «toda
 * marcación conserva el resultado de cada verificación»).
 *
 * La geocerca no sabe que su resultado se archiva; la frescura tampoco. Si mañana se
 * quiere medir cuánto tarda cada regla, se escribe otro decorador y se apila encima.
 */
public class VerificacionConEvidencia implements Verificacion {

    private final Verificacion envuelta;

    public VerificacionConEvidencia(Verificacion envuelta) {
        this.envuelta = envuelta;
    }

    @Override
    public String nombre() {
        return envuelta.nombre();
    }

    @Override
    public ResultadoVerificacion verificar(ContextoVerificacion contexto) {
        ResultadoVerificacion resultado;
        try {
            resultado = envuelta.verificar(contexto);
        } catch (RuntimeException e) {
            // Una regla que falla por un error técnico nunca aprueba en silencio: duda.
            resultado = ResultadoVerificacion.duda(envuelta.nombre(), "No se pudo verificar: " + e.getMessage());
        }
        contexto.registrarEvidencia(resultado);
        return resultado;
    }
}
