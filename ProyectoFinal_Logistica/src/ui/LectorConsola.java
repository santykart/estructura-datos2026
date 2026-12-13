package ui;

import java.util.Scanner;

import modelo.EstadoEnvio;
import modelo.Prioridad;

/**
 * Lectura VALIDADA de datos desde la consola.
 * Cada método vuelve a preguntar hasta recibir un valor correcto, así que un
 * número mal escrito o una opción fuera de rango nunca cierran el programa.
 *
 * Todas las lecturas pasan por leerLinea(): si la entrada se termina (por
 * ejemplo, Ctrl+Z / Ctrl+D) se lanza EntradaTerminadaException para que el
 * menú pueda cerrar de forma ordenada.
 */
public class LectorConsola {

    /** Se lanza cuando ya no hay más entrada que leer. */
    public static class EntradaTerminadaException extends RuntimeException {
        private static final long serialVersionUID = 1L;

        public EntradaTerminadaException() {
            super("Se terminó la entrada de datos.");
        }
    }

    private final Scanner scanner;

    public LectorConsola(Scanner scanner) {
        if (scanner == null) {
            throw new IllegalArgumentException("El scanner no puede ser nulo.");
        }
        this.scanner = scanner;
    }

    /** Lee una línea completa (puede estar vacía), sin espacios en los extremos. */
    public String leerLinea(String mensaje) {
        System.out.print(mensaje);
        if (!scanner.hasNextLine()) {
            System.out.println();
            throw new EntradaTerminadaException();
        }
        return scanner.nextLine().trim();
    }

    /** Lee un texto obligatorio (no vacío). */
    public String leerTexto(String mensaje) {
        while (true) {
            String texto = leerLinea(mensaje);
            if (!texto.isEmpty()) {
                return texto;
            }
            System.out.println("  ! Este dato es obligatorio, no puede quedar vacío.");
        }
    }

    /** Lee un texto opcional: si se deja vacío devuelve null (sin cambios). */
    public String leerTextoOpcional(String mensaje) {
        String texto = leerLinea(mensaje);
        return texto.isEmpty() ? null : texto;
    }

    /** Lee un entero dentro del rango [min, max]. */
    public int leerEntero(String mensaje, int min, int max) {
        while (true) {
            String texto = leerLinea(mensaje);
            try {
                int valor = Integer.parseInt(texto);
                if (valor >= min && valor <= max) {
                    return valor;
                }
                System.out.println("  ! Debe ser un número entre " + min + " y " + max + ".");
            } catch (NumberFormatException e) {
                System.out.println("  ! '" + texto + "' no es un número entero válido.");
            }
        }
    }

    /** Lee un número decimal mayor a 0 (acepta coma o punto decimal). */
    public double leerDecimalPositivo(String mensaje) {
        while (true) {
            Double valor = convertirDecimalPositivo(leerLinea(mensaje));
            if (valor != null) {
                return valor;
            }
        }
    }

    /** Igual que leerDecimalPositivo, pero si se deja vacío devuelve null (sin cambios). */
    public Double leerDecimalPositivoOpcional(String mensaje) {
        while (true) {
            String texto = leerLinea(mensaje);
            if (texto.isEmpty()) {
                return null;
            }
            Double valor = convertirDecimalPositivo(texto);
            if (valor != null) {
                return valor;
            }
        }
    }

    private Double convertirDecimalPositivo(String texto) {
        try {
            double valor = Double.parseDouble(texto.replace(',', '.'));
            if (Double.isNaN(valor) || Double.isInfinite(valor) || valor <= 0) {
                System.out.println("  ! Debe ser un número mayor a 0.");
                return null;
            }
            return valor;
        } catch (NumberFormatException e) {
            System.out.println("  ! '" + texto + "' no es un número válido (ejemplo: 2.5).");
            return null;
        }
    }

    /** Pide una prioridad. */
    public Prioridad leerPrioridad(String mensaje) {
        System.out.println(mensaje);
        System.out.println("   1) ALTA   2) MEDIA   3) BAJA");
        int opcion = leerEntero("   Opción: ", 1, 3);
        return Prioridad.values()[opcion - 1];
    }

    /** Pide una prioridad o 0 para dejarla igual (devuelve null). */
    public Prioridad leerPrioridadOpcional(String mensaje) {
        System.out.println(mensaje);
        System.out.println("   0) Sin cambio   1) ALTA   2) MEDIA   3) BAJA");
        int opcion = leerEntero("   Opción: ", 0, 3);
        return (opcion == 0) ? null : Prioridad.values()[opcion - 1];
    }

    /** Pide un estado de envío. */
    public EstadoEnvio leerEstado(String mensaje) {
        System.out.println(mensaje);
        EstadoEnvio[] estados = EstadoEnvio.values();
        StringBuilder sb = new StringBuilder("  ");
        for (int i = 0; i < estados.length; i++) {
            sb.append(" ").append(i + 1).append(") ").append(estados[i]);
        }
        System.out.println(sb);
        int opcion = leerEntero("   Opción: ", 1, estados.length);
        return estados[opcion - 1];
    }

    /** Pregunta sí/no; acepta s, si, sí, n, no (sin importar mayúsculas). */
    public boolean confirmar(String mensaje) {
        while (true) {
            String texto = leerLinea(mensaje + " (s/n): ").toLowerCase();
            if (texto.equals("s") || texto.equals("si") || texto.equals("sí")) {
                return true;
            }
            if (texto.equals("n") || texto.equals("no")) {
                return false;
            }
            System.out.println("  ! Responda 's' o 'n'.");
        }
    }
}
