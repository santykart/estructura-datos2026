package persistencia;

/**
 * Error al guardar o cargar datos: archivo inexistente, sin permisos,
 * formato dañado o datos inconsistentes. El mensaje indica el archivo y la
 * línea con el problema cuando es posible.
 *
 * Es una excepción "verificada" (extends Exception): el compilador obliga a
 * quien guarda o carga a manejar el error.
 */
public class PersistenciaException extends Exception {

    private static final long serialVersionUID = 1L;

    public PersistenciaException(String mensaje) {
        super(mensaje);
    }

    public PersistenciaException(String mensaje, Throwable causa) {
        super(mensaje, causa);
    }
}
