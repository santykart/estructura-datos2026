package pruebas;

import java.io.IOException;
import java.nio.file.DirectoryStream;
import java.nio.file.Files;
import java.nio.file.Path;

import algoritmos.ResultadoRuta;
import estructuras.ListaDoblementeEnlazada;
import estructuras.TablaHash;
import modelo.CentroDistribucion;
import modelo.EstadoEnvio;
import modelo.Paquete;
import modelo.Prioridad;
import modelo.SolicitudEnvio;
import persistencia.PersistenciaArchivos;
import persistencia.PersistenciaException;
import servicios.AlgoritmoOrden;
import servicios.ComparadoresPaquete;
import servicios.CriterioOrden;
import servicios.EstadisticasSistema;
import servicios.Ruta;
import servicios.SistemaLogistica;

/**
 * 10 casos de prueba documentados y ejecutables.
 *
 * Ejecutar desde la carpeta del proyecto (para que encuentre "datos/"):
 *   java -cp bin pruebas.CasosDePrueba
 * Opcionalmente se puede indicar otra carpeta de datos como argumento.
 *
 * Cada caso:
 *  - Carga los datos desde cero (los casos son independientes entre sí).
 *  - Realiza varias verificaciones; cada una imprime [ok] o [X].
 *  - Si TODAS se cumplen el caso PASÓ; si alguna falla o hay una excepción
 *    inesperada, el caso FALLÓ.
 * Ningún caso modifica los archivos de "datos/": la prueba de guardado usa
 * una carpeta temporal que se borra al terminar.
 */
public class CasosDePrueba {

    private static String carpetaDatos = PersistenciaArchivos.CARPETA_POR_DEFECTO;

    private static int casosPasados = 0;
    private static int casosFallados = 0;
    private static boolean casoActualOk;

    public static void main(String[] args) {
        if (args.length > 0) {
            carpetaDatos = args[0];
        }
        System.out.println("============================================================");
        System.out.println(" CASOS DE PRUEBA - SISTEMA DE LOGÍSTICA");
        System.out.println(" Datos: " + new PersistenciaArchivos(carpetaDatos).getRutaCarpeta());
        System.out.println("============================================================");

        ejecutar(1, "Carga de datos mínimos", CasosDePrueba::caso1CargaDatosMinimos);
        ejecutar(2, "Registro y prevención de ID duplicado", CasosDePrueba::caso2RegistroIdDuplicado);
        ejecutar(3, "Búsqueda por ID con Tabla Hash", CasosDePrueba::caso3BusquedaTablaHash);
        ejecutar(4, "Actualización y deshacer con Pila", CasosDePrueba::caso4ActualizarYDeshacer);
        ejecutar(5, "Cola normal (FIFO)", CasosDePrueba::caso5ColaNormal);
        ejecutar(6, "Cola de prioridad (ALTA > MEDIA > BAJA, empate FIFO)", CasosDePrueba::caso6ColaPrioridad);
        ejecutar(7, "Ruta más corta con Dijkstra", CasosDePrueba::caso7Dijkstra);
        ejecutar(8, "Comparación de algoritmos de ordenamiento", CasosDePrueba::caso8Ordenamientos);
        ejecutar(9, "Recorridos del Árbol Binario de Búsqueda", CasosDePrueba::caso9RecorridosArbol);
        ejecutar(10, "Estadísticas y ciclo guardar/recargar", CasosDePrueba::caso10EstadisticasYPersistencia);

        System.out.println();
        System.out.println("============================================================");
        System.out.println(" RESUMEN: " + casosPasados + " PASARON, " + casosFallados + " FALLARON (de 10)");
        System.out.println(" Resultado: " + (casosFallados == 0 ? "100% de casos aprobados" : "HAY CASOS FALLIDOS"));
        System.out.println("============================================================");
        if (casosFallados > 0) {
            System.exit(1);
        }
    }

