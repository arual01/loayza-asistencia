package pe.loayza.cronograma.vista.observador;

/**
 * Patrón OBSERVER — interfaz del «Observador» — capa Vista.
 *
 * Cualquiera que quiera enterarse de que llegó una marcación implementa esta interfaz.
 * El servicio de marcación no conoce a ninguno: sólo avisa al publicador.
 */
public interface ObservadorDeMarcaciones {

    void alRegistrarse(EventoMarcacion evento);
}
