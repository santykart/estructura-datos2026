package persistencia;

import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.NoSuchFileException;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;

import modelo.EstadoEnvio;
import modelo.Paquete;
import modelo.Prioridad;
import modelo.SolicitudEnvio;
import servicios.SistemaLogistica;

/**
 * Guarda y carga el estado completo del sistema en archivos de texto plano
 * (formato CSV separado por ';', codificación UTF-8) dentro de una carpeta:
 *
 *   paquetes.csv                  id;remitente;destinatario;origen;destino;peso;prioridad;estado
 *   centros.csv                   id;nombre;ciudad
 *   rutas.csv                     origen;destino;distancia
 *   solicitudes_normales.csv      idSolicitud;idPaquete;ordenLlegada   (en orden de atención)
 *   solicitudes_prioritarias.csv  idSolicitud;idPaquete;ordenLlegada   (en orden de atención)
 *   sistema.csv                   clave;valor  (contadores del sistema)
 *
 * La primera línea de cada archivo es un encabezado que se valida al cargar.
 * Si un texto contiene ';', '\' o saltos de línea, se escapan con '\'.
 *
 * GUARDAR: primero se escriben archivos temporales (.tmp) y solo si todos se
 * escribieron bien reemplazan a los anteriores; así un error no deja la
 * información a medias.
 *
 * CARGAR: se construye un SistemaLogistica NUEVO. Si cualquier línea está
 * dañada se lanza PersistenciaException y el sistema actual no se toca.
 *
 * El historial de deshacer no se guarda: pertenece a la sesión de trabajo.
 */
public class PersistenciaArchivos {

    public static final String CARPETA_POR_DEFECTO = "datos";

    private static final char SEPARADOR = ';';
    private static final char ESCAPE = '\\';

    private static final String ARCHIVO_PAQUETES = "paquetes.csv";
    private static final String ARCHIVO_CENTROS = "centros.csv";
    private static final String ARCHIVO_RUTAS = "rutas.csv";
    private static final String ARCHIVO_NORMALES = "solicitudes_normales.csv";
    private static final String ARCHIVO_PRIORITARIAS = "solicitudes_prioritarias.csv";
    private static final String ARCHIVO_SISTEMA = "sistema.csv";

    private static final String ENC_PAQUETES = "id;remitente;destinatario;origen;destino;peso;prioridad;estado";
    private static final String ENC_CENTROS = "id;nombre;ciudad";
    private static final String ENC_RUTAS = "origen;destino;distancia";
    private static final String ENC_SOLICITUDES = "idSolicitud;idPaquete;ordenLlegada";
    private static final String ENC_SISTEMA = "clave;valor";

    private static final String[] TODOS_LOS_ARCHIVOS = {
        ARCHIVO_PAQUETES, ARCHIVO_CENTROS, ARCHIVO_RUTAS,
        ARCHIVO_NORMALES, ARCHIVO_PRIORITARIAS, ARCHIVO_SISTEMA
    };

    private final Path carpeta;

    public PersistenciaArchivos() {
        this(CARPETA_POR_DEFECTO);
    }

    public PersistenciaArchivos(String carpeta) {
        if (carpeta == null || carpeta.trim().isEmpty()) {
            throw new IllegalArgumentException("La carpeta de datos no puede estar vacía.");
        }
        this.carpeta = Paths.get(carpeta.trim());
    }

    /** Ruta absoluta de la carpeta de datos (para mostrarla al usuario). */
    public String getRutaCarpeta() {
        return carpeta.toAbsolutePath().toString();
    }

    /** Indica si ya existe un guardado completo. */
    public boolean existenDatosGuardados() {
        for (String archivo : TODOS_LOS_ARCHIVOS) {
            if (!Files.isRegularFile(carpeta.resolve(archivo))) {
                return false;
            }
        }
        return true;
    }

    // =====================================================================
    // GUARDAR
    // =====================================================================

    public void guardar(SistemaLogistica sistema) throws PersistenciaException {
        if (sistema == null) {
            throw new IllegalArgumentException("No hay sistema que guardar.");
        }

        // 1) Generar el contenido de cada archivo en memoria
        String[] contenidos = {
            contenidoPaquetes(sistema),
            contenidoCentros(sistema),
            contenidoRutas(sistema),
            contenidoSolicitudes(sistema.listarSolicitudesNormales().aArreglo(SolicitudEnvio[]::new)),
            contenidoSolicitudes(sistema.listarSolicitudesUrgentes().aArreglo(SolicitudEnvio[]::new)),
            contenidoSistema(sistema)
        };

        try {
            Files.createDirectories(carpeta);

            // 2) Escribir todos los temporales
            for (int i = 0; i < TODOS_LOS_ARCHIVOS.length; i++) {
                Path temporal = carpeta.resolve(TODOS_LOS_ARCHIVOS[i] + ".tmp");
                try (BufferedWriter escritor = Files.newBufferedWriter(temporal, StandardCharsets.UTF_8)) {
                    escritor.write(contenidos[i]);
                }
            }
            // 3) Reemplazar los archivos definitivos
            for (String archivo : TODOS_LOS_ARCHIVOS) {
                Files.move(carpeta.resolve(archivo + ".tmp"), carpeta.resolve(archivo),
                        StandardCopyOption.REPLACE_EXISTING);
            }
        } catch (IOException e) {
            borrarTemporales();
            throw new PersistenciaException("No se pudo guardar en '" + getRutaCarpeta() + "': "
                    + e.getMessage(), e);
        }
    }

