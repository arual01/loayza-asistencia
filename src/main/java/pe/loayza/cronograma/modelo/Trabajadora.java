package pe.loayza.cronograma.modelo;

public record Trabajadora(int id, String nombres, String apellidos, String rol, Integer sedeId,
                          String sedeNombre, String estado) {

    public String nombreCompleto() {
        return (nombres + " " + (apellidos == null ? "" : apellidos)).trim();
    }

    public String rolLegible() {
        return "CAJERA".equals(rol) ? "Cajera" : "Podóloga";
    }

    public boolean porValidar() { return "POR_VALIDAR".equals(estado); }
    public boolean deBaja() { return "BAJA".equals(estado); }
}
