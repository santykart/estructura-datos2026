package modelo;

/**
 * Estados posibles de un envío durante su ciclo de vida.
 */
public enum EstadoEnvio {
    PENDIENTE,
    EN_TRANSITO,
    ENTREGADO,
    CANCELADO
}
