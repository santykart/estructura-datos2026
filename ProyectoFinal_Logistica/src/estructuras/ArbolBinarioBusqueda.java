package estructuras;

/**
 * Árbol binario de búsqueda (ABB) genérico.
 *
 * El orden lo define un {@link Comparador} (por ejemplo, paquetes por peso,
 * por prioridad o por id). Regla de colocación de cada nodo:
 *
 *      izquierdo  <  nodo  <=  derecho
 *
 * Es decir, los elementos con la MISMA clave (empates) van a la derecha.
 * Así se pueden clasificar varios paquetes con el mismo peso o prioridad, y el
 * recorrido inorden los devuelve ordenados respetando su orden de inserción.
 *
 * Para identificar un elemento concreto (al eliminar o en contiene) se usa
 * equals(); para ubicarlo dentro del árbol se usa el comparador.
 */
public class ArbolBinarioBusqueda<T> {

    private final Comparador<T> comparador;
    private NodoArbol<T> raiz;
    private int tamanio;

    public ArbolBinarioBusqueda(Comparador<T> comparador) {
        if (comparador == null) {
            throw new IllegalArgumentException("El árbol necesita un comparador.");
        }
        this.comparador = comparador;
        this.raiz = null;
        this.tamanio = 0;
    }

    // ---------------- Inserción ----------------

    /** Inserta un elemento en su posición según el comparador. */
    public void insertar(T dato) {
        validarNoNulo(dato);
        raiz = insertarRec(raiz, dato);
        tamanio++;
    }

    private NodoArbol<T> insertarRec(NodoArbol<T> nodo, T dato) {
        if (nodo == null) {
            return new NodoArbol<>(dato);           // lugar encontrado
        }
        if (comparador.comparar(dato, nodo.getDato()) < 0) {
            nodo.setIzquierdo(insertarRec(nodo.getIzquierdo(), dato));
        } else {
            nodo.setDerecho(insertarRec(nodo.getDerecho(), dato));   // mayor o igual
        }
        return nodo;
    }

    // ---------------- Búsqueda ----------------

    /**
     * Busca el primer elemento cuya clave sea igual a la dada (comparador == 0).
     * @return el elemento encontrado, o null si no existe.
     */
    public T buscar(T clave) {
        validarNoNulo(clave);
        NodoArbol<T> actual = raiz;
        while (actual != null) {
            int cmp = comparador.comparar(clave, actual.getDato());
            if (cmp == 0) {
                return actual.getDato();
            }
            actual = (cmp < 0) ? actual.getIzquierdo() : actual.getDerecho();
        }
        return null;
    }

    /**
     * Devuelve TODOS los elementos con la misma clave (por ejemplo, todos los
     * paquetes de prioridad ALTA), en orden de inserción.
     */
    public ListaDoblementeEnlazada<T> buscarIguales(T clave) {
        validarNoNulo(clave);
        ListaDoblementeEnlazada<T> resultado = new ListaDoblementeEnlazada<>();
        buscarIgualesRec(raiz, clave, resultado);
        return resultado;
    }

    private void buscarIgualesRec(NodoArbol<T> nodo, T clave, ListaDoblementeEnlazada<T> resultado) {
        if (nodo == null) {
            return;
        }
        int cmp = comparador.comparar(clave, nodo.getDato());
        if (cmp < 0) {
            buscarIgualesRec(nodo.getIzquierdo(), clave, resultado);
        } else if (cmp > 0) {
            buscarIgualesRec(nodo.getDerecho(), clave, resultado);
        } else {
            // Iguales: los empates siempre quedan en el subárbol derecho
            resultado.insertarFinal(nodo.getDato());
            buscarIgualesRec(nodo.getDerecho(), clave, resultado);
        }
    }

    /** Indica si este elemento concreto (equals) está en el árbol. */
    public boolean contiene(T dato) {
        validarNoNulo(dato);
        NodoArbol<T> actual = raiz;
        while (actual != null) {
            int cmp = comparador.comparar(dato, actual.getDato());
            if (cmp == 0 && dato.equals(actual.getDato())) {
                return true;
            }
            // Si la clave empata pero no es el mismo elemento, sigue a la derecha
            actual = (cmp < 0) ? actual.getIzquierdo() : actual.getDerecho();
        }
        return false;
    }

    /** Elemento con la menor clave (el nodo más a la izquierda). */
    public T minimo() {
        if (isEmpty()) {
            throw new EstructuraVaciaException("El árbol está vacío.");
        }
        return nodoMinimo(raiz).getDato();
    }

    /** Elemento con la mayor clave (el nodo más a la derecha). */
    public T maximo() {
        if (isEmpty()) {
            throw new EstructuraVaciaException("El árbol está vacío.");
        }
        NodoArbol<T> actual = raiz;
        while (actual.getDerecho() != null) {
            actual = actual.getDerecho();
        }
        return actual.getDato();
    }

    // ---------------- Eliminación ----------------

