package estructuras;

import java.util.function.Consumer;
import java.util.function.IntFunction;
import java.util.function.Predicate;

/**
 * Lista doblemente enlazada genérica.
 * Cada nodo conoce a su anterior y a su siguiente, por lo que se puede
 * recorrer en ambos sentidos e insertar/eliminar en los extremos en O(1).
 * Se usa para administrar los paquetes.
 */
public class ListaDoblementeEnlazada<T> {

    private NodoDoble<T> cabeza;   // primer nodo
    private NodoDoble<T> cola;     // último nodo
    private int tamanio;

    public ListaDoblementeEnlazada() {
        cabeza = null;
        cola = null;
        tamanio = 0;
    }

    // ---------------- Inserción ----------------

    /** Inserta un elemento al inicio. O(1). */
    public void insertarInicio(T dato) {
        validarNoNulo(dato);
        NodoDoble<T> nuevo = new NodoDoble<>(dato);
        if (isEmpty()) {
            cabeza = nuevo;
            cola = nuevo;
        } else {
            nuevo.setSiguiente(cabeza);
            cabeza.setAnterior(nuevo);
            cabeza = nuevo;
        }
        tamanio++;
    }

    /** Inserta un elemento al final. O(1). */
    public void insertarFinal(T dato) {
        validarNoNulo(dato);
        NodoDoble<T> nuevo = new NodoDoble<>(dato);
        if (isEmpty()) {
            cabeza = nuevo;
            cola = nuevo;
        } else {
            nuevo.setAnterior(cola);
            cola.setSiguiente(nuevo);
            cola = nuevo;
        }
        tamanio++;
    }

    // ---------------- Eliminación ----------------

    /**
     * Elimina el primer elemento que cumpla la condición.
     * @return el elemento eliminado, o null si ninguno cumple.
     */
    public T eliminarSi(Predicate<T> condicion) {
        if (condicion == null) {
            throw new IllegalArgumentException("La condición no puede ser nula.");
        }
        NodoDoble<T> actual = cabeza;
        while (actual != null) {
            if (condicion.test(actual.getDato())) {
                desenlazar(actual);
                return actual.getDato();
            }
            actual = actual.getSiguiente();
        }
        return null;
    }

    /**
     * Elimina la primera aparición del valor (comparando con equals).
     * @return true si se eliminó, false si no estaba.
     */
    public boolean eliminar(T valor) {
        validarNoNulo(valor);
        return eliminarSi(dato -> dato.equals(valor)) != null;
    }

    /** Elimina y devuelve el elemento en la posición indicada. */
    public T eliminarEn(int indice) {
        NodoDoble<T> nodo = nodoEn(indice);
        desenlazar(nodo);
        return nodo.getDato();
    }

    /** Vacía la lista. */
    public void limpiar() {
        cabeza = null;
        cola = null;
        tamanio = 0;
    }

    // ---------------- Consulta ----------------

    /**
     * Devuelve el primer elemento que cumpla la condición.
     * @return el elemento encontrado, o null si ninguno cumple.
     */
    public T buscar(Predicate<T> condicion) {
        if (condicion == null) {
            throw new IllegalArgumentException("La condición no puede ser nula.");
        }
        NodoDoble<T> actual = cabeza;
        while (actual != null) {
            if (condicion.test(actual.getDato())) {
                return actual.getDato();
            }
            actual = actual.getSiguiente();
        }
        return null;
    }

    /** Indica si el valor está en la lista (comparando con equals). */
    public boolean contiene(T valor) {
        validarNoNulo(valor);
        return buscar(dato -> dato.equals(valor)) != null;
    }

    /** Devuelve el elemento en la posición indicada (0 = primero). */
    public T obtener(int indice) {
        return nodoEn(indice).getDato();
    }

    public T obtenerPrimero() {
        if (isEmpty()) {
            throw new EstructuraVaciaException("La lista está vacía.");
        }
        return cabeza.getDato();
    }

