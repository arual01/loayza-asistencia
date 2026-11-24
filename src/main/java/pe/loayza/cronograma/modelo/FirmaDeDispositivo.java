package pe.loayza.cronograma.modelo;

import java.nio.charset.StandardCharsets;
import java.security.KeyFactory;
import java.security.PublicKey;
import java.security.Signature;
import java.security.spec.X509EncodedKeySpec;
import java.util.Base64;

/**
 * Verifica que un texto (el token de captura) fue firmado por la llave privada del
 * celular. El celular la generó con WebCrypto como NO EXPORTABLE: no se puede leer ni
 * copiar a otro teléfono. El servidor sólo guarda la llave pública.
 *
 * Algoritmo: ECDSA P-256 con SHA-256, firma en formato IEEE P1363 (r‖s), que es el que
 * produce WebCrypto en el navegador.
 */
public final class FirmaDeDispositivo {

    private FirmaDeDispositivo() { }

    public static boolean verificar(String clavePublicaB64, String texto, String firmaB64) {
        if (clavePublicaB64 == null || texto == null || firmaB64 == null) return false;
        try {
            PublicKey clave = leerClave(clavePublicaB64);
            Signature s = Signature.getInstance("SHA256withECDSAinP1363Format");
            s.initVerify(clave);
            s.update(texto.getBytes(StandardCharsets.UTF_8));
            return s.verify(Base64.getDecoder().decode(firmaB64));
        } catch (Exception e) {
            return false;
        }
    }

    /** Valida que el texto sea una llave pública EC válida (al activar un celular). */
    public static boolean esClaveValida(String clavePublicaB64) {
        try {
            leerClave(clavePublicaB64);
            return true;
        } catch (Exception e) {
            return false;
        }
    }

    private static PublicKey leerClave(String b64) throws Exception {
        byte[] spki = Base64.getDecoder().decode(b64);
        return KeyFactory.getInstance("EC").generatePublic(new X509EncodedKeySpec(spki));
    }
}
