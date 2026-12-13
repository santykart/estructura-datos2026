package modelo;

/**
 * Solicitud para enviar un paquete.
 * - Si es prioritaria, irá a la cola de prioridad (envíos urgentes).
 * - Si no, irá a la cola normal.
 * El ordenLlegada permite desempatar: entre dos solicitudes con la misma
 * prioridad se atiende primero la que llegó antes (menor ordenLlegada).
 */
public final class SolicitudEnvio {

    private final String idSolicitud;
    private Paquete paquete;
    private boolean esPrioritaria;
    private long ordenLlegada;

    public SolicitudEnvio(String idSolicitud, Paquete paquete, boolean esPrioritaria, long ordenLlegada) {
        if (idSolicitud == null || idSolicitud.trim().isEmpty()) {
            throw new IllegalArgumentException("El id de la solicitud no puede estar vacío.");
        }
        this.idSolicitud = idSolicitud.trim();
        setPaquete(paquete);
        setEsPrioritaria(esPrioritaria);
        setOrdenLlegada(ordenLlegada);
    }

    public String getIdSolicitud() {
        return idSolicitud;
    }

    public Paquete getPaquete() {
        return paquete;
    }

    public boolean isEsPrioritaria() {
        return esPrioritaria;
    }

    public long getOrdenLlegada() {
        return ordenLlegada;
    }

    public void setPaquete(Paquete paquete) {
        if (paquete == null) {
            throw new IllegalArgumentException("La solicitud debe tener un paquete.");
        }
        this.paquete = paquete;
    }

    public void setEsPrioritaria(boolean esPrioritaria) {
        this.esPrioritaria = esPrioritaria;
    }

    public void setOrdenLlegada(long ordenLlegada) {
        if (ordenLlegada < 0) {
            throw new IllegalArgumentException("El orden de llegada no puede ser negativo.");
        }
        this.ordenLlegada = ordenLlegada;
    }

    @Override
    public String toString() {
        return "Solicitud[id=" + idSolicitud
                + ", paquete=" + paquete.getId()
                + ", prioritaria=" + (esPrioritaria ? "SI" : "NO")
                + ", prioridad=" + paquete.getPrioridad()
                + ", llegada=#" + ordenLlegada + "]";
    }
}
