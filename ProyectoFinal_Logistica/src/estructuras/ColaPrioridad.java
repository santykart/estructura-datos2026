package estructuras;

import java.util.function.Consumer;

/**
 * Cola de prioridad genérica para atender envíos urgentes.
 *
 * Implementación: lista enlazada simple que se mantiene SIEMPRE ORDENADA.
 *  - enqueue: recorre la lista y coloca el nuevo elemento DESPUÉS de todos
 *    los que tienen prioridad mayor o IGUAL a la suya. O(n).
 *  - dequeue: saca siempre el primer nodo, que es el de mayor prioridad. O(1).
 *
 * El "mayor o igual" es la clave del desempate: si dos elementos tienen la
 * misma prioridad, el que llegó después queda detrás del que llegó antes,
 * así que en empates se respeta estrictamente el orden de llegada (FIFO).
 *
 * El orden lo define un {@link Comparador}: comparar(a, b) < 0 significa
 * que 'a' debe atenderse antes que 'b'.
 * Ejemplo para solicitudes: comparar por prioridad (ALTA > MEDIA > BAJA)
 * y, si empatan, por ordenLlegada.
 */
public class ColaPrioridad<T> {

    private final Comparador<T> comparador;
    private Nodo<T> frente;   // elemento de mayor prioridad
    private int tamanio;

    public ColaPrioridad(Comparador<T> comparador) {
        if (comparador == null) {
            throw new IllegalArgumentException("La cola de prioridad necesita un comparador.");
        }
        this.comparador = comparador;
        this.frente = null;
        this.tamanio = 0;
    }

    /** Inserta el elemento en su posición según la prioridad. */
    public void enqueue(T dato) {
        if (dato == null) {
            throw new IllegalArgumentException("No se permiten elementos nulos en la cola de prioridad.");
        }
        Nodo<T> nuevo = new Nodo<>(dato);

        // Caso 1: cola vacía, o el nuevo tiene MÁS prioridad que el frente
        // (estrictamente: en empate no se adelanta)
        if (isEmpty() || comparador.comparar(dato, frente.getDato()) < 0) {
            nuevo.setSiguiente(frente);
            frente = nuevo;
        } else {
            // Caso 2: avanzar mientras el siguiente tenga prioridad mayor o igual
            Nodo<T> actual = frente;
            while (actual.getSiguiente() != null
                    && comparador.comparar(actual.getSiguiente().getDato(), dato) <= 0) {
                actual = actual.getSiguiente();
            }
            nuevo.setSiguiente(actual.getSiguiente());
            actual.setSiguiente(nuevo);
        }
        tamanio++;
    }

    /** Saca y devuelve el elemento de mayor prioridad. */
    public T dequeue() {
        if (isEmpty()) {
            throw new EstructuraVaciaException("La cola de prioridad está vacía: no hay envíos urgentes.");
        }
        T dato = frente.getDato();
        frente = frente.getSiguiente();
        tamanio--;
        return dato;
    }

    /** Devuelve el elemento de mayor prioridad sin sacarlo. */
    public T peek() {
        if (isEmpty()) {
            throw new EstructuraVaciaException("La cola de prioridad está vacía: no hay frente.");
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
        tamanio = 0;
    }

    /** Aplica la acción a cada elemento en orden de atención, sin modificar la cola. */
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

    /** Copia los elementos a un arreglo, en orden de atención. */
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
        StringBuilder sb = new StringBuilder("siguiente en atender -> [");
        Nodo<T> actual = frente;
        while (actual != null) {
            sb.append(actual.getDato());
            if (actual.getSiguiente() != null) {
                sb.append(", ");
            }
            actual = actual.getSiguiente();
        }
        return sb.append("]").toString();
    }
}
