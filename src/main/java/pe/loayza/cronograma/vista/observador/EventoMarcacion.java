package pe.loayza.cronograma.vista.observador;

import java.util.List;

import pe.loayza.cronograma.modelo.Marcacion;
import pe.loayza.cronograma.modelo.Sede;
import pe.loayza.cronograma.modelo.Trabajadora;
import pe.loayza.cronograma.modelo.verificacion.ResultadoVerificacion;

/** Lo que se notifica a los observadores cuando una marcación queda registrada. */
public record EventoMarcacion(Marcacion marcacion, Trabajadora trabajadora, Sede sede,
                              List<ResultadoVerificacion> evidencias) {
}
