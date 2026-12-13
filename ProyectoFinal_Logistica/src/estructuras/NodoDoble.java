package estructuras;

/**
 * Nodo doble: guarda un dato y las referencias al nodo anterior y al siguiente.
 * Lo usa ListaDoblementeEnlazada.
 */
class NodoDoble<T> {

    private T dato;
    private NodoDoble<T> anterior;
    private NodoDoble<T> siguiente;

    NodoDoble(T dato) {
        this.dato = dato;
        this.anterior = null;
        this.siguiente = null;
    }

    T getDato() {
        return dato;
    }

    void setDato(T dato) {
        this.dato = dato;
    }

    NodoDoble<T> getAnterior() {
        return anterior;
    }

    void setAnterior(NodoDoble<T> anterior) {
        this.anterior = anterior;
    }

    NodoDoble<T> getSiguiente() {
        return siguiente;
    }

    void setSiguiente(NodoDoble<T> siguiente) {
        this.siguiente = siguiente;
    }
}
