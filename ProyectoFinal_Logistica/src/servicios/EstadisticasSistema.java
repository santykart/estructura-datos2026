package servicios;

/**
 * Fotografía de las estadísticas del sistema en un momento dado.
 * Solo SistemaLogistica (mismo paquete) puede llenarla; desde fuera es de solo lectura.
 */
public final class EstadisticasSistema {

    // Paquetes
    private int totalPaquetes;
    private int pendientes;
    private int enTransito;
    private int entregados;
    private int cancelados;
    private int prioridadAlta;
    private int prioridadMedia;
    private int prioridadBaja;

    // Solicitudes
    private int solicitudesNormalesPendientes;
    private int solicitudesUrgentesPendientes;
    private int enviosNormalesProcesados;
    private int enviosUrgentesProcesados;

    // Red de distribución
    private int totalCentros;
    private int totalRutas;
    private double distanciaTotal;
    private double distanciaPromedio;
    private double rutaMasCorta;
    private double rutaMasLarga;

    EstadisticasSistema() {
    }

    // ---------- Setters de paquete (solo para SistemaLogistica) ----------

    void setTotalPaquetes(int v) { totalPaquetes = v; }
    void setPendientes(int v) { pendientes = v; }
    void setEnTransito(int v) { enTransito = v; }
    void setEntregados(int v) { entregados = v; }
    void setCancelados(int v) { cancelados = v; }
    void setPrioridadAlta(int v) { prioridadAlta = v; }
    void setPrioridadMedia(int v) { prioridadMedia = v; }
    void setPrioridadBaja(int v) { prioridadBaja = v; }
    void setSolicitudesNormalesPendientes(int v) { solicitudesNormalesPendientes = v; }
    void setSolicitudesUrgentesPendientes(int v) { solicitudesUrgentesPendientes = v; }
    void setEnviosNormalesProcesados(int v) { enviosNormalesProcesados = v; }
    void setEnviosUrgentesProcesados(int v) { enviosUrgentesProcesados = v; }
    void setTotalCentros(int v) { totalCentros = v; }
    void setTotalRutas(int v) { totalRutas = v; }
    void setDistanciaTotal(double v) { distanciaTotal = v; }
    void setDistanciaPromedio(double v) { distanciaPromedio = v; }
    void setRutaMasCorta(double v) { rutaMasCorta = v; }
    void setRutaMasLarga(double v) { rutaMasLarga = v; }

    // ---------- Getters públicos ----------

    public int getTotalPaquetes() { return totalPaquetes; }
    public int getPendientes() { return pendientes; }
    public int getEnTransito() { return enTransito; }
    public int getEntregados() { return entregados; }
    public int getCancelados() { return cancelados; }
    public int getPrioridadAlta() { return prioridadAlta; }
    public int getPrioridadMedia() { return prioridadMedia; }
    public int getPrioridadBaja() { return prioridadBaja; }
    public int getSolicitudesNormalesPendientes() { return solicitudesNormalesPendientes; }
    public int getSolicitudesUrgentesPendientes() { return solicitudesUrgentesPendientes; }
    public int getEnviosNormalesProcesados() { return enviosNormalesProcesados; }
    public int getEnviosUrgentesProcesados() { return enviosUrgentesProcesados; }
    public int getTotalCentros() { return totalCentros; }
    public int getTotalRutas() { return totalRutas; }
    public double getDistanciaTotal() { return distanciaTotal; }
    public double getDistanciaPromedio() { return distanciaPromedio; }
    /** 0 si no hay rutas registradas. */
    public double getRutaMasCorta() { return rutaMasCorta; }
    /** 0 si no hay rutas registradas. */
    public double getRutaMasLarga() { return rutaMasLarga; }

    @Override
    public String toString() {
        String n = System.lineSeparator();
        return "=== PAQUETES ===" + n
                + "Total: " + totalPaquetes + n
                + "  Pendientes: " + pendientes + " | En tránsito: " + enTransito
                + " | Entregados: " + entregados + " | Cancelados: " + cancelados + n
                + "  Prioridad ALTA (urgentes): " + prioridadAlta
                + " | MEDIA: " + prioridadMedia + " | BAJA: " + prioridadBaja + n
                + "=== SOLICITUDES ===" + n
                + "  En espera -> normales: " + solicitudesNormalesPendientes
                + " | urgentes: " + solicitudesUrgentesPendientes + n
                + "  Procesadas -> normales: " + enviosNormalesProcesados
                + " | urgentes: " + enviosUrgentesProcesados + n
                + "=== RED DE DISTRIBUCIÓN ===" + n
                + "  Centros: " + totalCentros + " | Rutas: " + totalRutas + n
                + "  Distancia total: " + String.format("%.2f", distanciaTotal) + " km"
                + " | Promedio: " + String.format("%.2f", distanciaPromedio) + " km" + n
                + "  Ruta más corta: " + String.format("%.2f", rutaMasCorta) + " km"
                + " | Ruta más larga: " + String.format("%.2f", rutaMasLarga) + " km";
    }
}
