package pe.loayza.cronograma.modelo;

public record Sede(int id, String nombre, String direccion, Double latitud, Double longitud,
                   int radioM, boolean activa) {

    public boolean tieneCoordenadas() {
        return latitud != null && longitud != null;
    }

    /** Distancia en metros desde un punto hasta la sede (fórmula de Haversine). */
    public double distanciaA(double lat, double lon) {
        final double r = 6_371_000;
        double dLat = Math.toRadians(lat - latitud);
        double dLon = Math.toRadians(lon - longitud);
        double a = Math.sin(dLat / 2) * Math.sin(dLat / 2)
                + Math.cos(Math.toRadians(latitud)) * Math.cos(Math.toRadians(lat))
                * Math.sin(dLon / 2) * Math.sin(dLon / 2);
        return 2 * r * Math.asin(Math.sqrt(a));
    }
}
