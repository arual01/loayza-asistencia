package pe.loayza.cronograma.vista.qr;

/**
 * Patrón ADAPTER — la interfaz «Objetivo» — capa Vista.
 *
 * Lo que el panel necesita: convertir un texto (el enlace de activación) en una imagen QR
 * que se pueda poner en un {@code <img>}. Nada más. El panel depende de ESTA interfaz,
 * nunca de la librería de terceros que hace el trabajo.
 */
public interface GeneradorQR {

    /** Devuelve la imagen QR como {@code data:image/png;base64,...}. */
    String comoImagen(String texto);
}
