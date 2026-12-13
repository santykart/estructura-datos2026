package ui;

import algoritmos.ResultadoRuta;
import estructuras.Arista;
import estructuras.ListaDoblementeEnlazada;
import modelo.CentroDistribucion;
import modelo.EstadoEnvio;
import modelo.OperacionHistorial;
import modelo.Paquete;
import modelo.Prioridad;
import modelo.SolicitudEnvio;
import persistencia.PersistenciaArchivos;
import persistencia.PersistenciaException;
import servicios.AlgoritmoOrden;
import servicios.CriterioOrden;
import servicios.Ruta;
import servicios.SistemaLogistica;

/**
 * Menú de consola. SOLO se encarga de pedir datos y mostrar resultados:
 * toda la lógica de negocio está en {@link SistemaLogistica} y el guardado
 * en {@link PersistenciaArchivos}.
 *
 * Cada opción se ejecuta dentro de un try/catch: si el servicio rechaza una
 * operación se muestra el motivo y se regresa al menú, sin cerrar el programa.
 */
public class MenuConsola {

    private static final String LINEA = "------------------------------------------------------------";

    private final LectorConsola lector;
    private final PersistenciaArchivos persistencia;
    private SistemaLogistica sistema;
    private boolean cambiosSinGuardar;

    public MenuConsola(LectorConsola lector, PersistenciaArchivos persistencia) {
        this.lector = lector;
        this.persistencia = persistencia;
        this.sistema = new SistemaLogistica();
        this.cambiosSinGuardar = false;
    }

    // =====================================================================
    // CICLO PRINCIPAL
    // =====================================================================

    public void iniciar() {
        System.out.println("============================================================");
        System.out.println("   SISTEMA INTELIGENTE DE LOGÍSTICA Y DISTRIBUCIÓN");
        System.out.println("============================================================");
        if (persistencia.existenDatosGuardados()) {
            System.out.println("Hay información guardada. Use la opción 14 para cargarla.");
        }

        boolean salir = false;
        while (!salir) {
            try {
                mostrarMenuPrincipal();
                int opcion = lector.leerEntero("Seleccione una opción: ", 0, 14);
                System.out.println();
                salir = ejecutarOpcion(opcion);
            } catch (LectorConsola.EntradaTerminadaException e) {
                System.out.println("Entrada finalizada. Saliendo del sistema...");
                salir = true;
            }
        }
        System.out.println("¡Hasta luego!");
    }

    private void mostrarMenuPrincipal() {
        System.out.println();
        System.out.println(LINEA);
        System.out.println(" MENÚ PRINCIPAL" + (cambiosSinGuardar ? "   (*) hay cambios sin guardar" : ""));
        System.out.println(LINEA);
        System.out.println("  1. Administración de paquetes");
        System.out.println("  2. Administración de solicitudes de envío");
        System.out.println("  3. Procesar envíos prioritarios");
        System.out.println("  4. Administración de centros de distribución");
        System.out.println("  5. Administración de rutas");
        System.out.println("  6. Calcular ruta óptima");
        System.out.println("  7. Buscar paquetes");
        System.out.println("  8. Ordenar paquetes");
        System.out.println("  9. Recorridos del árbol");
        System.out.println(" 10. Consultar historial");
        System.out.println(" 11. Deshacer última modificación");
        System.out.println(" 12. Generar estadísticas");
        System.out.println(" 13. Guardar información");
        System.out.println(" 14. Cargar información");
        System.out.println("  0. Salir");
    }

