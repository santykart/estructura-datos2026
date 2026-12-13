package modelo;

/**
 * Centro de distribución: será un vértice del grafo ponderado.
 * El id es único e inmutable.
 */
public final class CentroDistribucion {

    private final String id;
    private String nombre;
    private String ciudad;

    public CentroDistribucion(String id, String nombre, String ciudad) {
        this.id = validarTexto(id, "id");
        setNombre(nombre);
        setCiudad(ciudad);
    }

    public String getId() {
        return id;
    }

    public String getNombre() {
        return nombre;
    }

    public String getCiudad() {
        return ciudad;
    }

    public void setNombre(String nombre) {
        this.nombre = validarTexto(nombre, "nombre");
    }

    public void setCiudad(String ciudad) {
        this.ciudad = validarTexto(ciudad, "ciudad");
    }

    private static String validarTexto(String valor, String campo) {
        if (valor == null || valor.trim().isEmpty()) {
            throw new IllegalArgumentException("El campo '" + campo + "' no puede estar vacío.");
        }
        return valor.trim();
    }

    /** Dos centros son iguales si tienen el mismo id. */
    @Override
    public boolean equals(Object otro) {
        if (this == otro) {
            return true;
        }
        if (!(otro instanceof CentroDistribucion)) {
            return false;
        }
        return id.equals(((CentroDistribucion) otro).id);
    }

    @Override
    public int hashCode() {
        return id.hashCode();
    }

    @Override
    public String toString() {
        return "Centro[id=" + id + ", nombre=" + nombre + ", ciudad=" + ciudad + "]";
    }
}