    public T obtenerUltimo() {
        if (isEmpty()) {
            throw new EstructuraVaciaException("La lista está vacía.");
        }
        return cola.getDato();
    }

    public int size() {
        return tamanio;
    }

    public boolean isEmpty() {
        return tamanio == 0;
    }

    // ---------------- Recorridos y conversión ----------------

    /** Aplica la acción a cada elemento, del primero al último. */
    public void recorrer(Consumer<T> accion) {
        if (accion == null) {
            throw new IllegalArgumentException("La acción no puede ser nula.");
        }
        NodoDoble<T> actual = cabeza;
        while (actual != null) {
            accion.accept(actual.getDato());
            actual = actual.getSiguiente();
        }
    }

    /** Aplica la acción a cada elemento, del último al primero. */
    public void recorrerInverso(Consumer<T> accion) {
        if (accion == null) {
            throw new IllegalArgumentException("La acción no puede ser nula.");
        }
        NodoDoble<T> actual = cola;
        while (actual != null) {
            accion.accept(actual.getDato());
            actual = actual.getAnterior();
        }
    }

    /**
     * Copia los elementos a un arreglo del tipo correcto.
     * Ejemplo: {@code Paquete[] arr = lista.aArreglo(Paquete[]::new);}
     * Útil para aplicar los algoritmos de ordenamiento.
     */
    public T[] aArreglo(IntFunction<T[]> generador) {
        if (generador == null) {
            throw new IllegalArgumentException("El generador de arreglos no puede ser nulo.");
        }
        T[] arreglo = generador.apply(tamanio);
        int i = 0;
        NodoDoble<T> actual = cabeza;
        while (actual != null) {
            arreglo[i++] = actual.getDato();
            actual = actual.getSiguiente();
        }
        return arreglo;
    }

    /** Copia los elementos a un arreglo de Object. */
    public Object[] aArreglo() {
        Object[] arreglo = new Object[tamanio];
        int i = 0;
        NodoDoble<T> actual = cabeza;
        while (actual != null) {
            arreglo[i++] = actual.getDato();
            actual = actual.getSiguiente();
        }
        return arreglo;
    }

    @Override
    public String toString() {
        StringBuilder sb = new StringBuilder("[");
        NodoDoble<T> actual = cabeza;
        while (actual != null) {
            sb.append(actual.getDato());
            if (actual.getSiguiente() != null) {
                sb.append(" <-> ");
            }
            actual = actual.getSiguiente();
        }
        return sb.append("]").toString();
    }

    // ---------------- Auxiliares privados ----------------

    /**
     * Busca el nodo en la posición indicada empezando por el extremo más
     * cercano (ventaja de la lista doble): recorre como máximo n/2 nodos.
     */
    private NodoDoble<T> nodoEn(int indice) {
        if (indice < 0 || indice >= tamanio) {
            throw new IndexOutOfBoundsException(
                    "Índice " + indice + " fuera de rango (tamaño " + tamanio + ").");
        }
        NodoDoble<T> actual;
        if (indice < tamanio / 2) {
            actual = cabeza;
            for (int i = 0; i < indice; i++) {
                actual = actual.getSiguiente();
            }
        } else {
            actual = cola;
            for (int i = tamanio - 1; i > indice; i--) {
                actual = actual.getAnterior();
            }
        }
        return actual;
    }

    /** Quita un nodo de la lista reconectando a sus vecinos. O(1). */
    private void desenlazar(NodoDoble<T> nodo) {
        NodoDoble<T> ant = nodo.getAnterior();
        NodoDoble<T> sig = nodo.getSiguiente();

        if (ant == null) {
            cabeza = sig;          // era el primero
        } else {
            ant.setSiguiente(sig);
        }

        if (sig == null) {
            cola = ant;            // era el último
        } else {
            sig.setAnterior(ant);
        }

        nodo.setAnterior(null);
        nodo.setSiguiente(null);
        tamanio--;
    }

    private void validarNoNulo(T dato) {
        if (dato == null) {
            throw new IllegalArgumentException("No se permiten elementos nulos en la lista.");
        }
    }
}
