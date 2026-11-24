package pe.loayza.cronograma.modelo;

import java.time.Instant;

/**
 * Lo que envía el celular. Todo lo que viene aquí es una AFIRMACIÓN del cliente:
 * nada se cree sin verificar en el servidor (principio antifraude 2).
 */
public record SolicitudMarcacion(
        int trabajadoraId,
        int sedeId,
        String tokenCaptura,
        Double latitud,
        Double longitud,
        Double precisionM,
        Instant horaDispositivo,
        String nota,
        Integer dispositivoId,
        String firma,
        byte[] foto,
        String fotoMime,
        TipoMarcacion tipo) {          // lo que ELLA eligió: entrada o salida (puede ser null)
}