    // =====================================================================
    // INFRAESTRUCTURA MÍNIMA DE PRUEBAS (sin librerías externas)
    // =====================================================================

    /** Un caso de prueba: puede lanzar excepciones verificadas (por ejemplo, al cargar). */
    @FunctionalInterface
    private interface Caso {
        void ejecutar() throws Exception;
    }

    private static void ejecutar(int numero, String nombre, Caso caso) {
        System.out.println();
        System.out.println("CASO " + numero + ": " + nombre);
        casoActualOk = true;
        try {
            caso.ejecutar();
        } catch (Exception e) {
            casoActualOk = false;
            System.out.println("   [X] Excepción inesperada: " + e.getClass().getSimpleName() + " - " + e.getMessage());
        }
        if (casoActualOk) {
            casosPasados++;
            System.out.println("   >>> CASO " + numero + ": PASÓ");
        } else {
            casosFallados++;
            System.out.println("   >>> CASO " + numero + ": FALLÓ");
        }
    }

    /** Registra una verificación del caso actual. */
    private static void verificar(boolean condicion, String descripcion) {
        System.out.println("   " + (condicion ? "[ok] " : "[X]  ") + descripcion);
        if (!condicion) {
            casoActualOk = false;
        }
    }

    /** Verifica que la acción lance la excepción esperada. */
    private static void verificarExcepcion(Runnable accion, Class<? extends RuntimeException> esperada,
                                           String descripcion) {
        try {
            accion.run();
            verificar(false, descripcion + " (no se lanzó " + esperada.getSimpleName() + ")");
        } catch (RuntimeException e) {
            verificar(esperada.isInstance(e), descripcion + " -> " + e.getClass().getSimpleName()
                    + ": " + e.getMessage());
        }
    }

    private static void info(String texto) {
        System.out.println("        " + texto);
    }

    private static SistemaLogistica cargarDatos() throws PersistenciaException {
        return new PersistenciaArchivos(carpetaDatos).cargar();
    }

    // =====================================================================
    // CASO 1
    // =====================================================================

    /**
     * Objetivo: los archivos de datos/ cumplen los mínimos del proyecto y son
     * consistentes. Esperado: >=50 paquetes, >=10 centros, >=15 rutas,
     * >=20 solicitudes normales, >=15 prioritarias; todos los origen/destino
     * son centros válidos y hay variedad de estados y prioridades.
     */
    private static void caso1CargaDatosMinimos() throws Exception {
        SistemaLogistica s = cargarDatos();
        int paquetes = s.totalPaquetes();
        int centros = s.listarCentros().size();
        int rutas = s.listarRutas().size();
        int normales = s.listarSolicitudesNormales().size();
        int prioritarias = s.listarSolicitudesUrgentes().size();

        verificar(paquetes >= 50, "Paquetes cargados: " + paquetes + " (mínimo 50)");
        verificar(centros >= 10, "Centros de distribución: " + centros + " (mínimo 10)");
        verificar(rutas >= 15, "Rutas/conexiones: " + rutas + " (mínimo 15)");
        verificar(normales >= 20, "Solicitudes normales: " + normales + " (mínimo 20)");
        verificar(prioritarias >= 15, "Solicitudes prioritarias: " + prioritarias + " (mínimo 15)");

        boolean centrosValidos = true;
        boolean[] estados = new boolean[EstadoEnvio.values().length];
        boolean[] prioridades = new boolean[Prioridad.values().length];
        for (Paquete p : s.listarPaquetes().aArreglo(Paquete[]::new)) {
            if (!s.existeCentro(p.getOrigen()) || !s.existeCentro(p.getDestino())) {
                centrosValidos = false;
            }
            estados[p.getEstado().ordinal()] = true;
            prioridades[p.getPrioridad().ordinal()] = true;
        }
        verificar(centrosValidos, "Todos los paquetes tienen origen y destino en centros registrados");
        verificar(todos(estados), "Hay paquetes en los 4 estados (PENDIENTE, EN_TRANSITO, ENTREGADO, CANCELADO)");
        verificar(todos(prioridades), "Hay paquetes con las 3 prioridades (ALTA, MEDIA, BAJA)");
    }

