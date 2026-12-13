package servicios;

/**
 * Ruta registrada en la red: dos centros y la distancia entre ellos.
 * Como la red es de ida y vuelta, la ruta A-B se representa una sola vez.
 */
public final class Ruta {

    private final String idOrigen;
    private final String idDestino;
    private final double distancia;

    Ruta(String idOrigen, String idDestino, double distancia) {
        this.idOrigen = idOrigen;
        this.idDestino = idDestino;
        this.distancia = distancia;
    }

    public String getIdOrigen() {
        return idOrigen;
    }

    public String getIdDestino() {
        return idDestino;
    }

    public double getDistancia() {
        return distancia;
    }

    @Override
    public String toString() {
        return idOrigen + " <-> " + idDestino + " (" + String.format("%.2f", distancia) + " km)";
    }
}
