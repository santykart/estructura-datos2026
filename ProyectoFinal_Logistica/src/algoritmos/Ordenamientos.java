package algoritmos;

import estructuras.Comparador;

/**
 * Algoritmos de ordenamiento genéricos implementados desde cero.
 * Todos ordenan el arreglo "en sitio" (modifican el mismo arreglo) de menor
 * a mayor según el {@link Comparador} recibido.
 *
 * | Algoritmo | Mejor caso | Promedio  | Peor caso | Estable |
 * |-----------|------------|-----------|-----------|---------|
 * | Inserción | O(n)       | O(n^2)    | O(n^2)    | Sí      |
 * | Selección | O(n^2)     | O(n^2)    | O(n^2)    | No      |
 * | QuickSort | O(n log n) | O(n log n)| O(n^2)    | No      |
 *
 * Estable = los elementos con la misma clave conservan su orden original.
 *
 * Arreglos nulos, vacíos o de un elemento ya están "ordenados": se regresa
 * sin hacer nada. Los elementos nulos dentro del arreglo no se permiten.
 */
public final class Ordenamientos {

    private Ordenamientos() {
        // Clase utilitaria: no se instancia
    }

    // ======================= INSERCIÓN =======================

    /**
     * Recorre el arreglo de izquierda a derecha; cada elemento se "inserta"
     * en su lugar dentro de la parte izquierda (ya ordenada), recorriendo
     * hacia la derecha los elementos mayores que él.
     */
    public static <T> void ordenamientoInsercion(T[] arreglo, Comparador<T> comparador) {
        if (!necesitaOrdenarse(arreglo, comparador)) {
            return;
        }
        for (int i = 1; i < arreglo.length; i++) {
            T actual = arreglo[i];
            int j = i - 1;
            // Mientras el de la izquierda sea MAYOR, se recorre una posición
            // (con "mayor" y no "mayor o igual" se mantiene la estabilidad)
            while (j >= 0 && comparador.comparar(arreglo[j], actual) > 0) {
                arreglo[j + 1] = arreglo[j];
                j--;
            }
            arreglo[j + 1] = actual;
        }
    }

    // ======================= SELECCIÓN =======================

    /**
     * En cada pasada busca el MENOR elemento de la parte no ordenada y lo
     * intercambia con el primero de esa parte.
     */
    public static <T> void ordenamientoSeleccion(T[] arreglo, Comparador<T> comparador) {
        if (!necesitaOrdenarse(arreglo, comparador)) {
            return;
        }
        for (int i = 0; i < arreglo.length - 1; i++) {
            int indiceMenor = i;
            for (int j = i + 1; j < arreglo.length; j++) {
                if (comparador.comparar(arreglo[j], arreglo[indiceMenor]) < 0) {
                    indiceMenor = j;
                }
            }
            if (indiceMenor != i) {
                intercambiar(arreglo, i, indiceMenor);
            }
        }
    }

    // ======================= QUICKSORT =======================

    /**
     * Divide y vencerás: elige un pivote, pasa los menores a la izquierda y
     * los mayores a la derecha (partición), y ordena cada lado recursivamente.
     */
    public static <T> void quickSort(T[] arreglo, Comparador<T> comparador) {
        if (!necesitaOrdenarse(arreglo, comparador)) {
            return;
        }
        quickSortRec(arreglo, 0, arreglo.length - 1, comparador);
    }

    private static <T> void quickSortRec(T[] arreglo, int inicio, int fin, Comparador<T> comparador) {
        if (inicio >= fin) {
            return;                                    // 0 o 1 elemento: ya ordenado
        }
        int corte = particionar(arreglo, inicio, fin, comparador);
        quickSortRec(arreglo, inicio, corte, comparador);
        quickSortRec(arreglo, corte + 1, fin, comparador);
    }

    /**
     * Partición de Hoare con el elemento del MEDIO como pivote
     * (evita el peor caso con arreglos ya ordenados).
     *  - i avanza desde la izquierda mientras el elemento sea MENOR que el pivote.
     *  - j retrocede desde la derecha mientras el elemento sea MAYOR que el pivote.
     *  - Si no se han cruzado, se intercambian y se continúa.
     * Al terminar, todo en [inicio..j] es <= pivote y todo en [j+1..fin] es >= pivote.
     * Con muchos elementos iguales también divide en partes parecidas.
     */
    private static <T> int particionar(T[] arreglo, int inicio, int fin, Comparador<T> comparador) {
        T pivote = arreglo[inicio + (fin - inicio) / 2];
        int i = inicio - 1;
        int j = fin + 1;
        while (true) {
            do {
                i++;
            } while (comparador.comparar(arreglo[i], pivote) < 0);

            do {
                j--;
            } while (comparador.comparar(arreglo[j], pivote) > 0);

            if (i >= j) {
                return j;
            }
            intercambiar(arreglo, i, j);
        }
    }

    // ======================= AUXILIARES =======================

    private static <T> void intercambiar(T[] arreglo, int a, int b) {
        T temporal = arreglo[a];
        arreglo[a] = arreglo[b];
        arreglo[b] = temporal;
    }

    /**
     * Valida la entrada.
     * @return false si no hay nada que ordenar (nulo, vacío o un elemento).
     * @throws IllegalArgumentException si falta el comparador o hay elementos nulos.
     */
    private static <T> boolean necesitaOrdenarse(T[] arreglo, Comparador<T> comparador) {
        if (arreglo == null || arreglo.length <= 1) {
            return false;
        }
        if (comparador == null) {
            throw new IllegalArgumentException("Se necesita un comparador para ordenar.");
        }
        for (int i = 0; i < arreglo.length; i++) {
            if (arreglo[i] == null) {
                throw new IllegalArgumentException("El arreglo contiene un elemento nulo en la posición " + i + ".");
            }
        }
        return true;
    }
}
