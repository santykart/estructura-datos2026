package algoritmos;

import estructuras.Arista;
import estructuras.ColaPrioridad;
import estructuras.GrafoPonderado;
import estructuras.ListaDoblementeEnlazada;
import estructuras.TablaHash;
import modelo.CentroDistribucion;

/**
 * Algoritmo de Dijkstra: ruta más corta entre dos centros de un
 * {@link GrafoPonderado} con distancias positivas.
 *
 * Idea:
 *  1. La distancia al origen es 0 y a todos los demás es "infinito".
 *  2. Se saca de la cola de prioridad el centro NO visitado con menor
 *     distancia acumulada; su distancia ya es definitiva (se marca visitado).
 *  3. Para cada vecino se prueba si llegar "a través de" ese centro es más
 *     corto que lo conocido (relajación). Si sí, se actualiza su distancia,
 *     se guarda de dónde se llegó (predecesor) y se mete a la cola.
 *  4. Se repite hasta sacar el destino o vaciar la cola.
 *  5. La ruta se reconstruye siguiendo los predecesores desde el destino.
 *
 * Estructuras propias usadas:
 *  - TablaHash id -> distancia, id -> predecesor, id -> visitado.
 *  - ColaPrioridad ordenada por menor distancia acumulada.
 *
 * Nota: un centro puede quedar varias veces en la cola con distancias
 * distintas; las entradas viejas se ignoran porque el centro ya fue visitado.
 */
public final class Dijkstra {

    private Dijkstra() {
        // Clase utilitaria: no se instancia
    }

    /** Entrada de la cola de prioridad: un centro y la distancia con la que se llegó. */
    private static final class Entrada {
        private final String idCentro;
        private final double distancia;

        Entrada(String idCentro, double distancia) {
            this.idCentro = idCentro;
            this.distancia = distancia;
        }
    }

    /**
     * Calcula la ruta más corta de origen a destino.
     * @throws IllegalArgumentException si el grafo es nulo o algún centro no existe.
     */
    public static ResultadoRuta calcularRuta(GrafoPonderado grafo, String idOrigen, String idDestino) {
        if (grafo == null) {
            throw new IllegalArgumentException("El grafo no puede ser nulo.");
        }
        // existeCentro también valida que el id no sea nulo ni vacío
        if (!grafo.existeCentro(idOrigen)) {
            throw new IllegalArgumentException("No existe el centro de origen '" + idOrigen + "'.");
        }
        if (!grafo.existeCentro(idDestino)) {
            throw new IllegalArgumentException("No existe el centro de destino '" + idDestino + "'.");
        }

        CentroDistribucion origen = grafo.obtenerCentro(idOrigen);
        CentroDistribucion destino = grafo.obtenerCentro(idDestino);

        // Caso especial: origen igual a destino
        if (idOrigen.equals(idDestino)) {
            ListaDoblementeEnlazada<CentroDistribucion> ruta = new ListaDoblementeEnlazada<>();
            ruta.insertarFinal(origen);
            return ResultadoRuta.conRuta(origen, destino, ruta, 0.0);
        }

        TablaHash<String, Double> distancias = new TablaHash<>();
        TablaHash<String, String> predecesores = new TablaHash<>();
        TablaHash<String, Boolean> visitados = new TablaHash<>();
        ColaPrioridad<Entrada> cola = new ColaPrioridad<>(
                (a, b) -> Double.compare(a.distancia, b.distancia));

        distancias.put(idOrigen, 0.0);
        cola.enqueue(new Entrada(idOrigen, 0.0));

        while (!cola.isEmpty()) {
            Entrada actual = cola.dequeue();

            if (visitados.containsKey(actual.idCentro)) {
                continue;                          // entrada vieja: ya se procesó
            }
            visitados.put(actual.idCentro, true);

            if (actual.idCentro.equals(idDestino)) {
                break;                             // distancia al destino ya es definitiva
            }

            ListaDoblementeEnlazada<Arista> vecinos = grafo.obtenerVecinos(actual.idCentro);
            Arista[] aristas = vecinos.aArreglo(Arista[]::new);
            for (Arista arista : aristas) {
                String idVecino = arista.getDestino().getId();
                if (visitados.containsKey(idVecino)) {
                    continue;
                }
                double nuevaDistancia = actual.distancia + arista.getDistancia();
                Double distanciaConocida = distancias.get(idVecino);   // null = infinito

                if (distanciaConocida == null || nuevaDistancia < distanciaConocida) {
                    distancias.put(idVecino, nuevaDistancia);
                    predecesores.put(idVecino, actual.idCentro);
                    cola.enqueue(new Entrada(idVecino, nuevaDistancia));
                }
            }
        }

        // Si el destino nunca se visitó, está en otra parte del grafo (desconectado)
        if (!visitados.containsKey(idDestino)) {
            return ResultadoRuta.sinRuta(origen, destino);
        }

        // Reconstruir la ruta desde el destino hacia el origen, insertando al inicio
        ListaDoblementeEnlazada<CentroDistribucion> ruta = new ListaDoblementeEnlazada<>();
        String idPaso = idDestino;
        while (idPaso != null) {
            ruta.insertarInicio(grafo.obtenerCentro(idPaso));
            idPaso = predecesores.get(idPaso);     // el origen no tiene predecesor: termina
        }
        return ResultadoRuta.conRuta(origen, destino, ruta, distancias.get(idDestino));
    }
}