    private String contenidoPaquetes(SistemaLogistica sistema) {
        StringBuilder sb = new StringBuilder(ENC_PAQUETES).append('\n');
        sistema.listarPaquetes().recorrer(p -> sb.append(unirCampos(
                p.getId(), p.getRemitente(), p.getDestinatario(), p.getOrigen(), p.getDestino(),
                Double.toString(p.getPeso()), p.getPrioridad().name(), p.getEstado().name()))
                .append('\n'));
        return sb.toString();
    }

    private String contenidoCentros(SistemaLogistica sistema) {
        StringBuilder sb = new StringBuilder(ENC_CENTROS).append('\n');
        sistema.listarCentros().recorrer(c -> sb.append(unirCampos(
                c.getId(), c.getNombre(), c.getCiudad())).append('\n'));
        return sb.toString();
    }

    private String contenidoRutas(SistemaLogistica sistema) {
        StringBuilder sb = new StringBuilder(ENC_RUTAS).append('\n');
        sistema.listarRutas().recorrer(r -> sb.append(unirCampos(
                r.getIdOrigen(), r.getIdDestino(), Double.toString(r.getDistancia()))).append('\n'));
        return sb.toString();
    }

    private String contenidoSolicitudes(SolicitudEnvio[] solicitudes) {
        StringBuilder sb = new StringBuilder(ENC_SOLICITUDES).append('\n');
        for (SolicitudEnvio s : solicitudes) {
            sb.append(unirCampos(s.getIdSolicitud(), s.getPaquete().getId(),
                    Long.toString(s.getOrdenLlegada()))).append('\n');
        }
        return sb.toString();
    }

    private String contenidoSistema(SistemaLogistica sistema) {
        return ENC_SISTEMA + '\n'
                + "contadorSolicitudes;" + sistema.getContadorSolicitudes() + '\n'
                + "contadorLlegada;" + sistema.getContadorLlegada() + '\n'
                + "enviosNormalesProcesados;" + sistema.obtenerEstadisticas().getEnviosNormalesProcesados() + '\n'
                + "enviosUrgentesProcesados;" + sistema.obtenerEstadisticas().getEnviosUrgentesProcesados() + '\n';
    }

    private void borrarTemporales() {
        for (String archivo : TODOS_LOS_ARCHIVOS) {
            try {
                Files.deleteIfExists(carpeta.resolve(archivo + ".tmp"));
            } catch (IOException ignorada) {
                // Si no se puede borrar un temporal no se pierde información
            }
        }
    }

    // =====================================================================
    // CARGAR
    // =====================================================================

    /**
     * Lee todos los archivos y construye un sistema nuevo con esos datos.
     * El orden importa: primero paquetes y centros, luego lo que depende de
     * ellos (rutas y solicitudes) y al final los contadores.
     */
    public SistemaLogistica cargar() throws PersistenciaException {
        if (!Files.isDirectory(carpeta)) {
            throw new PersistenciaException("No hay datos guardados: no existe la carpeta '"
                    + getRutaCarpeta() + "'.");
        }
        SistemaLogistica sistema = new SistemaLogistica();
        cargarPaquetes(sistema);
        cargarCentros(sistema);
        cargarRutas(sistema);
        cargarSolicitudes(sistema, ARCHIVO_NORMALES, false);
        cargarSolicitudes(sistema, ARCHIVO_PRIORITARIAS, true);
        cargarContadores(sistema);
        return sistema;
    }

    private void cargarPaquetes(SistemaLogistica sistema) throws PersistenciaException {
        String[] lineas = leerLineas(ARCHIVO_PAQUETES, ENC_PAQUETES);
        for (int i = 0; i < lineas.length; i++) {
            if (lineas[i] == null) {
                continue;                                     // línea vacía
            }
            int numero = i + 2;                               // +1 por base 0, +1 por encabezado
            String[] c = dividirCampos(lineas[i], 8, ARCHIVO_PAQUETES, numero);
            try {
                Paquete paquete = new Paquete(c[0], c[1], c[2], c[3], c[4],
                        leerDouble(c[5], "peso"),
                        leerPrioridad(c[6]),
                        leerEstado(c[7]));
                sistema.restaurarPaquete(paquete);
            } catch (IllegalArgumentException | IllegalStateException e) {
                throw errorEnLinea(ARCHIVO_PAQUETES, numero, e.getMessage());
            }
        }
    }