    // =====================================================================
    // CASO 2
    // =====================================================================

    /**
     * Objetivo: registrar un paquete nuevo y evitar IDs duplicados.
     * Esperado: el nuevo se registra (total + 1); un ID repetido, aun con
     * espacios alrededor, se rechaza con IllegalArgumentException y el total
     * no cambia.
     */
    private static void caso2RegistroIdDuplicado() throws Exception {
        SistemaLogistica s = cargarDatos();
        int antes = s.totalPaquetes();

        Paquete nuevo = s.registrarPaquete("PKG-900", "Prueba Remitente", "Prueba Destinatario",
                "CDMX", "GDL", 3.5, Prioridad.MEDIA);
        verificar(nuevo.getEstado() == EstadoEnvio.PENDIENTE, "Paquete PKG-900 registrado en estado PENDIENTE");
        verificar(s.totalPaquetes() == antes + 1, "Total de paquetes: " + antes + " -> " + s.totalPaquetes());

        verificarExcepcion(() -> s.registrarPaquete("PKG-001", "X", "Y", "CDMX", "GDL", 1, Prioridad.BAJA),
                IllegalArgumentException.class, "Registrar PKG-001 (ya existe) es rechazado");
        verificarExcepcion(() -> s.registrarPaquete("  PKG-900 ", "X", "Y", "CDMX", "GDL", 1, Prioridad.BAJA),
                IllegalArgumentException.class, "Registrar ' PKG-900 ' (con espacios) también es rechazado");
        verificarExcepcion(() -> s.registrarPaquete("PKG-901", "X", "Y", "CDMX", "GDL", -2, Prioridad.BAJA),
                IllegalArgumentException.class, "Registrar con peso negativo es rechazado");
        verificar(s.totalPaquetes() == antes + 1, "Los intentos inválidos no cambiaron el total ("
                + s.totalPaquetes() + ")");
    }

    // =====================================================================
    // CASO 3
    // =====================================================================

    /**
     * Objetivo: buscar paquetes por ID con la Tabla Hash.
     * Esperado: un ID existente devuelve el paquete correcto; uno inexistente
     * devuelve null; TODOS los paquetes de la lista se encuentran por su ID.
     */
    private static void caso3BusquedaTablaHash() throws Exception {
        SistemaLogistica s = cargarDatos();

        Paquete encontrado = s.buscarPaquete("PKG-025");
        verificar(encontrado != null && encontrado.getId().equals("PKG-025"),
                "Buscar PKG-025 (existente): " + encontrado);
        verificar(s.buscarPaquete("PKG-999") == null, "Buscar PKG-999 (inexistente) devuelve null");
        verificar(s.buscarPaquete(" PKG-010 ") != null, "Buscar ' PKG-010 ' ignora los espacios");

        Paquete[] todos = s.listarPaquetes().aArreglo(Paquete[]::new);
        int encontrados = 0;
        long inicio = System.nanoTime();
        for (Paquete p : todos) {
            Paquete h = s.buscarPaquete(p.getId());
            if (h != null && h.toString().equals(p.toString())) {
                encontrados++;
            }
        }
        long micros = (System.nanoTime() - inicio) / 1000;
        verificar(encontrados == todos.length, "Los " + todos.length + " paquetes se encontraron por su ID con "
                + "datos idénticos (" + micros + " µs en total)");
    }

    // =====================================================================
    // CASO 4
    // =====================================================================

