package estructuras;

import modelo.CentroDistribucion;

/**
 * Vértice del grafo: un centro de distribución y su lista de adyacencia
 * (las aristas que salen de él), implementada con la lista propia.
 */
class Vertice {

    private final CentroDistribucion centro;
    private final ListaDoblementeEnlazada<Arista> adyacentes;

    Vertice(CentroDistribucion centro) {
        this.centro = centro;
        this.adyacentes = new ListaDoblementeEnlazada<>();
    }

    CentroDistribucion getCentro() {
        return centro;
    }

    ListaDoblementeEnlazada<Arista> getAdyacentes() {
        return adyacentes;
    }

    /** Busca la arista hacia el centro indicado, o null si no hay conexión. */
    Arista buscarArista(String idDestino) {
        return adyacentes.buscar(a -> a.getDestino().getId().equals(idDestino));
    }
}