    /** @return true si el usuario eligió salir. */
    private boolean ejecutarOpcion(int opcion) {
        try {
            switch (opcion) {
                case 1:  menuPaquetes(); break;
                case 2:  menuSolicitudes(); break;
                case 3:  procesarEnviosPrioritarios(); break;
                case 4:  menuCentros(); break;
                case 5:  menuRutas(); break;
                case 6:  calcularRutaOptima(); break;
                case 7:  buscarPaquete(); break;
                case 8:  ordenarPaquetes(); break;
                case 9:  recorridosArbol(); break;
                case 10: consultarHistorial(); break;
                case 11: deshacer(); break;
                case 12: generarEstadisticas(); break;
                case 13: guardar(); break;
                case 14: cargar(); break;
                default: return confirmarSalida();
            }
        } catch (IllegalArgumentException | IllegalStateException e) {
            // Reglas de negocio o datos inválidos: se informa y se continúa
            System.out.println("  X No se pudo completar: " + e.getMessage());
        } catch (LectorConsola.EntradaTerminadaException e) {
            throw e;
        } catch (RuntimeException e) {
            // Red de seguridad: ningún error inesperado debe cerrar el programa
            System.out.println("  X Error inesperado: " + e.getMessage());
        }
        return false;
    }

    // =====================================================================
    // 1. PAQUETES
    // =====================================================================

    private void menuPaquetes() {
        while (true) {
            System.out.println(LINEA);
            System.out.println(" ADMINISTRACIÓN DE PAQUETES");
            System.out.println("  1. Registrar paquete");
            System.out.println("  2. Actualizar paquete");
            System.out.println("  3. Eliminar paquete");
            System.out.println("  4. Consultar paquete");
            System.out.println("  5. Listar paquetes");
            System.out.println("  0. Volver");
            int opcion = lector.leerEntero("Opción: ", 0, 5);
            if (opcion == 0) {
                return;
            }
            try {
                switch (opcion) {
                    case 1:  registrarPaquete(); break;
                    case 2:  actualizarPaquete(); break;
                    case 3:  eliminarPaquete(); break;
                    case 4:  consultarPaquete(); break;
                    default: listarPaquetes(); break;
                }
            } catch (IllegalArgumentException | IllegalStateException e) {
                System.out.println("  X No se pudo completar: " + e.getMessage());
            }
        }
    }

    private void registrarPaquete() {
        System.out.println("-- Registrar paquete --");
        String id = lector.leerTexto("ID del paquete: ");
        if (sistema.existePaquete(id)) {
            System.out.println("  X Ya existe un paquete con id '" + id + "'.");
            return;
        }
        String remitente = lector.leerTexto("Remitente: ");
        String destinatario = lector.leerTexto("Destinatario: ");
        String origen = lector.leerTexto("Origen (ID de centro, ej. CDMX): ");
        String destino = lector.leerTexto("Destino (ID de centro, ej. GDL): ");
        double peso = lector.leerDecimalPositivo("Peso en kg: ");
        Prioridad prioridad = lector.leerPrioridad("Prioridad:");

        Paquete paquete = sistema.registrarPaquete(id, remitente, destinatario, origen, destino, peso, prioridad);
        cambiosSinGuardar = true;
        System.out.println("  OK Paquete registrado: " + paquete);
    }

    private void actualizarPaquete() {
        System.out.println("-- Actualizar paquete --");
        Paquete actual = pedirPaqueteExistente();
        if (actual == null) {
            return;
        }
        System.out.println("Actual: " + actual);
        System.out.println("  1. Actualizar datos   2. Cambiar estado   0. Cancelar");
        int opcion = lector.leerEntero("Opción: ", 0, 2);
        if (opcion == 0) {
            return;
        }

        Paquete resultado;
        if (opcion == 1) {
            System.out.println("Deje vacío (Enter) lo que no quiera cambiar.");
            String remitente = lector.leerTextoOpcional("Remitente [" + actual.getRemitente() + "]: ");
            String destinatario = lector.leerTextoOpcional("Destinatario [" + actual.getDestinatario() + "]: ");
            String origen = lector.leerTextoOpcional("Origen [" + actual.getOrigen() + "]: ");
            String destino = lector.leerTextoOpcional("Destino [" + actual.getDestino() + "]: ");
            Double peso = lector.leerDecimalPositivoOpcional("Peso [" + actual.getPeso() + "]: ");
            Prioridad prioridad = lector.leerPrioridadOpcional("Prioridad [" + actual.getPrioridad() + "]:");
            resultado = sistema.actualizarPaquete(actual.getId(), remitente, destinatario,
                    origen, destino, peso, prioridad);
        } else {
            EstadoEnvio estado = lector.leerEstado("Nuevo estado (actual: " + actual.getEstado() + "):");
            resultado = sistema.cambiarEstado(actual.getId(), estado);
        }
        cambiosSinGuardar = true;
        System.out.println("  OK Paquete actualizado: " + resultado);
    }

