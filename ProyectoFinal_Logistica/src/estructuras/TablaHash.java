package estructuras;

/**
 * Tabla hash genérica para búsqueda rápida por identificador.
 *
 * - Función hash propia: para claves String se calcula un hash polinomial
 *   recorriendo los caracteres (h = h * 31 + c); el índice de la cubeta es
 *   ese valor (sin signo) módulo la capacidad.
 * - Colisiones: encadenamiento. Cada cubeta es una lista enlazada de
 *   {@link NodoHash}; si dos claves caen en la misma cubeta, se encadenan.
 * - Rehashing: cuando (elementos / capacidad) supera el factor de carga
 *   (0.75), la capacidad se agranda a un número primo de aproximadamente el
 *   doble y todos los elementos se reubican.
 *
 * Operaciones promedio O(1). No se permiten claves ni valores nulos.
 */
public class TablaHash<K, V> {

    private static final int CAPACIDAD_INICIAL = 11;      // número primo
    private static final double FACTOR_CARGA_MAXIMO = 0.75;

    private NodoHash<K, V>[] cubetas;
    private int tamanio;

    public TablaHash() {
        this(CAPACIDAD_INICIAL);
    }

    public TablaHash(int capacidadInicial) {
        if (capacidadInicial <= 0) {
            throw new IllegalArgumentException("La capacidad inicial debe ser mayor a 0.");
        }
        cubetas = crearArreglo(siguientePrimo(capacidadInicial));
        tamanio = 0;
    }

    // ---------------- Función hash ----------------

    /** Calcula el índice de la cubeta para una clave. */
    private int indice(K clave, int capacidad) {
        int h = calcularHash(clave);
        return (h & 0x7FFFFFFF) % capacidad;    // quita el signo y ajusta al rango
    }

    /**
     * Hash polinomial propio para String: h = c0*31^(n-1) + c1*31^(n-2) + ... + c(n-1).
     * Para otros tipos de clave se usa el hashCode() del objeto.
     */
    private int calcularHash(K clave) {
        if (clave instanceof String) {
            String texto = (String) clave;
            int h = 0;
            for (int i = 0; i < texto.length(); i++) {
                h = 31 * h + texto.charAt(i);
            }
            return h;
        }
        return clave.hashCode();
    }

    // ---------------- Operaciones principales ----------------

    /**
     * Guarda el par clave-valor. Si la clave ya existía, reemplaza su valor.
     * @return el valor anterior, o null si la clave era nueva.
     */
    public V put(K clave, V valor) {
        validarClave(clave);
        if (valor == null) {
            throw new IllegalArgumentException("El valor no puede ser nulo.");
        }

        int i = indice(clave, cubetas.length);
        NodoHash<K, V> actual = cubetas[i];
        while (actual != null) {
            if (actual.getClave().equals(clave)) {
                V anterior = actual.getValor();
                actual.setValor(valor);           // clave existente: actualizar
                return anterior;
            }
            actual = actual.getSiguiente();
        }

        // Clave nueva: se inserta al inicio de la cadena (O(1))
        NodoHash<K, V> nuevo = new NodoHash<>(clave, valor);
        nuevo.setSiguiente(cubetas[i]);
        cubetas[i] = nuevo;
        tamanio++;

        if (factorDeCarga() > FACTOR_CARGA_MAXIMO) {
            rehash();
        }
        return null;
    }

    /** @return el valor asociado a la clave, o null si no existe. */
    public V get(K clave) {
        validarClave(clave);
        NodoHash<K, V> actual = cubetas[indice(clave, cubetas.length)];
        while (actual != null) {
            if (actual.getClave().equals(clave)) {
                return actual.getValor();
            }
            actual = actual.getSiguiente();
        }
        return null;
    }

    /**
     * Elimina la clave de la tabla.
     * @return el valor que tenía, o null si no existía.
     */
    public V remove(K clave) {
        validarClave(clave);
        int i = indice(clave, cubetas.length);
        NodoHash<K, V> actual = cubetas[i];
        NodoHash<K, V> anterior = null;
        while (actual != null) {
            if (actual.getClave().equals(clave)) {
                if (anterior == null) {
                    cubetas[i] = actual.getSiguiente();     // era el primero de la cadena
                } else {
                    anterior.setSiguiente(actual.getSiguiente());
                }
                tamanio--;
                return actual.getValor();
            }
            anterior = actual;
            actual = actual.getSiguiente();
        }
        return null;
    }