    /**
     * Objetivo: actualizar un paquete y deshacer la modificación con la Pila.
     * Esperado: el cambio se aplica y queda en el historial; al deshacer, el
     * paquete vuelve EXACTAMENTE a sus valores previos (también en el árbol)
     * y el historial queda vacío. Además, un paquete con solicitud en espera
     * no se puede modificar.
     */
    private static void caso4ActualizarYDeshacer() throws Exception {
        SistemaLogistica s = cargarDatos();
        String id = "PKG-056";   // PENDIENTE y sin solicitud en espera (ver datos/)
        Paquete original = s.buscarPaquete(id);
        String inordenOriginal = ids(s.recorridoInorden());
        info("Antes:   " + original);

        Prioridad nuevaPrioridad = (original.getPrioridad() == Prioridad.ALTA) ? Prioridad.BAJA : Prioridad.ALTA;
        s.actualizarPaquete(id, null, "Destinatario Modificado", null, null, 99.9, nuevaPrioridad);
        Paquete modificado = s.buscarPaquete(id);
        info("Después: " + modificado);
        verificar(modificado.getPeso() == 99.9 && modificado.getPrioridad() == nuevaPrioridad
                && modificado.getDestinatario().equals("Destinatario Modificado"), "La actualización se aplicó");
        verificar(!ids(s.recorridoInorden()).equals(inordenOriginal),
                "El árbol reubicó al paquete según su nueva prioridad/peso");
        verificar(s.consultarHistorial().size() == 1, "El historial (pila) tiene 1 operación: "
                + s.consultarHistorial().obtenerPrimero());

        s.deshacerUltimaOperacion();
        Paquete restaurado = s.buscarPaquete(id);
        info("Deshecho: " + restaurado);
        verificar(restaurado.toString().equals(original.toString()), "Deshacer restauró todos los valores previos");
        verificar(ids(s.recorridoInorden()).equals(inordenOriginal), "El árbol volvió a su orden original");
        verificar(!s.hayOperacionesParaDeshacer(), "El historial quedó vacío");

        verificarExcepcion(() -> s.actualizarPaquete("PKG-001", "Otro", null, null, null, null, null),
                IllegalStateException.class, "Modificar PKG-001 (con solicitud en espera) es rechazado");
    }

    // =====================================================================
    // CASO 5
    // =====================================================================

    /**
     * Objetivo: la cola normal se atiende en orden de llegada (FIFO).
     * Esperado: el orden de procesamiento es idéntico al orden en que están
     * en la cola, con orden de llegada creciente; cada paquete queda
     * EN_TRANSITO y al vaciarse la cola procesar otra vez es rechazado.
     */
    private static void caso5ColaNormal() throws Exception {
        SistemaLogistica s = cargarDatos();
        SolicitudEnvio[] enCola = s.listarSolicitudesNormales().aArreglo(SolicitudEnvio[]::new);
        info("Primeras en la cola: " + enCola[0].getIdSolicitud() + ", " + enCola[1].getIdSolicitud()
                + ", " + enCola[2].getIdSolicitud() + " ... (" + enCola.length + " en total)");

        boolean mismoOrden = true, llegadaCreciente = true, enTransito = true;
        long llegadaAnterior = -1;
        for (SolicitudEnvio esperada : enCola) {
            SolicitudEnvio procesada = s.procesarSiguienteNormal();
            if (!procesada.getIdSolicitud().equals(esperada.getIdSolicitud())) {
                mismoOrden = false;
            }
            if (procesada.getOrdenLlegada() <= llegadaAnterior) {
                llegadaCreciente = false;
            }
            llegadaAnterior = procesada.getOrdenLlegada();
            if (s.buscarPaquete(procesada.getPaquete().getId()).getEstado() != EstadoEnvio.EN_TRANSITO) {
                enTransito = false;
            }
        }
        verificar(mismoOrden, "Las " + enCola.length + " solicitudes se atendieron en el orden de la cola");
        verificar(llegadaCreciente, "El orden de llegada fue estrictamente creciente (FIFO)");
        verificar(enTransito, "Cada paquete procesado quedó EN_TRANSITO");
        verificar(s.verSiguienteNormal() == null, "La cola normal quedó vacía");
        verificarExcepcion(s::procesarSiguienteNormal, IllegalStateException.class,
                "Procesar con la cola vacía es rechazado");
    }

