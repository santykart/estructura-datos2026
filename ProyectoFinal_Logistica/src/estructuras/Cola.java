package estructuras;

import java.util.function.Consumer;

/**
 * Cola genérica (FIFO: el primero en entrar es el primero en salir),
 * implementada con nodos enlazados y referencias al frente y al final,
 * por lo que encolar y desencolar son O(1).
 * Se usa para las solicitudes de envío normales.
 */
public class Cola<T> {

    private Nodo<T> frente;   // de aquí se sacan los elementos
    private Nodo<T> fin;      // aquí se agregan los elementos
    private int tamanio;

    public Cola() {
        frente = null;
        fin = null;
        tamanio = 0;
    }

    /** Agrega un elemento al final de la cola. */
    public void enqueue(T dato) {
        if (dato == null) {
            throw new IllegalArgumentException("No se permiten elementos nulos en la cola.");
        }
        Nodo<T> nuevo = new Nodo<>(dato);
        if (isEmpty()) {
            frente = nuevo;
        } else {
            fin.setSiguiente(nuevo);
        }
        fin = nuevo;
        tamanio++;
    }

    /** Saca y devuelve el elemento del frente. */
    public T dequeue() {
        if (isEmpty()) {
            throw new EstructuraVaciaException("La cola está vacía: no hay nada que atender.");
        }
        T dato = frente.getDato();
        frente = frente.getSiguiente();
        if (frente == null) {
            fin = null;   // la cola quedó vacía
        }
        tamanio--;
        return dato;
    }

    /** Devuelve el elemento del frente sin sacarlo. */
    public T peek() {
        if (isEmpty()) {
            throw new EstructuraVaciaException("La cola está vacía: no hay frente.");
        }
        return frente.getDato();
    }

    public boolean isEmpty() {
        return tamanio == 0;
    }

    public int size() {
        return tamanio;
    }

    /** Vacía la cola. */
    public void limpiar() {
        frente = null;
        fin = null;
        tamanio = 0;
    }

    /** Aplica la acción a cada elemento, del frente al final, sin modificar la cola. */
    public void recorrer(Consumer<T> accion) {
        if (accion == null) {
            throw new IllegalArgumentException("La acción no puede ser nula.");
        }
        Nodo<T> actual = frente;
        while (actual != null) {
            accion.accept(actual.getDato());
            actual = actual.getSiguiente();
        }
    }

    /** Copia los elementos a un arreglo, del frente al final. */
    public Object[] aArreglo() {
        Object[] arreglo = new Object[tamanio];
        int i = 0;
        Nodo<T> actual = frente;
        while (actual != null) {
            arreglo[i++] = actual.getDato();
            actual = actual.getSiguiente();
        }
        return arreglo;
    }

    @Override
    public String toString() {
        StringBuilder sb = new StringBuilder("frente -> [");
        Nodo<T> actual = frente;
        while (actual != null) {
            sb.append(actual.getDato());
            if (actual.getSiguiente() != null) {
                sb.append(", ");
            }
            actual = actual.getSiguiente();
        }
        return sb.append("] <- fin").toString();
    }
}