    public boolean containsKey(K clave) {
        return get(clave) != null;     // los valores nunca son null
    }

    public int size() {
        return tamanio;
    }

    public boolean isEmpty() {
        return tamanio == 0;
    }

    /** Vacía la tabla conservando su capacidad actual. */
    public void limpiar() {
        cubetas = crearArreglo(cubetas.length);
        tamanio = 0;
    }

    // ---------------- Consultas de todos los elementos ----------------

    /** Devuelve todas las claves (sin orden particular). */
    public ListaDoblementeEnlazada<K> claves() {
        ListaDoblementeEnlazada<K> lista = new ListaDoblementeEnlazada<>();
        for (int i = 0; i < cubetas.length; i++) {
            NodoHash<K, V> actual = cubetas[i];
            while (actual != null) {
                lista.insertarFinal(actual.getClave());
                actual = actual.getSiguiente();
            }
        }
        return lista;
    }

    /** Devuelve todos los valores (sin orden particular). */
    public ListaDoblementeEnlazada<V> valores() {
        ListaDoblementeEnlazada<V> lista = new ListaDoblementeEnlazada<>();
        for (int i = 0; i < cubetas.length; i++) {
            NodoHash<K, V> actual = cubetas[i];
            while (actual != null) {
                lista.insertarFinal(actual.getValor());
                actual = actual.getSiguiente();
            }
        }
        return lista;
    }

    // ---------------- Información interna (útil para la defensa) ----------------

    public int getCapacidad() {
        return cubetas.length;
    }

    public double factorDeCarga() {
        return (double) tamanio / cubetas.length;
    }

    /** Número de elementos que comparten cubeta con otro (colisiones actuales). */
    public int contarColisiones() {
        int colisiones = 0;
        for (int i = 0; i < cubetas.length; i++) {
            if (cubetas[i] != null) {
                NodoHash<K, V> actual = cubetas[i].getSiguiente();
                while (actual != null) {
                    colisiones++;
                    actual = actual.getSiguiente();
                }
            }
        }
        return colisiones;
    }

    // ---------------- Rehashing ----------------

    /** Agranda la tabla y reubica cada elemento según la nueva capacidad. */
    private void rehash() {
        NodoHash<K, V>[] viejas = cubetas;
        cubetas = crearArreglo(siguientePrimo(viejas.length * 2 + 1));

        for (int i = 0; i < viejas.length; i++) {
            NodoHash<K, V> actual = viejas[i];
            while (actual != null) {
                NodoHash<K, V> siguiente = actual.getSiguiente();
                int j = indice(actual.getClave(), cubetas.length);
                actual.setSiguiente(cubetas[j]);       // se reutiliza el mismo nodo
                cubetas[j] = actual;
                actual = siguiente;
            }
        }
    }

    /** Menor número primo mayor o igual a n (los primos reparten mejor con el módulo). */
    private static int siguientePrimo(int n) {
        int candidato = Math.max(n, 2);
        while (!esPrimo(candidato)) {
            candidato++;
        }
        return candidato;
    }

    private static boolean esPrimo(int n) {
        if (n < 2) {
            return false;
        }
        for (int d = 2; (long) d * d <= n; d++) {
            if (n % d == 0) {
                return false;
            }
        }
        return true;
    }

    /** Java no permite "new NodoHash<K, V>[n]", por eso se crea sin tipo y se convierte. */
    @SuppressWarnings({"unchecked", "rawtypes"})
    private NodoHash<K, V>[] crearArreglo(int capacidad) {
        return (NodoHash<K, V>[]) new NodoHash[capacidad];
    }

    private void validarClave(K clave) {
        if (clave == null) {
            throw new IllegalArgumentException("La clave no puede ser nula.");
        }
    }

    @Override
    public String toString() {
        StringBuilder sb = new StringBuilder("{");
        boolean primero = true;
        for (int i = 0; i < cubetas.length; i++) {
            NodoHash<K, V> actual = cubetas[i];
            while (actual != null) {
                if (!primero) {
                    sb.append(", ");
                }
                sb.append(actual.getClave()).append("=").append(actual.getValor());
                primero = false;
                actual = actual.getSiguiente();
            }
        }
        return sb.append("}").toString();
    }
}
