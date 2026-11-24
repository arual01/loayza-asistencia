package pe.loayza.cronograma.modelo.estado;

import pe.loayza.cronograma.modelo.verificacion.Veredicto;

/**
 * Producto del Abstract Factory {@code FabricaDeCanal}: decide el estado inicial (State)
 * de una marcación a partir del veredicto de sus verificaciones.
 */
public interface PoliticaDeEstado {

    EstadoMarcacion estadoInicial(Veredicto veredicto);
}