    private void eliminarPaquete() {
        System.out.println("-- Eliminar paquete --");
        Paquete actual = pedirPaqueteExistente();
        if (actual == null) {
            return;
        }
        System.out.println("Se eliminará: " + actual);
        if (lector.confirmar("¿Confirma la eliminación?")) {
            sistema.eliminarPaquete(actual.getId());
            cambiosSinGuardar = true;
            System.out.println("  OK Paquete eliminado (puede deshacerlo con la opción 11).");
        } else {
            System.out.println("  Eliminación cancelada.");
        }
    }

    private void consultarPaquete() {
        System.out.println("-- Consultar paquete --");
        Paquete paquete = pedirPaqueteExistente();
        if (paquete == null) {
            return;
        }
        imprimirDetallePaquete(paquete);
        try {
            System.out.println("  Ruta sugerida  : " + sistema.calcularRutaPaquete(paquete.getId()));
        } catch (IllegalArgumentException e) {
            System.out.println("  Ruta sugerida  : no disponible (" + e.getMessage() + ")");
        }
    }

    private void listarPaquetes() {
        System.out.println("-- Paquetes registrados (orden de registro) --");
        imprimirTablaPaquetes(sistema.listarPaquetes().aArreglo(Paquete[]::new));
    }

    // =====================================================================
    // 2. SOLICITUDES DE ENVÍO
    // =====================================================================

    private void menuSolicitudes() {
        while (true) {
            System.out.println(LINEA);
            System.out.println(" ADMINISTRACIÓN DE SOLICITUDES DE ENVÍO");
            System.out.println("  1. Registrar solicitud normal");
            System.out.println("  2. Registrar solicitud prioritaria");
            System.out.println("  3. Procesar envío normal");
            System.out.println("  4. Ver solicitudes en espera");
            System.out.println("  0. Volver");
            int opcion = lector.leerEntero("Opción: ", 0, 4);
            if (opcion == 0) {
                return;
            }
            try {
                switch (opcion) {
                    case 1:  registrarSolicitud(false); break;
                    case 2:  registrarSolicitud(true); break;
                    case 3:  procesarEnvioNormal(); break;
                    default: verSolicitudesEnEspera(); break;
                }
            } catch (IllegalArgumentException | IllegalStateException e) {
                System.out.println("  X No se pudo completar: " + e.getMessage());
            }
        }
    }

    private void registrarSolicitud(boolean urgente) {
        System.out.println("-- Registrar solicitud " + (urgente ? "PRIORITARIA" : "normal") + " --");
        String id = lector.leerTexto("ID del paquete a enviar: ");
        SolicitudEnvio solicitud = sistema.registrarSolicitud(id, urgente);
        cambiosSinGuardar = true;
        System.out.println("  OK Solicitud registrada: " + solicitud);
    }

    private void procesarEnvioNormal() {
        SolicitudEnvio solicitud = sistema.procesarSiguienteNormal();
        cambiosSinGuardar = true;
        System.out.println("  OK Envío normal procesado: " + solicitud);
        System.out.println("     El paquete " + solicitud.getPaquete().getId() + " ahora está EN_TRANSITO.");
        System.out.println("     Solicitudes normales restantes: " + sistema.listarSolicitudesNormales().size());
    }

    private void verSolicitudesEnEspera() {
        System.out.println("-- Cola normal (FIFO) --");
        imprimirSolicitudes(sistema.listarSolicitudesNormales());
        System.out.println("-- Cola prioritaria (ALTA > MEDIA > BAJA; empate = llegada) --");
        imprimirSolicitudes(sistema.listarSolicitudesUrgentes());
    }

    // =====================================================================
    // 3. ENVÍOS PRIORITARIOS
    // =====================================================================

