package estructuras;

import java.util.function.Consumer;

/**
 * Pila genérica (LIFO: el último en entrar es el primero en salir),
 * implementada con nodos enlazados. Todas las operaciones básicas son O(1).
 * Se usa para el historial de operaciones y deshacer la última modificación.
 */
public class Pila<T> {

    private Nodo<T> tope;
    private int tamanio;

    public Pila() {
        tope = null;
        tamanio = 0;
    }

    /** Apila un elemento en el tope. */
    public void push(T dato) {
        if (dato == null) {
            throw new IllegalArgumentException("No se permiten elementos nulos en la pila.");
        }
        Nodo<T> nuevo = new Nodo<>(dato);
        nuevo.setSiguiente(tope);
        tope = nuevo;
        tamanio++;
    }

    /** Saca y devuelve el elemento del tope. */
    public T pop() {
        if (isEmpty()) {
            throw new EstructuraVaciaException("La pila está vacía: no hay nada que sacar.");
        }
        T dato = tope.getDato();
        tope = tope.getSiguiente();
        tamanio--;
        return dato;
    }

    /** Devuelve el elemento del tope sin sacarlo. */
    public T peek() {
        if (isEmpty()) {
            throw new EstructuraVaciaException("La pila está vacía: no hay tope.");
        }
        return tope.getDato();
    }

    public boolean isEmpty() {
        return tamanio == 0;
    }

    public int size() {
        return tamanio;
    }

    /** Vacía la pila. */
    public void limpiar() {
        tope = null;
        tamanio = 0;
    }

    // ------- Consulta del historial SIN destruir la pila -------

    /** Aplica la acción a cada elemento, del tope (más reciente) al fondo. */
    public void recorrer(Consumer<T> accion) {
        if (accion == null) {
            throw new IllegalArgumentException("La acción no puede ser nula.");
        }
        Nodo<T> actual = tope;
        while (actual != null) {
            accion.accept(actual.getDato());
            actual = actual.getSiguiente();
        }
    }

    /** Copia los elementos a un arreglo, del tope al fondo. */
    public Object[] aArreglo() {
        Object[] arreglo = new Object[tamanio];
        int i = 0;
        Nodo<T> actual = tope;
        while (actual != null) {
            arreglo[i++] = actual.getDato();
            actual = actual.getSiguiente();
        }
        return arreglo;
    }

    /** Muestra la pila del tope al fondo, numerando cada elemento. */
    @Override
    public String toString() {
        if (isEmpty()) {
            return "(pila vacía)";
        }
        StringBuilder sb = new StringBuilder();
        Nodo<T> actual = tope;
        int posicion = 1;
        while (actual != null) {
            sb.append(posicion).append(". ").append(actual.getDato());
            if (posicion == 1) {
                sb.append("   <- tope");
            }
            sb.append(System.lineSeparator());
            actual = actual.getSiguiente();
            posicion++;
        }
        return sb.toString();
    }
}
