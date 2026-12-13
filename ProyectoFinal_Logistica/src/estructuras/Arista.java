package estructuras;

import modelo.CentroDistribucion;

/**
 * Arista del grafo: conexión hacia un centro destino con su distancia (peso).
 * Es inmutable: para cambiar una ruta se reemplaza la arista.
 */
public final class Arista {

    private final CentroDistribucion destino;
    private final double distancia;

    public Arista(CentroDistribucion destino, double distancia) {
        if (destino == null) {
            throw new IllegalArgumentException("El destino de la arista no puede ser nulo.");
        }
        if (Double.isNaN(distancia) || Double.isInfinite(distancia) || distancia <= 0) {
            throw new IllegalArgumentException("La distancia debe ser un número mayor a 0.");
        }
        this.destino = destino;
        this.distancia = distancia;
    }

    public CentroDistribucion getDestino() {
        return destino;
    }

    public double getDistancia() {
        return distancia;
    }

    @Override
    public String toString() {
        return "-> " + destino.getId() + " (" + String.format("%.2f", distancia) + " km)";
    }
}