    // =====================================================================
    // CASO 6
    // =====================================================================

    /**
     * Objetivo: la cola de prioridad atiende ALTA > MEDIA > BAJA y, entre
     * iguales, al que llegó primero.
     * Esperado: la secuencia de prioridades nunca "sube" (no aparece ALTA
     * después de MEDIA, etc.) y dentro de cada prioridad el orden de llegada
     * es creciente. Los datos llegaron mezclados (BAJA, ALTA, MEDIA, ...).
     */
    private static void caso6ColaPrioridad() throws Exception {
        SistemaLogistica s = cargarDatos();
        int total = s.listarSolicitudesUrgentes().size();

        StringBuilder secuencia = new StringBuilder();
        boolean prioridadOk = true, desempateOk = true;
        SolicitudEnvio anterior = null;
        for (int i = 0; i < total; i++) {
            SolicitudEnvio actual = s.procesarSiguienteUrgente();
            secuencia.append(actual.getPaquete().getPrioridad().name().charAt(0))
                     .append(actual.getOrdenLlegada()).append(' ');
            if (anterior != null) {
                int nivelAnterior = anterior.getPaquete().getPrioridad().getNivel();
                int nivelActual = actual.getPaquete().getPrioridad().getNivel();
                if (nivelActual < nivelAnterior) {
                    prioridadOk = false;
                }
                if (nivelActual == nivelAnterior && actual.getOrdenLlegada() <= anterior.getOrdenLlegada()) {
                    desempateOk = false;
                }
            }
            anterior = actual;
        }
        info("Orden de atención (prioridad + nº de llegada): " + secuencia.toString().trim());
        verificar(total >= 15, "Se procesaron " + total + " solicitudes prioritarias");
        verificar(prioridadOk, "Primero todas las ALTA, luego MEDIA y al final BAJA");
        verificar(desempateOk, "En empates de prioridad se respetó el orden de llegada (FIFO)");
        verificar(s.verSiguienteUrgente() == null, "La cola de prioridad quedó vacía");
    }

    // =====================================================================
    // CASO 7
    // =====================================================================

    /**
     * Objetivo: Dijkstra encuentra la ruta más corta.
     * Esperado (con la red de datos/):
     *  - CDMX -> MTY: CDMX, QRO, SLP, MTY = 931 km (3 tramos), más corta que
     *    ir por GDL (540 + 790 = 1330 km).
     *  - CDMX -> GDL: la ruta directa de 540 km es la óptima (1 tramo).
     *  - CDMX -> CUN: CUN no tiene rutas, así que no existe ruta.
     *  - CDMX -> CDMX: distancia 0.
     */
    private static void caso7Dijkstra() throws Exception {
        SistemaLogistica s = cargarDatos();

        ResultadoRuta escalas = s.calcularRutaMasCorta("CDMX", "MTY");
        info(escalas.toString());
        verificar(escalas.isExisteRuta() && ids(escalas.getRuta()).equals("CDMX QRO SLP MTY")
                && escalas.getDistanciaTotal() == 931.0 && escalas.getNumeroTramos() == 3,
                "CDMX -> MTY por escalas QRO y SLP = 931 km");

        ResultadoRuta directa = s.calcularRutaMasCorta("CDMX", "GDL");
        info(directa.toString());
        verificar(directa.getDistanciaTotal() == 540.0 && directa.getNumeroTramos() == 1,
                "CDMX -> GDL usa la ruta directa de 540 km");

        ResultadoRuta sinRuta = s.calcularRutaMasCorta("CDMX", "CUN");
        info(sinRuta.toString());
        verificar(!sinRuta.isExisteRuta() && sinRuta.getRuta().isEmpty(), "CDMX -> CUN: no existe ruta");

        ResultadoRuta mismo = s.calcularRutaMasCorta("CDMX", "CDMX");
        verificar(mismo.isExisteRuta() && mismo.getDistanciaTotal() == 0, "CDMX -> CDMX: distancia 0");

        verificarExcepcion(() -> s.calcularRutaMasCorta("CDMX", "XYZ"), IllegalArgumentException.class,
                "Centro inexistente es rechazado");
    }