    /**
     * Elimina este elemento concreto (equals) del árbol.
     * @return true si se eliminó, false si no estaba.
     */
    public boolean eliminar(T dato) {
        validarNoNulo(dato);
        if (!contiene(dato)) {
            return false;
        }
        raiz = eliminarRec(raiz, dato);
        tamanio--;
        return true;
    }

    /**
     * Elimina el dato del subárbol y devuelve la nueva raíz de ese subárbol.
     * Tres casos:
     *  1) Hoja: se quita.
     *  2) Un solo hijo: el hijo ocupa su lugar.
     *  3) Dos hijos: se reemplaza por su sucesor inorden (el mínimo del
     *     subárbol derecho) y luego se quita ese sucesor.
     */
    private NodoArbol<T> eliminarRec(NodoArbol<T> nodo, T dato) {
        if (nodo == null) {
            return null;
        }
        int cmp = comparador.comparar(dato, nodo.getDato());
        if (cmp < 0) {
            nodo.setIzquierdo(eliminarRec(nodo.getIzquierdo(), dato));
        } else if (cmp > 0 || !dato.equals(nodo.getDato())) {
            // Mayor, o misma clave pero otro elemento: está a la derecha
            nodo.setDerecho(eliminarRec(nodo.getDerecho(), dato));
        } else {
            // Encontrado
            if (nodo.getIzquierdo() == null) {
                return nodo.getDerecho();           // casos 1 y 2
            }
            if (nodo.getDerecho() == null) {
                return nodo.getIzquierdo();         // caso 2
            }
            NodoArbol<T> sucesor = nodoMinimo(nodo.getDerecho());   // caso 3
            nodo.setDato(sucesor.getDato());
            nodo.setDerecho(eliminarMinimo(nodo.getDerecho()));
        }
        return nodo;
    }

    /** Quita el nodo más a la izquierda del subárbol y devuelve la nueva raíz. */
    private NodoArbol<T> eliminarMinimo(NodoArbol<T> nodo) {
        if (nodo.getIzquierdo() == null) {
            return nodo.getDerecho();
        }
        nodo.setIzquierdo(eliminarMinimo(nodo.getIzquierdo()));
        return nodo;
    }

    private NodoArbol<T> nodoMinimo(NodoArbol<T> nodo) {
        while (nodo.getIzquierdo() != null) {
            nodo = nodo.getIzquierdo();
        }
        return nodo;
    }

    // ---------------- Recorridos ----------------

    /** Preorden: raíz, izquierdo, derecho. */
    public ListaDoblementeEnlazada<T> preorden() {
        ListaDoblementeEnlazada<T> resultado = new ListaDoblementeEnlazada<>();
        preordenRec(raiz, resultado);
        return resultado;
    }

    private void preordenRec(NodoArbol<T> nodo, ListaDoblementeEnlazada<T> resultado) {
        if (nodo == null) {
            return;
        }
        resultado.insertarFinal(nodo.getDato());
        preordenRec(nodo.getIzquierdo(), resultado);
        preordenRec(nodo.getDerecho(), resultado);
    }

    /** Inorden: izquierdo, raíz, derecho. Devuelve los elementos ORDENADOS. */
    public ListaDoblementeEnlazada<T> inorden() {
        ListaDoblementeEnlazada<T> resultado = new ListaDoblementeEnlazada<>();
        inordenRec(raiz, resultado);
        return resultado;
    }

    private void inordenRec(NodoArbol<T> nodo, ListaDoblementeEnlazada<T> resultado) {
        if (nodo == null) {
            return;
        }
        inordenRec(nodo.getIzquierdo(), resultado);
        resultado.insertarFinal(nodo.getDato());
        inordenRec(nodo.getDerecho(), resultado);
    }

    /** Postorden: izquierdo, derecho, raíz. */
    public ListaDoblementeEnlazada<T> postorden() {
        ListaDoblementeEnlazada<T> resultado = new ListaDoblementeEnlazada<>();
        postordenRec(raiz, resultado);
        return resultado;
    }

    private void postordenRec(NodoArbol<T> nodo, ListaDoblementeEnlazada<T> resultado) {
        if (nodo == null) {
            return;
        }
        postordenRec(nodo.getIzquierdo(), resultado);
        postordenRec(nodo.getDerecho(), resultado);
        resultado.insertarFinal(nodo.getDato());
    }

    // ---------------- Información ----------------

    /** Altura del árbol: 0 si está vacío, 1 si solo tiene raíz. */
    public int altura() {
        return alturaRec(raiz);
    }

    private int alturaRec(NodoArbol<T> nodo) {
        if (nodo == null) {
            return 0;
        }
        return 1 + Math.max(alturaRec(nodo.getIzquierdo()), alturaRec(nodo.getDerecho()));
    }

    public int size() {
        return tamanio;
    }

    public boolean isEmpty() {
        return tamanio == 0;
    }

    /** Vacía el árbol. */
    public void limpiar() {
        raiz = null;
        tamanio = 0;
    }

    @Override
    public String toString() {
        return "ABB(inorden)=" + inorden();
    }

    private void validarNoNulo(T dato) {
        if (dato == null) {
            throw new IllegalArgumentException("No se permiten elementos nulos en el árbol.");
        }
    }
}
