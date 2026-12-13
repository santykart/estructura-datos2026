package estructuras;

/**
 * Nodo del árbol binario de búsqueda: un dato y sus hijos izquierdo y derecho.
 */
class NodoArbol<T> {

    private T dato;
    private NodoArbol<T> izquierdo;
    private NodoArbol<T> derecho;

    NodoArbol(T dato) {
        this.dato = dato;
        this.izquierdo = null;
        this.derecho = null;
    }

    T getDato() {
        return dato;
    }

    void setDato(T dato) {
        this.dato = dato;
    }

    NodoArbol<T> getIzquierdo() {
        return izquierdo;
    }

    void setIzquierdo(NodoArbol<T> izquierdo) {
        this.izquierdo = izquierdo;
    }

    NodoArbol<T> getDerecho() {
        return derecho;
    }

    void setDerecho(NodoArbol<T> derecho) {
        this.derecho = derecho;
    }

    boolean esHoja() {
        return izquierdo == null && derecho == null;
    }
}
