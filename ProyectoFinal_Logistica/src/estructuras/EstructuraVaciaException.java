package estructuras;

/**
 * Se lanza al intentar sacar o consultar un elemento de una estructura vacía.
 */
public class EstructuraVaciaException extends RuntimeException {

    private static final long serialVersionUID = 1L;

    public EstructuraVaciaException(String mensaje) {
        super(mensaje);
    }
}