    private void cargarCentros(SistemaLogistica sistema) throws PersistenciaException {
        String[] lineas = leerLineas(ARCHIVO_CENTROS, ENC_CENTROS);
        for (int i = 0; i < lineas.length; i++) {
            if (lineas[i] == null) {
                continue;
            }
            int numero = i + 2;
            String[] c = dividirCampos(lineas[i], 3, ARCHIVO_CENTROS, numero);
            try {
                sistema.registrarCentro(c[0], c[1], c[2]);
            } catch (IllegalArgumentException | IllegalStateException e) {
                throw errorEnLinea(ARCHIVO_CENTROS, numero, e.getMessage());
            }
        }
    }

    private void cargarRutas(SistemaLogistica sistema) throws PersistenciaException {
        String[] lineas = leerLineas(ARCHIVO_RUTAS, ENC_RUTAS);
        for (int i = 0; i < lineas.length; i++) {
            if (lineas[i] == null) {
                continue;
            }
            int numero = i + 2;
            String[] c = dividirCampos(lineas[i], 3, ARCHIVO_RUTAS, numero);
            try {
                sistema.registrarRuta(c[0], c[1], leerDouble(c[2], "distancia"));
            } catch (IllegalArgumentException | IllegalStateException e) {
                throw errorEnLinea(ARCHIVO_RUTAS, numero, e.getMessage());
            }
        }
    }

    private void cargarSolicitudes(SistemaLogistica sistema, String archivo, boolean urgentes)
            throws PersistenciaException {
        String[] lineas = leerLineas(archivo, ENC_SOLICITUDES);
        for (int i = 0; i < lineas.length; i++) {
            if (lineas[i] == null) {
                continue;
            }
            int numero = i + 2;
            String[] c = dividirCampos(lineas[i], 3, archivo, numero);
            try {
                sistema.restaurarSolicitud(c[0], c[1], urgentes, leerLong(c[2], "ordenLlegada"));
            } catch (IllegalArgumentException | IllegalStateException e) {
                throw errorEnLinea(archivo, numero, e.getMessage());
            }
        }
    }

    private void cargarContadores(SistemaLogistica sistema) throws PersistenciaException {
        String[] lineas = leerLineas(ARCHIVO_SISTEMA, ENC_SISTEMA);
        long contadorSolicitudes = -1, contadorLlegada = -1, normales = -1, urgentes = -1;

        for (int i = 0; i < lineas.length; i++) {
            if (lineas[i] == null) {
                continue;
            }
            int numero = i + 2;
            String[] c = dividirCampos(lineas[i], 2, ARCHIVO_SISTEMA, numero);
            try {
                long valor = leerLong(c[1], c[0]);
                switch (c[0]) {
                    case "contadorSolicitudes":      contadorSolicitudes = valor; break;
                    case "contadorLlegada":          contadorLlegada = valor; break;
                    case "enviosNormalesProcesados": normales = valor; break;
                    case "enviosUrgentesProcesados": urgentes = valor; break;
                    default:
                        throw new IllegalArgumentException("clave desconocida '" + c[0] + "'");
                }
            } catch (IllegalArgumentException e) {
                throw errorEnLinea(ARCHIVO_SISTEMA, numero, e.getMessage());
            }
        }
        if (contadorSolicitudes < 0 || contadorLlegada < 0 || normales < 0 || urgentes < 0) {
            throw new PersistenciaException("Archivo '" + ARCHIVO_SISTEMA
                    + "' incompleto o con valores negativos.");
        }
        if (contadorSolicitudes > Integer.MAX_VALUE || normales > Integer.MAX_VALUE
                || urgentes > Integer.MAX_VALUE) {
            throw new PersistenciaException("Archivo '" + ARCHIVO_SISTEMA + "': contador demasiado grande.");
        }
        sistema.restaurarContadores((int) contadorSolicitudes, contadorLlegada, (int) normales, (int) urgentes);
    }

    // =====================================================================
    // LECTURA DE ARCHIVOS Y FORMATO
    // =====================================================================

