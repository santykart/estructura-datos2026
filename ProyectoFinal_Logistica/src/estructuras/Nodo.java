package estructuras;

/**
 * Nodo simple: guarda un dato y la referencia al siguiente nodo.
 * Lo usan Pila, Cola y ColaPrioridad.
 */
class Nodo<T> {

    private T dato;
    private Nodo<T> siguiente;

    Nodo(T dato) {
        this.dato = dato;
        this.siguiente = null;
    }

    T getDato() {
        return dato;
    }

    void setDato(T dato) {
        this.dato = dato;
    }

    Nodo<T> getSiguiente() {
        return siguiente;
    }

    void setSiguiente(Nodo<T> siguiente) {
        this.siguiente = siguiente;
    }
}
