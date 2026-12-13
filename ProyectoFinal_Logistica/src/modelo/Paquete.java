package modelo;

/**
 * Representa un paquete dentro del sistema de logística.
 * El id es único e inmutable: no tiene setter para evitar inconsistencias
 * en las estructuras que lo usan como clave (tabla hash, árbol).
 */
public final class Paquete {

    private final String id;
    private String remitente;
    private String destinatario;
    private String origen;
    private String destino;
    private double peso;
    private Prioridad prioridad;
    private EstadoEnvio estado;

    /**
     * Crea un paquete nuevo con estado PENDIENTE.
     */
    public Paquete(String id, String remitente, String destinatario,
                   String origen, String destino, double peso, Prioridad prioridad) {
        this(id, remitente, destinatario, origen, destino, peso, prioridad, EstadoEnvio.PENDIENTE);
    }

    /**
     * Crea un paquete indicando todos sus datos (útil al cargar desde archivo).
     */
    public Paquete(String id, String remitente, String destinatario,
                   String origen, String destino, double peso,
                   Prioridad prioridad, EstadoEnvio estado) {
        this.id = validarTexto(id, "id");
        setRemitente(remitente);
        setDestinatario(destinatario);
        setOrigen(origen);
        setDestino(destino);
        setPeso(peso);
        setPrioridad(prioridad);
        setEstado(estado);
    }

    /**
     * Devuelve una copia independiente del paquete.
     * Se usa en el historial para guardar el estado anterior.
     */
    public Paquete copiar() {
        return new Paquete(id, remitente, destinatario, origen, destino, peso, prioridad, estado);
    }

    // ---------- Getters ----------

    public String getId() {
        return id;
    }

    public String getRemitente() {
        return remitente;
    }

    public String getDestinatario() {
        return destinatario;
    }

    public String getOrigen() {
        return origen;
    }

    public String getDestino() {
        return destino;
    }

    public double getPeso() {
        return peso;
    }

    public Prioridad getPrioridad() {
        return prioridad;
    }

    public EstadoEnvio getEstado() {
        return estado;
    }

    // ---------- Setters con validación ----------

    public void setRemitente(String remitente) {
        this.remitente = validarTexto(remitente, "remitente");
    }

    public void setDestinatario(String destinatario) {
        this.destinatario = validarTexto(destinatario, "destinatario");
    }

    public void setOrigen(String origen) {
        this.origen = validarTexto(origen, "origen");
    }

    public void setDestino(String destino) {
        this.destino = validarTexto(destino, "destino");
    }

    public void setPeso(double peso) {
        if (Double.isNaN(peso) || Double.isInfinite(peso) || peso <= 0) {
            throw new IllegalArgumentException("El peso debe ser un número mayor a 0.");
        }
        this.peso = peso;
    }

    public void setPrioridad(Prioridad prioridad) {
        if (prioridad == null) {
            throw new IllegalArgumentException("La prioridad no puede ser nula.");
        }
        this.prioridad = prioridad;
    }

    public void setEstado(EstadoEnvio estado) {
        if (estado == null) {
            throw new IllegalArgumentException("El estado no puede ser nulo.");
        }
        this.estado = estado;
    }

    // ---------- Utilidades ----------

    private static String validarTexto(String valor, String campo) {
        if (valor == null || valor.trim().isEmpty()) {
            throw new IllegalArgumentException("El campo '" + campo + "' no puede estar vacío.");
        }
        return valor.trim();
    }

    /** Dos paquetes son iguales si tienen el mismo id. */
    @Override
    public boolean equals(Object otro) {
        if (this == otro) {
            return true;
        }
        if (!(otro instanceof Paquete)) {
            return false;
        }
        return id.equals(((Paquete) otro).id);
    }

    @Override
    public int hashCode() {
        return id.hashCode();
    }

    @Override
    public String toString() {
        return "Paquete[id=" + id
                + ", remitente=" + remitente
                + ", destinatario=" + destinatario
                + ", origen=" + origen
                + ", destino=" + destino
                + ", peso=" + String.format("%.2f", peso) + " kg"
                + ", prioridad=" + prioridad
                + ", estado=" + estado + "]";
    }
}