    // =====================================================================
    // CASO 8
    // =====================================================================

    /**
     * Objetivo: Inserción, Selección y QuickSort producen el mismo orden.
     * Esperado: para cada criterio (peso, prioridad, ID) los tres resultados
     * están ordenados y la secuencia de claves es idéntica. (Con claves
     * repetidas, Selección y QuickSort no son estables y pueden intercambiar
     * paquetes empatados; por eso se compara la secuencia de CLAVES). Por ID,
     * que es único, deben coincidir paquete por paquete. El orden de registro
     * no se altera.
     */
    private static void caso8Ordenamientos() throws Exception {
        SistemaLogistica s = cargarDatos();
        String ordenRegistro = ids(s.listarPaquetes());
        AlgoritmoOrden[] algoritmos = AlgoritmoOrden.values();

        for (CriterioOrden criterio : CriterioOrden.values()) {
            String[] claves = new String[algoritmos.length];
            String[] idsPorAlgoritmo = new String[algoritmos.length];
            boolean todosOrdenados = true;
            StringBuilder tiempos = new StringBuilder();

            for (int a = 0; a < algoritmos.length; a++) {
                long inicio = System.nanoTime();
                Paquete[] ordenados = s.obtenerPaquetesOrdenados(algoritmos[a], criterio);
                long micros = (System.nanoTime() - inicio) / 1000;
                tiempos.append(algoritmos[a]).append('=').append(micros).append("µs ");

                StringBuilder sbClaves = new StringBuilder();
                StringBuilder sbIds = new StringBuilder();
                for (int i = 0; i < ordenados.length; i++) {
                    sbClaves.append(clave(ordenados[i], criterio)).append(' ');
                    sbIds.append(ordenados[i].getId()).append(' ');
                    if (i > 0 && ComparadoresPaquete.segun(criterio).comparar(ordenados[i - 1], ordenados[i]) > 0) {
                        todosOrdenados = false;
                    }
                }
                claves[a] = sbClaves.toString();
                idsPorAlgoritmo[a] = sbIds.toString();
            }
            boolean mismasClaves = claves[0].equals(claves[1]) && claves[1].equals(claves[2]);
            info("Por " + criterio + ": " + tiempos.toString().trim());
            verificar(todosOrdenados && mismasClaves,
                    "Por " + criterio + ": los 3 algoritmos ordenan igual (inicio: "
                    + claves[0].substring(0, Math.min(45, claves[0].length())).trim() + " ...)");
            if (criterio == CriterioOrden.ID) {
                verificar(idsPorAlgoritmo[0].equals(idsPorAlgoritmo[1]) && idsPorAlgoritmo[1].equals(idsPorAlgoritmo[2]),
                        "Por ID (clave única) coinciden paquete por paquete");
            }
        }
        verificar(ids(s.listarPaquetes()).equals(ordenRegistro), "El orden de registro original no se alteró");
    }

    // =====================================================================
    // CASO 9
    // =====================================================================