    private void procesarEnviosPrioritarios() {
        System.out.println("-- Procesar envíos prioritarios --");
        ListaDoblementeEnlazada<SolicitudEnvio> urgentes = sistema.listarSolicitudesUrgentes();
        if (urgentes.isEmpty()) {
            System.out.println("  No hay solicitudes prioritarias en espera.");
            return;
        }
        System.out.println("En espera, en orden de atención:");
        imprimirSolicitudes(urgentes);

        SolicitudEnvio solicitud = sistema.procesarSiguienteUrgente();
        cambiosSinGuardar = true;
        System.out.println("  OK Envío prioritario procesado: " + solicitud);
        System.out.println("     El paquete " + solicitud.getPaquete().getId() + " ahora está EN_TRANSITO.");

        SolicitudEnvio siguiente = sistema.verSiguienteUrgente();
        System.out.println("     Siguiente en atender: " + (siguiente == null ? "(ninguno)" : siguiente));
    }

    // =====================================================================
    // 4. CENTROS DE DISTRIBUCIÓN
    // =====================================================================

    private void menuCentros() {
        while (true) {
            System.out.println(LINEA);
            System.out.println(" ADMINISTRACIÓN DE CENTROS DE DISTRIBUCIÓN");
            System.out.println("  1. Registrar centro");
            System.out.println("  2. Listar centros");
            System.out.println("  3. Consultar centro y sus rutas");
            System.out.println("  0. Volver");
            int opcion = lector.leerEntero("Opción: ", 0, 3);
            if (opcion == 0) {
                return;
            }
            try {
                switch (opcion) {
                    case 1:  registrarCentro(); break;
                    case 2:  listarCentros(); break;
                    default: consultarCentro(); break;
                }
            } catch (IllegalArgumentException | IllegalStateException e) {
                System.out.println("  X No se pudo completar: " + e.getMessage());
            }
        }
    }

    private void registrarCentro() {
        System.out.println("-- Registrar centro --");
        String id = lector.leerTexto("ID del centro (ej. CDMX): ");
        if (sistema.existeCentro(id)) {
            System.out.println("  X Ya existe un centro con id '" + id + "'.");
            return;
        }
        String nombre = lector.leerTexto("Nombre: ");
        String ciudad = lector.leerTexto("Ciudad: ");
        CentroDistribucion centro = sistema.registrarCentro(id, nombre, ciudad);
        cambiosSinGuardar = true;
        System.out.println("  OK Centro registrado: " + centro);
    }

    private void listarCentros() {
        CentroDistribucion[] centros = sistema.listarCentros().aArreglo(CentroDistribucion[]::new);
        if (centros.length == 0) {
            System.out.println("  No hay centros registrados.");
            return;
        }
        System.out.printf("  %-10s %-22s %-22s%n", "ID", "NOMBRE", "CIUDAD");
        for (CentroDistribucion c : centros) {
            System.out.printf("  %-10s %-22s %-22s%n", cortar(c.getId(), 10), cortar(c.getNombre(), 22),
                    cortar(c.getCiudad(), 22));
        }
        System.out.println("  Total: " + centros.length);
    }

    private void consultarCentro() {
        String id = lector.leerTexto("ID del centro: ");
        CentroDistribucion centro = sistema.buscarCentro(id);
        if (centro == null) {
            System.out.println("  X No existe el centro '" + id + "'.");
            return;
        }
        System.out.println("  " + centro);
        Arista[] rutas = sistema.consultarRutasDesde(centro.getId()).aArreglo(Arista[]::new);
        if (rutas.length == 0) {
            System.out.println("  (sin rutas registradas)");
        }
        for (Arista a : rutas) {
            System.out.println("    " + a);
        }
    }

    // =====================================================================
    // 5. RUTAS
    // =====================================================================

    private void menuRutas() {
        while (true) {
            System.out.println(LINEA);
            System.out.println(" ADMINISTRACIÓN DE RUTAS");
            System.out.println("  1. Registrar ruta entre centros");
            System.out.println("  2. Listar rutas");
            System.out.println("  3. Ver red completa (listas de adyacencia)");
            System.out.println("  0. Volver");
            int opcion = lector.leerEntero("Opción: ", 0, 3);
            if (opcion == 0) {
                return;
            }
            try {
                switch (opcion) {
                    case 1:  registrarRuta(); break;
                    case 2:  listarRutas(); break;
                    default: System.out.print(sistema.describirRed()); break;
                }
            } catch (IllegalArgumentException | IllegalStateException e) {
                System.out.println("  X No se pudo completar: " + e.getMessage());
            }
        }
    }

