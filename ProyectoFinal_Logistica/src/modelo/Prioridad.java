package modelo;

/**
 * Nivel de prioridad de un paquete.
 * El valor numérico sirve para comparar: menor número = mayor prioridad.
 */
public enum Prioridad {
    ALTA(1),
    MEDIA(2),
    BAJA(3);

    private final int nivel;

    Prioridad(int nivel) {
        this.nivel = nivel;
    }

    public int getNivel() {
        return nivel;
    }
}
