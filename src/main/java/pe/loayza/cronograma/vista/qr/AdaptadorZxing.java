package pe.loayza.cronograma.vista.qr;

import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.util.Base64;
import java.util.Map;

import javax.imageio.ImageIO;

import org.springframework.stereotype.Component;

import com.google.zxing.BarcodeFormat;
import com.google.zxing.EncodeHintType;
import com.google.zxing.WriterException;
import com.google.zxing.common.BitMatrix;
import com.google.zxing.qrcode.QRCodeWriter;

/**
 * Patrón ADAPTER — el «Adaptador» — capa Vista.
 *
 * Adapta la librería ZXing de Google (el «Adaptado»: habla de {@link BitMatrix},
 * {@link BarcodeFormat}, hints...) a la interfaz {@link GeneradorQR} que entiende nuestro
 * sistema. Si mañana se cambia de librería, sólo se reescribe esta clase.
 */
@Component
public class AdaptadorZxing implements GeneradorQR {

    private static final int TAMANO = 320;

    private final QRCodeWriter adaptado = new QRCodeWriter();

    @Override
    public String comoImagen(String texto) {
        try {
            BitMatrix matriz = adaptado.encode(texto, BarcodeFormat.QR_CODE, TAMANO, TAMANO,
                    Map.of(EncodeHintType.MARGIN, 1));
            BufferedImage img = new BufferedImage(matriz.getWidth(), matriz.getHeight(), BufferedImage.TYPE_INT_RGB);
            for (int x = 0; x < matriz.getWidth(); x++) {
                for (int y = 0; y < matriz.getHeight(); y++) {
                    img.setRGB(x, y, matriz.get(x, y) ? 0x000000 : 0xFFFFFF);
                }
            }
            ByteArrayOutputStream out = new ByteArrayOutputStream();
            ImageIO.write(img, "png", out);
            return "data:image/png;base64," + Base64.getEncoder().encodeToString(out.toByteArray());
        } catch (WriterException | IOException e) {
            throw new IllegalStateException("No se pudo generar el QR", e);
        }
    }
}
