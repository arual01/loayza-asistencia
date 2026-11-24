package pe.loayza.cronograma.control.canal;

import pe.loayza.cronograma.modelo.estado.PoliticaDeEstado;
import pe.loayza.cronograma.modelo.verificacion.Verificacion;

/**
 * Patrón ABSTRACT FACTORY — la «Fábrica abstracta» — capa Control.
 *
 * Una marcación entra por uno de dos CANALES, y cada canal necesita una FAMILIA de objetos
 * que deben ser coherentes entre sí:
 *
 *                       Verificaciones              Política de estado          Origen
 *   CanalApp     →  árbol antifraude completo   OK → REGISTRADA, si no → REVISIÓN    APP
 *   CanalManual  →  sólo identidad y secuencia  salvo falla grave → APROBADA          MANUAL
 *
 * Mezclar familias sería un error real: si a un registro manual (sin foto ni celular) se le
 * aplicara el árbol de la app, fallaría «foto reciente» y «celular activado» y TODO registro
 * manual acabaría en revisión. La fábrica garantiza que siempre se use el juego completo y
 * correcto de un mismo canal.
 */
public interface FabricaDeCanal {

    String origen();

    Verificacion crearVerificaciones();

    PoliticaDeEstado crearPoliticaDeEstado();
}