    private void registrarRuta() {
        System.out.println("-- Registrar ruta (de ida y vuelta) --");
        String origen = lector.leerTexto("ID del centro origen: ");
        String destino = lector.leerTexto("ID del centro destino: ");
        double distancia = lector.leerDecimalPositivo("Distancia en km: ");
        sistema.registrarRuta(origen, destino, distancia);
        cambiosSinGuardar = true;
        System.out.println("  OK Ruta registrada: " + origen + " <-> " + destino + " (" + distancia + " km)");
    }

    private void listarRutas() {
        Ruta[] rutas = sistema.listarRutas().aArreglo(Ruta[]::new);
        if (rutas.length == 0) {
            System.out.println("  No hay rutas registradas.");
            return;
        }
        for (Ruta r : rutas) {
            System.out.println("  " + r);
        }
        System.out.println("  Total: " + rutas.length);
    }

    // =====================================================================
    // 6. RUTA ÓPTIMA
    // =====================================================================

    private void calcularRutaOptima() {
        System.out.println("-- Calcular ruta óptima (Dijkstra) --");
        if (sistema.listarCentros().size() < 2) {
            System.out.println("  Se necesitan al menos 2 centros registrados.");
            return;
        }
        listarCentros();
        String origen = lector.leerTexto("ID del centro origen: ");
        String destino = lector.leerTexto("ID del centro destino: ");
        ResultadoRuta resultado = sistema.calcularRutaMasCorta(origen, destino);

        if (!resultado.isExisteRuta()) {
            System.out.println("  " + resultado);
            return;
        }
        System.out.println("  Recorrido:");
        CentroDistribucion[] pasos = resultado.getRuta().aArreglo(CentroDistribucion[]::new);
        for (int i = 0; i < pasos.length; i++) {
            System.out.println("    " + (i + 1) + ". " + pasos[i].getId() + " - " + pasos[i].getNombre()
                    + " (" + pasos[i].getCiudad() + ")");
        }
        System.out.println("  " + resultado);
    }

    // =====================================================================
    // 7. BUSCAR
    // =====================================================================

    private void buscarPaquete() {
        System.out.println("-- Buscar paquete por ID (Tabla Hash) --");
        String id = lector.leerTexto("ID del paquete: ");
        Paquete paquete = sistema.buscarPaquete(id);
        if (paquete == null) {
            System.out.println("  No se encontró ningún paquete con id '" + id + "'.");
        } else {
            imprimirDetallePaquete(paquete);
        }
    }

    // =====================================================================
    // 8. ORDENAR
    // =====================================================================

    private void ordenarPaquetes() {
        System.out.println("-- Ordenar paquetes --");
        if (sistema.totalPaquetes() == 0) {
            System.out.println("  No hay paquetes registrados.");
            return;
        }
        System.out.println("Algoritmo:  1) Inserción   2) Selección   3) QuickSort");
        AlgoritmoOrden algoritmo = AlgoritmoOrden.values()[lector.leerEntero("Opción: ", 1, 3) - 1];
        System.out.println("Criterio:   1) Peso   2) Prioridad   3) ID");
        CriterioOrden criterio = CriterioOrden.values()[lector.leerEntero("Opción: ", 1, 3) - 1];

        long inicio = System.nanoTime();
        Paquete[] ordenados = sistema.obtenerPaquetesOrdenados(algoritmo, criterio);
        long microsegundos = (System.nanoTime() - inicio) / 1000;

        System.out.println("Paquetes ordenados por " + criterio + " con " + algoritmo
                + " (" + microsegundos + " µs):");
        imprimirTablaPaquetes(ordenados);
    }

    // =====================================================================
    // 9. RECORRIDOS DEL ÁRBOL
    // =====================================================================

