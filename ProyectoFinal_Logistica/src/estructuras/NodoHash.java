package estructuras;

/**
 * Nodo de la tabla hash: guarda un par clave-valor y el siguiente nodo de la
 * misma cubeta (encadenamiento para resolver colisiones).
 */
class NodoHash<K, V> {

    private final K clave;
    private V valor;
    private NodoHash<K, V> siguiente;

    NodoHash(K clave, V valor) {
        this.clave = clave;
        this.valor = valor;
        this.siguiente = null;
    }

    K getClave() {
        return clave;
    }

    V getValor() {
        return valor;
    }

    void setValor(V valor) {
        this.valor = valor;
    }

    NodoHash<K, V> getSiguiente() {
        return siguiente;
    }

    void setSiguiente(NodoHash<K, V> siguiente) {
        this.siguiente = siguiente;
    }
}
