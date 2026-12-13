package estructuras;

/**
 * Comparador propio (no se usa java.util.Comparator, que pertenece al
 * Java Collections Framework).
 *
 * comparar(a, b) debe devolver:
 *   - un número NEGATIVO si 'a' va antes que 'b',
 *   - CERO si son equivalentes,
 *   - un número POSITIVO si 'a' va después que 'b'.
 */
@FunctionalInterface
public interface Comparador<T> {

    int comparar(T a, T b);
}