    private void recorridosArbol() {
        System.out.println("-- Recorridos del árbol (clasificado por prioridad, peso e ID) --");
        if (sistema.totalPaquetes() == 0) {
            System.out.println("  El árbol está vacío.");
            return;
        }
        System.out.println("  1) Preorden   2) Inorden   3) Postorden   4) Los tres");
        int opcion = lector.leerEntero("Opción: ", 1, 4);
        System.out.println("  Altura del árbol: " + sistema.alturaArbol());
        if (opcion == 1 || opcion == 4) {
            imprimirRecorrido("PREORDEN (raíz, izq, der)", sistema.recorridoPreorden());
        }
        if (opcion == 2 || opcion == 4) {
            imprimirRecorrido("INORDEN (izq, raíz, der) = clasificados", sistema.recorridoInorden());
        }
        if (opcion == 3 || opcion == 4) {
            imprimirRecorrido("POSTORDEN (izq, der, raíz)", sistema.recorridoPostorden());
        }
    }

    private void imprimirRecorrido(String titulo, ListaDoblementeEnlazada<Paquete> recorrido) {
        System.out.println(titulo + ":");
        StringBuilder sb = new StringBuilder("  ");
        recorrido.recorrer(p -> {
            if (sb.length() > 2) {
                sb.append(" -> ");
            }
            sb.append(p.getId()).append('(').append(p.getPrioridad()).append(", ")
              .append(formatoPeso(p.getPeso())).append(')');
        });
        System.out.println(sb);
    }

    // =====================================================================
    // 10 y 11. HISTORIAL Y DESHACER
    // =====================================================================

    private void consultarHistorial() {
        System.out.println("-- Historial (de la más reciente a la más antigua) --");
        OperacionHistorial[] ops = sistema.consultarHistorial().aArreglo(OperacionHistorial[]::new);
        if (ops.length == 0) {
            System.out.println("  No hay operaciones registradas en esta sesión.");
            return;
        }
        for (int i = 0; i < ops.length; i++) {
            System.out.println("  " + (i + 1) + ". " + ops[i] + (i == 0 ? "   <- tope (se deshace primero)" : ""));
        }
    }

    private void deshacer() {
        System.out.println("-- Deshacer última modificación --");
        if (!sistema.hayOperacionesParaDeshacer()) {
            System.out.println("  No hay operaciones para deshacer.");
            return;
        }
        OperacionHistorial ultima = sistema.consultarHistorial().obtenerPrimero();
        System.out.println("  Última operación: " + ultima);
        if (!lector.confirmar("¿Desea deshacerla?")) {
            System.out.println("  Cancelado.");
            return;
        }
        sistema.deshacerUltimaOperacion();
        cambiosSinGuardar = true;
        System.out.println("  OK Operación deshecha.");
        Paquete paquete = sistema.buscarPaquete(ultima.getIdPaquete());
        System.out.println("  Estado actual del paquete: " + (paquete == null ? "(ya no existe)" : paquete));
    }

    // =====================================================================
    // 12. ESTADÍSTICAS
    // =====================================================================

    private void generarEstadisticas() {
        System.out.println("-- Estadísticas del sistema --");
        System.out.println(sistema.obtenerEstadisticas());
    }

    // =====================================================================
    // 13, 14 y 0. GUARDAR, CARGAR Y SALIR
    // =====================================================================

    private void guardar() {
        System.out.println("-- Guardar información --");
        if (persistencia.existenDatosGuardados()
                && !lector.confirmar("Ya hay información guardada. ¿Sobrescribirla?")) {
            System.out.println("  Guardado cancelado.");
            return;
        }
        try {
            persistencia.guardar(sistema);
            cambiosSinGuardar = false;
            System.out.println("  OK Información guardada en: " + persistencia.getRutaCarpeta());
        } catch (PersistenciaException e) {
            System.out.println("  X " + e.getMessage());
        }
    }