    /**
     * Lee un archivo completo, valida su encabezado y devuelve las líneas de
     * datos en un arreglo (las líneas en blanco quedan como null).
     * Se usa un arreglo que crece al doble cuando se llena, sin colecciones.
     */
    private String[] leerLineas(String archivo, String encabezadoEsperado) throws PersistenciaException {
        Path ruta = carpeta.resolve(archivo);
        try (BufferedReader lector = Files.newBufferedReader(ruta, StandardCharsets.UTF_8)) {
            String encabezado = lector.readLine();
            if (encabezado != null && !encabezado.isEmpty() && encabezado.charAt(0) == '﻿') {
                encabezado = encabezado.substring(1);   // marca BOM de algunos editores
            }
            if (encabezado == null || !encabezado.trim().equals(encabezadoEsperado)) {
                throw new PersistenciaException("Archivo '" + archivo + "' dañado: se esperaba el encabezado '"
                        + encabezadoEsperado + "'.");
            }

            String[] lineas = new String[16];
            int cantidad = 0;
            String linea;
            while ((linea = lector.readLine()) != null) {
                if (cantidad == lineas.length) {
                    String[] mayor = new String[lineas.length * 2];
                    for (int i = 0; i < lineas.length; i++) {
                        mayor[i] = lineas[i];
                    }
                    lineas = mayor;
                }
                lineas[cantidad++] = linea.trim().isEmpty() ? null : linea;
            }

            String[] resultado = new String[cantidad];
            for (int i = 0; i < cantidad; i++) {
                resultado[i] = lineas[i];
            }
            return resultado;
        } catch (NoSuchFileException e) {
            throw new PersistenciaException("Falta el archivo '" + archivo + "' en '" + getRutaCarpeta() + "'.", e);
        } catch (IOException e) {
            throw new PersistenciaException("No se pudo leer '" + archivo + "': " + e.getMessage(), e);
        }
    }

    /** Une los campos con ';' escapando los caracteres especiales. */
    private static String unirCampos(String... campos) {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < campos.length; i++) {
            if (i > 0) {
                sb.append(SEPARADOR);
            }
            String campo = campos[i];
            for (int j = 0; j < campo.length(); j++) {
                char ch = campo.charAt(j);
                if (ch == SEPARADOR || ch == ESCAPE) {
                    sb.append(ESCAPE).append(ch);
                } else if (ch == '\n') {
                    sb.append(ESCAPE).append('n');
                } else if (ch == '\r') {
                    sb.append(ESCAPE).append('r');
                } else {
                    sb.append(ch);
                }
            }
        }
        return sb.toString();
    }

    /**
     * Separa una línea en exactamente 'esperados' campos, interpretando los
     * escapes. Lanza PersistenciaException si sobran o faltan campos.
     */
    private static String[] dividirCampos(String linea, int esperados, String archivo, int numero)
            throws PersistenciaException {
        String[] campos = new String[esperados];
        int indice = 0;
        StringBuilder actual = new StringBuilder();

        for (int i = 0; i < linea.length(); i++) {
            char ch = linea.charAt(i);
            if (ch == ESCAPE) {
                if (i + 1 >= linea.length()) {
                    throw errorEnLinea(archivo, numero, "carácter de escape '\\' al final de la línea");
                }
                char siguiente = linea.charAt(++i);
                actual.append(siguiente == 'n' ? '\n' : siguiente == 'r' ? '\r' : siguiente);
            } else if (ch == SEPARADOR) {
                if (indice >= esperados - 1) {
                    throw errorEnLinea(archivo, numero, "hay más de " + esperados + " campos");
                }
                campos[indice++] = actual.toString();
                actual.setLength(0);
            } else {
                actual.append(ch);
            }
        }
        campos[indice++] = actual.toString();

        if (indice != esperados) {
            throw errorEnLinea(archivo, numero, "se esperaban " + esperados + " campos y hay " + indice);
        }
        return campos;
    }

    private static double leerDouble(String texto, String campo) {
        try {
            return Double.parseDouble(texto.trim());
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException("'" + texto + "' no es un número válido para " + campo);
        }
    }

    private static long leerLong(String texto, String campo) {
        try {
            return Long.parseLong(texto.trim());
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException("'" + texto + "' no es un entero válido para " + campo);
        }
    }

    private static Prioridad leerPrioridad(String texto) {
        try {
            return Prioridad.valueOf(texto.trim().toUpperCase());
        } catch (IllegalArgumentException e) {
            throw new IllegalArgumentException("prioridad inválida '" + texto + "'");
        }
    }

    private static EstadoEnvio leerEstado(String texto) {
        try {
            return EstadoEnvio.valueOf(texto.trim().toUpperCase());
        } catch (IllegalArgumentException e) {
            throw new IllegalArgumentException("estado inválido '" + texto + "'");
        }
    }

    private static PersistenciaException errorEnLinea(String archivo, int numero, String detalle) {
        String punto = detalle.endsWith(".") ? "" : ".";
        return new PersistenciaException("Archivo '" + archivo + "', línea " + numero + ": " + detalle + punto);
    }
}