    /**
     * Objetivo: los recorridos del árbol (clasificado por prioridad, peso e ID).
     * Esperado: los tres recorridos contienen todos los paquetes exactamente
     * una vez; el inorden está ordenado (ALTA primero y, dentro, por peso);
     * la raíz es el primero del preorden y el último del postorden.
     */
    private static void caso9RecorridosArbol() throws Exception {
        SistemaLogistica s = cargarDatos();
        int total = s.totalPaquetes();
        Paquete[] pre = s.recorridoPreorden().aArreglo(Paquete[]::new);
        Paquete[] in = s.recorridoInorden().aArreglo(Paquete[]::new);
        Paquete[] post = s.recorridoPostorden().aArreglo(Paquete[]::new);

        info("Altura del árbol: " + s.alturaArbol() + " | Paquetes: " + total);
        info("Preorden:  " + primeros(pre, 5));
        info("Inorden:   " + primeros(in, 5));
        info("Postorden: " + primeros(post, 5));

        verificar(pre.length == total && in.length == total && post.length == total,
                "Los 3 recorridos tienen " + total + " paquetes");
        verificar(cadaUnoUnaVez(pre, total) && cadaUnoUnaVez(in, total) && cadaUnoUnaVez(post, total),
                "Cada paquete aparece exactamente una vez en cada recorrido");

        boolean inordenOrdenado = true;
        for (int i = 1; i < in.length; i++) {
            if (ComparadoresPaquete.CLASIFICACION.comparar(in[i - 1], in[i]) >= 0) {
                inordenOrdenado = false;
            }
        }
        verificar(inordenOrdenado, "Inorden clasificado: prioridad (ALTA->BAJA), luego peso y luego ID");
        verificar(pre[0].getId().equals(post[post.length - 1].getId()),
                "La raíz (" + pre[0].getId() + ") es el primero del preorden y el último del postorden");
    }

    // =====================================================================
    // CASO 10
    // =====================================================================

    /**
     * Objetivo: estadísticas correctas y guardar/recargar sin perder datos.
     * Esperado: los conteos de las estadísticas coinciden con un conteo
     * manual; la red suma las 16 rutas una sola vez; tras guardar en una
     * carpeta temporal y volver a cargar, todo es idéntico.
     */
    private static void caso10EstadisticasYPersistencia() throws Exception {
        SistemaLogistica s = cargarDatos();
        EstadisticasSistema e = s.obtenerEstadisticas();
        System.out.println(indentar(e.toString()));

        int pendientes = 0, transito = 0, entregados = 0, cancelados = 0, alta = 0;
        for (Paquete p : s.listarPaquetes().aArreglo(Paquete[]::new)) {
            if (p.getEstado() == EstadoEnvio.PENDIENTE) pendientes++;
            if (p.getEstado() == EstadoEnvio.EN_TRANSITO) transito++;
            if (p.getEstado() == EstadoEnvio.ENTREGADO) entregados++;
            if (p.getEstado() == EstadoEnvio.CANCELADO) cancelados++;
            if (p.getPrioridad() == Prioridad.ALTA) alta++;
        }
        double sumaRutas = 0;
        for (Ruta r : s.listarRutas().aArreglo(Ruta[]::new)) {
            sumaRutas += r.getDistancia();
        }
        verificar(e.getTotalPaquetes() == s.totalPaquetes() && e.getPendientes() == pendientes
                && e.getEnTransito() == transito && e.getEntregados() == entregados
                && e.getCancelados() == cancelados && e.getPrioridadAlta() == alta,
                "Conteos por estado y prioridad coinciden con el conteo manual");
        verificar(e.getSolicitudesNormalesPendientes() == s.listarSolicitudesNormales().size()
                && e.getSolicitudesUrgentesPendientes() == s.listarSolicitudesUrgentes().size(),
                "Solicitudes en espera coinciden con las colas");
        verificar(e.getTotalCentros() == s.listarCentros().size() && e.getTotalRutas() == s.listarRutas().size()
                && e.getDistanciaTotal() == sumaRutas
                && Math.abs(e.getDistanciaPromedio() - sumaRutas / e.getTotalRutas()) < 1e-9,
                "Red: " + e.getTotalRutas() + " rutas, " + sumaRutas + " km en total, promedio correcto");

        // Ciclo completo: modificar -> guardar -> recargar -> comparar
        s.registrarPaquete("PKG-950", "Ciclo; Persistencia", "Ñandú \\ Prueba", "PUE", "OAX", 12.5, Prioridad.ALTA);
        s.registrarSolicitud("PKG-950", true);
        s.procesarSiguienteNormal();

        Path temporal = Files.createTempDirectory("logistica_prueba_");
        try {
            PersistenciaArchivos persistenciaTemporal = new PersistenciaArchivos(temporal.toString());
            persistenciaTemporal.guardar(s);
            SistemaLogistica recargado = persistenciaTemporal.cargar();
            verificar(firma(recargado).equals(firma(s)),
                    "Guardar y recargar conserva paquetes, árbol, centros, rutas, colas y estadísticas");
            verificar(recargado.buscarPaquete("PKG-950") != null
                    && recargado.buscarPaquete("PKG-950").getRemitente().equals("Ciclo; Persistencia"),
                    "El paquete nuevo con caracteres especiales sobrevivió al ciclo");
        } finally {
            borrarCarpeta(temporal);
        }
    }

