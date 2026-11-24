package pe.loayza.cronograma.modelo.verificacion;

/**
 * Interfaz común del patrón COMPOSITE (y del DECORATOR que la envuelve) — capa Modelo.
 *
 * Una verificación antifraude simple (hoja) y un grupo de verificaciones (compuesto)
 * se usan EXACTAMENTE igual: quien llama a {@link #verificar} no sabe si habla con una
 * regla o con un árbol entero. Añadir una regla nueva es una clase nueva, sin tocar el
 * resto (evita el antipatrón «Shotgun Surgery»).
 *
 * ISP: una sola responsabilidad, un solo método. Ninguna verificación implementa nada
 * que no use.
 */
public interface Verificacion {

    String nombre();

    ResultadoVerificacion verificar(ContextoVerificacion contexto);
}
