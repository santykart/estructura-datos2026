package modelo;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

/**
 * Registro de una operación realizada sobre un paquete.
 * Se guarda en la pila de historial para poder deshacer la última modificación:
 * - REGISTRO:      se registró un paquete nuevo  -> deshacer = eliminarlo.
 * - MODIFICACION:  se cambiaron sus datos        -> deshacer = restaurar paqueteAnterior.
 * - CAMBIO_ESTADO: se cambió su estado           -> deshacer = restaurar paqueteAnterior.
 * - ELIMINACION:   se eliminó el paquete         -> deshacer = volver a insertar paqueteAnterior.
 */
public class OperacionHistorial {

    /** Tipos de operación que se pueden deshacer. */
    public enum TipoOperacion {
        REGISTRO,
        MODIFICACION,
        CAMBIO_ESTADO,
        ELIMINACION
    }

    private static final DateTimeFormatter FORMATO =
            DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    private final TipoOperacion tipo;
    private final String idPaquete;
    private final Paquete paqueteAnterior;   // copia del estado previo (null en REGISTRO)
    private final String descripcion;
    private final LocalDateTime fechaHora;

    /**
     * @param tipo            tipo de operación realizada
     * @param idPaquete       id del paquete afectado
     * @param paqueteAnterior estado del paquete ANTES de la operación
     *                        (se guarda una copia; puede ser null solo en REGISTRO)
     * @param descripcion     texto descriptivo para mostrar al usuario
     */
    public OperacionHistorial(TipoOperacion tipo, String idPaquete,
                              Paquete paqueteAnterior, String descripcion) {
        if (tipo == null) {
            throw new IllegalArgumentException("El tipo de operación no puede ser nulo.");
        }
        if (idPaquete == null || idPaquete.trim().isEmpty()) {
            throw new IllegalArgumentException("El id del paquete no puede estar vacío.");
        }
        if (tipo != TipoOperacion.REGISTRO && paqueteAnterior == null) {
            throw new IllegalArgumentException(
                    "La operación " + tipo + " requiere el estado anterior del paquete.");
        }
        this.tipo = tipo;
        this.idPaquete = idPaquete.trim();
        // Se guarda una copia para que cambios futuros no alteren el historial
        this.paqueteAnterior = (paqueteAnterior == null) ? null : paqueteAnterior.copiar();
        this.descripcion = (descripcion == null) ? "" : descripcion.trim();
        this.fechaHora = LocalDateTime.now();
    }

    public TipoOperacion getTipo() {
        return tipo;
    }

    public String getIdPaquete() {
        return idPaquete;
    }

    /** Devuelve una copia del estado anterior (o null si es un REGISTRO). */
    public Paquete getPaqueteAnterior() {
        return (paqueteAnterior == null) ? null : paqueteAnterior.copiar();
    }

    public String getDescripcion() {
        return descripcion;
    }

    public LocalDateTime getFechaHora() {
        return fechaHora;
    }

    @Override
    public String toString() {
        return "[" + fechaHora.format(FORMATO) + "] " + tipo
                + " - paquete " + idPaquete
                + (descripcion.isEmpty() ? "" : " : " + descripcion);
    }
}
