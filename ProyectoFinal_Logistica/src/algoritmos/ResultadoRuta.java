package algoritmos;

import estructuras.ListaDoblementeEnlazada;
import modelo.CentroDistribucion;

/**
 * Resultado de calcular la ruta más corta entre dos centros.
 * - existeRuta: false si los centros no están conectados.
 * - ruta: centros en orden, desde el origen hasta el destino (vacía si no hay ruta).
 * - distanciaTotal: suma de distancias (infinito si no hay ruta).
 */
public final class ResultadoRuta {

    private final CentroDistribucion origen;
    private final CentroDistribucion destino;
    private final ListaDoblementeEnlazada<CentroDistribucion> ruta;
    private final double distanciaTotal;
    private final boolean existeRuta;

    private ResultadoRuta(CentroDistribucion origen, CentroDistribucion destino,
                          ListaDoblementeEnlazada<CentroDistribucion> ruta,
                          double distanciaTotal, boolean existeRuta) {
        this.origen = origen;
        this.destino = destino;
        this.ruta = ruta;
        this.distanciaTotal = distanciaTotal;
        this.existeRuta = existeRuta;
    }

    /** Crea un resultado con ruta encontrada. */
    static ResultadoRuta conRuta(CentroDistribucion origen, CentroDistribucion destino,
                                 ListaDoblementeEnlazada<CentroDistribucion> ruta, double distancia) {
        return new ResultadoRuta(origen, destino, ruta, distancia, true);
    }

    /** Crea un resultado para centros sin conexión posible. */
    static ResultadoRuta sinRuta(CentroDistribucion origen, CentroDistribucion destino) {
        return new ResultadoRuta(origen, destino, new ListaDoblementeEnlazada<>(),
                Double.POSITIVE_INFINITY, false);
    }

    public CentroDistribucion getOrigen() {
        return origen;
    }

    public CentroDistribucion getDestino() {
        return destino;
    }

    /** Devuelve una copia de la ruta (modificarla no altera el resultado). */
    public ListaDoblementeEnlazada<CentroDistribucion> getRuta() {
        ListaDoblementeEnlazada<CentroDistribucion> copia = new ListaDoblementeEnlazada<>();
        ruta.recorrer(copia::insertarFinal);
        return copia;
    }

    public double getDistanciaTotal() {
        return distanciaTotal;
    }

    public boolean isExisteRuta() {
        return existeRuta;
    }

    /** Número de tramos recorridos (centros en la ruta - 1). */
    public int getNumeroTramos() {
        return existeRuta ? ruta.size() - 1 : 0;
    }

    @Override
    public String toString() {
        if (!existeRuta) {
            return "No existe ruta de " + origen.getId() + " a " + destino.getId() + ".";
        }
        StringBuilder sb = new StringBuilder("Ruta: ");
        ruta.recorrer(c -> {
            if (sb.length() > "Ruta: ".length()) {
                sb.append(" -> ");
            }
            sb.append(c.getId());
        });
        sb.append(" | Distancia total: ").append(String.format("%.2f", distanciaTotal)).append(" km");
        sb.append(" | Tramos: ").append(getNumeroTramos());
        return sb.toString();
    }
}
