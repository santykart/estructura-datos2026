package servicios;

import estructuras.Comparador;
import modelo.Paquete;
import modelo.SolicitudEnvio;

/**
 * Comparadores usados por el sistema. Están juntos para que el criterio de
 * orden de cada estructura sea fácil de encontrar y explicar.
 */
public final class ComparadoresPaquete {

    private ComparadoresPaquete() {
        // Clase utilitaria: no se instancia
    }

    /** Por peso, de menor a mayor. */
    public static final Comparador<Paquete> POR_PESO =
            (a, b) -> Double.compare(a.getPeso(), b.getPeso());

    /** Por prioridad: ALTA primero, luego MEDIA y al final BAJA. */
    public static final Comparador<Paquete> POR_PRIORIDAD =
            (a, b) -> Integer.compare(a.getPrioridad().getNivel(), b.getPrioridad().getNivel());

    /** Por id, en orden alfabético. */
    public static final Comparador<Paquete> POR_ID =
            (a, b) -> a.getId().compareTo(b.getId());

    /**
     * Criterio del árbol binario de búsqueda: prioridad, luego peso y, si
     * empatan, id. Como el id es único, nunca hay dos paquetes "iguales" y el
     * recorrido inorden queda clasificado de forma única.
     */
    public static final Comparador<Paquete> CLASIFICACION = (a, b) -> {
        int resultado = POR_PRIORIDAD.comparar(a, b);
        if (resultado == 0) {
            resultado = POR_PESO.comparar(a, b);
        }
        if (resultado == 0) {
            resultado = POR_ID.comparar(a, b);
        }
        return resultado;
    };

    /**
     * Criterio de la cola de prioridad de envíos urgentes:
     * ALTA > MEDIA > BAJA y, en empate, el que llegó primero (menor ordenLlegada).
     */
    public static final Comparador<SolicitudEnvio> SOLICITUDES_URGENTES = (a, b) -> {
        int resultado = POR_PRIORIDAD.comparar(a.getPaquete(), b.getPaquete());
        if (resultado == 0) {
            resultado = Long.compare(a.getOrdenLlegada(), b.getOrdenLlegada());
        }
        return resultado;
    };

    /** Devuelve el comparador correspondiente a un criterio. */
    public static Comparador<Paquete> segun(CriterioOrden criterio) {
        if (criterio == null) {
            throw new IllegalArgumentException("Debe indicar el criterio de ordenamiento.");
        }
        switch (criterio) {
            case PESO:
                return POR_PESO;
            case PRIORIDAD:
                return POR_PRIORIDAD;
            default:
                return POR_ID;
        }
    }
}
