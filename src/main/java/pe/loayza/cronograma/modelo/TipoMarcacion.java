package pe.loayza.cronograma.modelo;

public enum TipoMarcacion {
    ENTRADA, SALIDA;

    public String legible() {
        return this == ENTRADA ? "Entrada" : "Salida";
    }
}