    // =====================================================================
    // AUXILIARES
    // =====================================================================

    private static boolean todos(boolean[] valores) {
        for (boolean v : valores) {
            if (!v) {
                return false;
            }
        }
        return true;
    }

    private static String ids(ListaDoblementeEnlazada<?> lista) {
        StringBuilder sb = new StringBuilder();
        lista.recorrer(x -> {
            if (sb.length() > 0) {
                sb.append(' ');
            }
            if (x instanceof Paquete) {
                sb.append(((Paquete) x).getId());
            } else if (x instanceof CentroDistribucion) {
                sb.append(((CentroDistribucion) x).getId());
            } else {
                sb.append(x);
            }
        });
        return sb.toString();
    }

    private static String clave(Paquete p, CriterioOrden criterio) {
        switch (criterio) {
            case PESO:      return Double.toString(p.getPeso());
            case PRIORIDAD: return p.getPrioridad().name();
            default:        return p.getId();
        }
    }

    private static String primeros(Paquete[] arreglo, int n) {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < Math.min(n, arreglo.length); i++) {
            sb.append(arreglo[i].getId()).append('(').append(arreglo[i].getPrioridad().name().charAt(0))
              .append(',').append(arreglo[i].getPeso()).append(") ");
        }
        return sb.append("...").toString();
    }

    /** Usa nuestra propia TablaHash para comprobar que no haya repetidos. */
    private static boolean cadaUnoUnaVez(Paquete[] recorrido, int esperados) {
        TablaHash<String, Boolean> vistos = new TablaHash<>();
        for (Paquete p : recorrido) {
            if (vistos.put(p.getId(), true) != null) {
                return false;    // ya estaba: repetido
            }
        }
        return vistos.size() == esperados;
    }

    private static String firma(SistemaLogistica s) {
        return ids(s.listarPaquetes()) + "|" + texto(s.listarPaquetes()) + "|" + ids(s.recorridoPreorden())
                + "|" + texto(s.listarCentros()) + "|" + texto(s.listarRutas())
                + "|" + texto(s.listarSolicitudesNormales()) + "|" + texto(s.listarSolicitudesUrgentes())
                + "|" + s.obtenerEstadisticas() + "|" + s.getContadorSolicitudes() + "|" + s.getContadorLlegada();
    }

    private static String texto(ListaDoblementeEnlazada<?> lista) {
        StringBuilder sb = new StringBuilder();
        lista.recorrer(x -> sb.append(x).append('\n'));
        return sb.toString();
    }

    private static String indentar(String texto) {
        return "        " + texto.replace(System.lineSeparator(), System.lineSeparator() + "        ");
    }

    private static void borrarCarpeta(Path carpeta) throws IOException {
        try (DirectoryStream<Path> archivos = Files.newDirectoryStream(carpeta)) {
            for (Path archivo : archivos) {
                Files.delete(archivo);
            }
        }
        Files.delete(carpeta);
    }
}
