package estructuras;

import modelo.CentroDistribucion;

/**
 * Grafo ponderado que representa la red de centros de distribución.
 *
 * - Vértices: centros de distribución. Se guardan en una {@link TablaHash}
 *   (id -> vértice) para encontrarlos en O(1), y en una
 *   {@link ListaDoblementeEnlazada} para listarlos en el orden en que se
 *   registraron.
 * - Aristas: cada vértice tiene su propia lista de adyacencia con las rutas
 *   que salen de él y su distancia (siempre mayor a 0).
 * - Por defecto el grafo es NO dirigido: una ruta A-B se puede recorrer en
 *   ambos sentidos, así que se guarda la arista en A y en B.
 *
 * No se permiten centros ni rutas duplicados.
 */
public class GrafoPonderado {

    private final TablaHash<String, Vertice> vertices;
    private final ListaDoblementeEnlazada<Vertice> ordenRegistro;
    private final boolean dirigido;
    private int numeroRutas;

    /** Crea un grafo no dirigido (rutas de ida y vuelta). */
    public GrafoPonderado() {
        this(false);
    }

    /** @param dirigido true si las rutas son de un solo sentido. */
    public GrafoPonderado(boolean dirigido) {
        this.vertices = new TablaHash<>();
        this.ordenRegistro = new ListaDoblementeEnlazada<>();
        this.dirigido = dirigido;
        this.numeroRutas = 0;
    }

    // ---------------- Centros (vértices) ----------------

    /** Agrega un centro. Lanza excepción si ya existe uno con el mismo id. */
    public void agregarCentro(CentroDistribucion centro) {
        if (centro == null) {
            throw new IllegalArgumentException("El centro no puede ser nulo.");
        }
        if (existeCentro(centro.getId())) {
            throw new IllegalArgumentException("Ya existe un centro con id '" + centro.getId() + "'.");
        }
        Vertice vertice = new Vertice(centro);
        vertices.put(centro.getId(), vertice);
        ordenRegistro.insertarFinal(vertice);
    }

    public boolean existeCentro(String idCentro) {
        validarId(idCentro);
        return vertices.containsKey(idCentro);
    }

    /** @return el centro con ese id, o null si no existe. */
    public CentroDistribucion obtenerCentro(String idCentro) {
        validarId(idCentro);
        Vertice vertice = vertices.get(idCentro);
        return (vertice == null) ? null : vertice.getCentro();
    }

    /** Devuelve todos los centros en orden de registro (copia: modificarla no afecta al grafo). */
    public ListaDoblementeEnlazada<CentroDistribucion> obtenerCentros() {
        ListaDoblementeEnlazada<CentroDistribucion> centros = new ListaDoblementeEnlazada<>();
        ordenRegistro.recorrer(v -> centros.insertarFinal(v.getCentro()));
        return centros;
    }

    // ---------------- Rutas (aristas) ----------------

    /**
     * Agrega una ruta entre dos centros existentes.
     * En un grafo no dirigido también agrega la ruta de regreso.
     */
    public void agregarConexion(String idOrigen, String idDestino, double distancia) {
        Vertice origen = verticeExistente(idOrigen);
        Vertice destino = verticeExistente(idDestino);

        if (idOrigen.equals(idDestino)) {
            throw new IllegalArgumentException("Un centro no puede conectarse consigo mismo.");
        }
        if (existeConexion(idOrigen, idDestino)) {
            throw new IllegalArgumentException(
                    "Ya existe una ruta de '" + idOrigen + "' a '" + idDestino + "'.");
        }

        // El constructor de Arista valida que la distancia sea > 0
        origen.getAdyacentes().insertarFinal(new Arista(destino.getCentro(), distancia));
        if (!dirigido) {
            destino.getAdyacentes().insertarFinal(new Arista(origen.getCentro(), distancia));
        }
        numeroRutas++;
    }

    /** Indica si hay una ruta directa de origen a destino. */
    public boolean existeConexion(String idOrigen, String idDestino) {
        Vertice origen = verticeExistente(idOrigen);
        verticeExistente(idDestino);
        return origen.buscarArista(idDestino) != null;
    }

    /**
     * Distancia de la ruta directa entre dos centros.
     * Lanza excepción si no están conectados directamente.
     */
    public double obtenerDistancia(String idOrigen, String idDestino) {
        Vertice origen = verticeExistente(idOrigen);
        verticeExistente(idDestino);
        Arista arista = origen.buscarArista(idDestino);
        if (arista == null) {
            throw new IllegalArgumentException(
                    "No hay ruta directa de '" + idOrigen + "' a '" + idDestino + "'.");
        }
        return arista.getDistancia();
    }

    /** Devuelve las rutas que salen del centro (copia: modificarla no afecta al grafo). */
    public ListaDoblementeEnlazada<Arista> obtenerVecinos(String idCentro) {
        Vertice vertice = verticeExistente(idCentro);
        ListaDoblementeEnlazada<Arista> copia = new ListaDoblementeEnlazada<>();
        vertice.getAdyacentes().recorrer(copia::insertarFinal);
        return copia;
    }

    // ---------------- Información ----------------

    public int numeroCentros() {
        return vertices.size();
    }

    /** Número de rutas registradas (una ruta no dirigida A-B cuenta como 1). */
    public int numeroRutas() {
        return numeroRutas;
    }

    public boolean isEmpty() {
        return vertices.isEmpty();
    }

    public boolean isDirigido() {
        return dirigido;
    }

    /** Muestra cada centro con su lista de adyacencia. */
    @Override
    public String toString() {
        if (isEmpty()) {
            return "(red sin centros)";
        }
        StringBuilder sb = new StringBuilder();
        ordenRegistro.recorrer(v -> {
            sb.append(v.getCentro().getId()).append(" [").append(v.getCentro().getNombre()).append("]: ");
            if (v.getAdyacentes().isEmpty()) {
                sb.append("(sin rutas)");
            } else {
                v.getAdyacentes().recorrer(a -> sb.append(a).append("  "));
            }
            sb.append(System.lineSeparator());
        });
        return sb.toString();
    }

    // ---------------- Auxiliares ----------------

    private Vertice verticeExistente(String idCentro) {
        validarId(idCentro);
        Vertice vertice = vertices.get(idCentro);
        if (vertice == null) {
            throw new IllegalArgumentException("No existe el centro con id '" + idCentro + "'.");
        }
        return vertice;
    }

    private void validarId(String idCentro) {
        if (idCentro == null || idCentro.trim().isEmpty()) {
            throw new IllegalArgumentException("El id del centro no puede estar vacío.");
        }
    }
}
