package pe.loayza.cronograma.vista.comando;

import pe.loayza.cronograma.modelo.memento.RecuerdoDeMarcacion;

/**
 * Patrón COMMAND — la interfaz «Comando» — capa Vista.
 *
 * Cada botón del panel (Aprobar, Rechazar, Corregir hora, Registro manual) se convierte
 * en un OBJETO que sabe ejecutarse y deshacerse. Por eso las intervenciones de la
 * administradora:
 *  - quedan registradas una por una (quién, qué, cuándo) → auditoría ante un reclamo;
 *  - se pueden DESHACER (con el Memento guardado antes de ejecutar).
 */
public interface AccionAdministrativa {

    String tipo();

    String descripcion();

    long marcacionId();

    void ejecutar();

    void deshacer();

    /** El Memento capturado al ejecutar: lo que {@link #deshacer()} restaurará. */
    RecuerdoDeMarcacion recuerdo();
}
