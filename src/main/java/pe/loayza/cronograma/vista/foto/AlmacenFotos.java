package pe.loayza.cronograma.vista.foto;

/**
 * Patrón PROXY — interfaz común del «Sujeto».
 *
 * Tanto el almacén real como su proxy de protección implementan esta interfaz, así que
 * quien pide una foto no sabe —ni necesita saber— que hay un control de acceso delante.
 *
 * ISP: guardar y obtener, nada más. Además evita el «Vendor Lock-In»: hoy las fotos viven
 * en PostgreSQL; mañana pueden ir a S3 cambiando sólo la implementación real.
 */
public interface AlmacenFotos {

    long guardar(byte[] contenido, String tipoMime);

    Foto obtener(long id);

    record Foto(long id, byte[] contenido, String tipoMime) { }
}
