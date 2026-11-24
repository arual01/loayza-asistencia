package pe.loayza.cronograma.control;

/** Lo que ve la trabajadora en la pantalla «¡Listo!». */
public record RespuestaMarcacion(String tipo, String tipoLegible, String hora, String nombre, String sede, long id) {
}