    private void cargar() {
        System.out.println("-- Cargar información --");
        if (cambiosSinGuardar
                && !lector.confirmar("Hay cambios sin guardar que se perderán. ¿Continuar?")) {
            System.out.println("  Carga cancelada.");
            return;
        }
        try {
            SistemaLogistica cargado = persistencia.cargar();
            sistema = cargado;           // solo se reemplaza si TODO se cargó bien
            cambiosSinGuardar = false;
            System.out.println("  OK Información cargada desde: " + persistencia.getRutaCarpeta());
            System.out.println("     Paquetes: " + sistema.totalPaquetes()
                    + " | Centros: " + sistema.listarCentros().size()
                    + " | Rutas: " + sistema.listarRutas().size()
                    + " | Solicitudes en espera: " + (sistema.listarSolicitudesNormales().size()
                    + sistema.listarSolicitudesUrgentes().size()));
            System.out.println("     (El historial de deshacer inicia vacío después de cargar.)");
        } catch (PersistenciaException e) {
            System.out.println("  X No se pudo cargar: " + e.getMessage());
            System.out.println("    Se conserva la información actual sin cambios.");
        }
    }

    private boolean confirmarSalida() {
        if (cambiosSinGuardar && lector.confirmar("Hay cambios sin guardar. ¿Desea guardarlos antes de salir?")) {
            try {
                persistencia.guardar(sistema);
                System.out.println("  OK Información guardada en: " + persistencia.getRutaCarpeta());
            } catch (PersistenciaException e) {
                System.out.println("  X " + e.getMessage());
                return !lector.confirmar("¿Desea quedarse en el sistema para intentarlo de nuevo?");
            }
        }
        return true;
    }

    // =====================================================================
    // AUXILIARES DE PRESENTACIÓN
    // =====================================================================

    /** Pide un id y devuelve el paquete, o null (con aviso) si no existe. */
    private Paquete pedirPaqueteExistente() {
        String id = lector.leerTexto("ID del paquete: ");
        Paquete paquete = sistema.buscarPaquete(id);
        if (paquete == null) {
            System.out.println("  X No existe un paquete con id '" + id + "'.");
        }
        return paquete;
    }

    private void imprimirDetallePaquete(Paquete p) {
        System.out.println("  ID             : " + p.getId());
        System.out.println("  Remitente      : " + p.getRemitente());
        System.out.println("  Destinatario   : " + p.getDestinatario());
        System.out.println("  Origen/Destino : " + p.getOrigen() + " -> " + p.getDestino());
        System.out.println("  Peso           : " + formatoPeso(p.getPeso()));
        System.out.println("  Prioridad      : " + p.getPrioridad());
        System.out.println("  Estado         : " + p.getEstado());
    }

    private void imprimirTablaPaquetes(Paquete[] paquetes) {
        if (paquetes.length == 0) {
            System.out.println("  No hay paquetes registrados.");
            return;
        }
        String formato = "  %-8s %-14s %-14s %-8s %-8s %10s %-6s %-11s%n";
        System.out.printf(formato, "ID", "REMITENTE", "DESTINATARIO", "ORIGEN", "DESTINO", "PESO", "PRIOR.", "ESTADO");
        for (Paquete p : paquetes) {
            System.out.printf(formato, cortar(p.getId(), 8), cortar(p.getRemitente(), 14),
                    cortar(p.getDestinatario(), 14), cortar(p.getOrigen(), 8), cortar(p.getDestino(), 8),
                    formatoPeso(p.getPeso()), p.getPrioridad(), p.getEstado());
        }
        System.out.println("  Total: " + paquetes.length);
    }

    private void imprimirSolicitudes(ListaDoblementeEnlazada<SolicitudEnvio> solicitudes) {
        if (solicitudes.isEmpty()) {
            System.out.println("  (vacía)");
            return;
        }
        int[] posicion = {1};
        solicitudes.recorrer(s -> System.out.println("  " + (posicion[0]++) + ". " + s));
    }

    private static String formatoPeso(double peso) {
        return String.format("%.2f kg", peso);
    }

    /** Recorta un texto largo para que no descuadre las tablas. */
    private static String cortar(String texto, int maximo) {
        return texto.length() <= maximo ? texto : texto.substring(0, maximo - 1) + "…";
    }
}
