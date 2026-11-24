package pe.loayza.cronograma.modelo.verificacion;

public record ResultadoVerificacion(String nombre, Veredicto veredicto, String detalle) {

    public static ResultadoVerificacion ok(String nombre, String detalle) {
        return new ResultadoVerificacion(nombre, Veredicto.OK, detalle);
    }

    public static ResultadoVerificacion duda(String nombre, String detalle) {
        return new ResultadoVerificacion(nombre, Veredicto.DUDA, detalle);
    }

    public static ResultadoVerificacion falla(String nombre, String detalle) {
        return new ResultadoVerificacion(nombre, Veredicto.FALLA, detalle);
    }

    public boolean esOk() { return veredicto == Veredicto.OK; }
}
