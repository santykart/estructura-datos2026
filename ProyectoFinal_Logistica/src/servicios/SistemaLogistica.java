package servicios;

import algoritmos.Dijkstra;
import algoritmos.Ordenamientos;
import algoritmos.ResultadoRuta;
import estructuras.Arista;
import estructuras.ArbolBinarioBusqueda;
import estructuras.Cola;
import estructuras.ColaPrioridad;
import estructuras.GrafoPonderado;
import estructuras.ListaDoblementeEnlazada;
import estructuras.Pila;
import estructuras.TablaHash;
import modelo.CentroDistribucion;
import modelo.EstadoEnvio;
import modelo.OperacionHistorial;
import modelo.OperacionHistorial.TipoOperacion;
import modelo.Paquete;
import modelo.Prioridad;
import modelo.SolicitudEnvio;

/**
 * Lógica de negocio del sistema de logística.
 *
 * Integra las 7 estructuras y las mantiene SINCRONIZADAS:
 *  - ListaDoblementeEnlazada: todos los paquetes en orden de registro.
 *  - TablaHash (id -> paquete): búsqueda rápida y control de ids duplicados.
 *  - ArbolBinarioBusqueda: clasificación por prioridad, peso e id.
 *  - Pila: historial de operaciones para deshacer.
 *  - Cola: solicitudes de envío normales (FIFO).
 *  - ColaPrioridad: solicitudes urgentes (ALTA > MEDIA > BAJA, empate = llegada).
 *  - GrafoPonderado + Dijkstra: red de centros y rutas más cortas.
 *
 * Las tres estructuras de paquetes guardan el MISMO objeto Paquete. Por eso,
 * hacia afuera nunca se entrega el objeto original sino una copia: así nadie
 * puede cambiar un paquete sin pasar por este servicio.
 *
 * Reglas de negocio principales:
 *  - No hay ids de paquete repetidos.
 *  - Estados: PENDIENTE -> EN_TRANSITO -> ENTREGADO; PENDIENTE o EN_TRANSITO -> CANCELADO.
 *  - Solo un paquete PENDIENTE puede solicitar envío, y solo una solicitud a la vez.
 *  - Mientras un paquete tiene una solicitud en espera, no se puede modificar,
 *    eliminar ni deshacer operaciones sobre él (cambiaría su lugar en la cola).
 *
 * Errores: IllegalArgumentException = dato inválido o inexistente;
 *          IllegalStateException    = la operación no está permitida ahora.
 */
public class SistemaLogistica {

    // ---- Paquetes ----
    private final ListaDoblementeEnlazada<Paquete> paquetes;
    private final TablaHash<String, Paquete> indicePaquetes;
    private final ArbolBinarioBusqueda<Paquete> arbolPaquetes;

    // ---- Historial ----
    private final Pila<OperacionHistorial> historial;

    // ---- Solicitudes ----
    private final Cola<SolicitudEnvio> solicitudesNormales;
    private final ColaPrioridad<SolicitudEnvio> solicitudesUrgentes;
    private final TablaHash<String, SolicitudEnvio> solicitudesEnEspera;  // idPaquete -> solicitud
    private long contadorLlegada;
    private int contadorSolicitudes;
    private int enviosNormalesProcesados;
    private int enviosUrgentesProcesados;

    // ---- Red ----
    private final GrafoPonderado red;

    public SistemaLogistica() {
        paquetes = new ListaDoblementeEnlazada<>();
        indicePaquetes = new TablaHash<>();
        arbolPaquetes = new ArbolBinarioBusqueda<>(ComparadoresPaquete.CLASIFICACION);
        historial = new Pila<>();
        solicitudesNormales = new Cola<>();
        solicitudesUrgentes = new ColaPrioridad<>(ComparadoresPaquete.SOLICITUDES_URGENTES);
        solicitudesEnEspera = new TablaHash<>();
        contadorLlegada = 0;
        contadorSolicitudes = 0;
        enviosNormalesProcesados = 0;
        enviosUrgentesProcesados = 0;
        red = new GrafoPonderado();
    }

    // =====================================================================
    // 1. PAQUETES
    // =====================================================================

    /**
     * Registra un paquete nuevo (estado PENDIENTE).
     * @return copia del paquete registrado.
     */
    public Paquete registrarPaquete(String id, String remitente, String destinatario,
                                    String origen, String destino, double peso, Prioridad prioridad) {
        // El constructor de Paquete valida todos los campos
        Paquete nuevo = new Paquete(id, remitente, destinatario, origen, destino, peso, prioridad);
        if (indicePaquetes.containsKey(nuevo.getId())) {
            throw new IllegalArgumentException("Ya existe un paquete con id '" + nuevo.getId() + "'.");
        }
        agregarEnEstructuras(nuevo);
        historial.push(new OperacionHistorial(TipoOperacion.REGISTRO, nuevo.getId(), null,
                "Registro de paquete " + nuevo.getId()));
        return nuevo.copiar();
    }

    /** Busca un paquete por id en la tabla hash. @return copia, o null si no existe. */
    public Paquete buscarPaquete(String id) {
        Paquete paquete = indicePaquetes.get(normalizarId(id));
        return (paquete == null) ? null : paquete.copiar();
    }

    public boolean existePaquete(String id) {
        return indicePaquetes.containsKey(normalizarId(id));
    }

    /**
     * Actualiza los datos de un paquete. Los parámetros en null se dejan igual.
     * Primero se validan todos los cambios sobre una copia; si alguno es
     * inválido no se modifica nada.
     * @return copia del paquete actualizado.
     */
    public Paquete actualizarPaquete(String id, String remitente, String destinatario,
                                     String origen, String destino, Double peso, Prioridad prioridad) {
        Paquete actual = paqueteExistente(id);
        validarSinSolicitudEnEspera(actual.getId(), "modificar el paquete");
        if (remitente == null && destinatario == null && origen == null
                && destino == null && peso == null && prioridad == null) {
            throw new IllegalArgumentException("No se indicó ningún dato para actualizar.");
        }
        if (actual.getEstado() == EstadoEnvio.ENTREGADO || actual.getEstado() == EstadoEnvio.CANCELADO) {
            throw new IllegalStateException("No se puede modificar un paquete " + actual.getEstado() + ".");
        }

        // 1) Validar sobre una copia (los setters lanzan excepción si algo es inválido)
        Paquete candidato = actual.copiar();
        if (remitente != null) {
            candidato.setRemitente(remitente);
        }
        if (destinatario != null) {
            candidato.setDestinatario(destinatario);
        }
        if (origen != null) {
            candidato.setOrigen(origen);
        }
        if (destino != null) {
            candidato.setDestino(destino);
        }
        if (peso != null) {
            candidato.setPeso(peso);
        }
        if (prioridad != null) {
            candidato.setPrioridad(prioridad);
        }

        // 2) Aplicar: guardar estado anterior y reubicar en el árbol
        Paquete anterior = actual.copiar();
        reemplazarDatos(actual, candidato);
        historial.push(new OperacionHistorial(TipoOperacion.MODIFICACION, actual.getId(), anterior,
                "Modificación de datos del paquete " + actual.getId()));
        return actual.copiar();
    }

    /**
     * Cambia el estado de un paquete respetando las transiciones válidas.
     * @return copia del paquete actualizado.
     */
    public Paquete cambiarEstado(String id, EstadoEnvio nuevoEstado) {
        Paquete actual = paqueteExistente(id);
        validarSinSolicitudEnEspera(actual.getId(), "cambiar el estado del paquete");
        if (nuevoEstado == null) {
            throw new IllegalArgumentException("Debe indicar el nuevo estado.");
        }
        if (!esTransicionValida(actual.getEstado(), nuevoEstado)) {
            throw new IllegalStateException("No se puede pasar de " + actual.getEstado()
                    + " a " + nuevoEstado + ".");
        }
        aplicarCambioEstado(actual, nuevoEstado);
        return actual.copiar();
    }

    /**
     * Elimina un paquete de la lista, la tabla hash y el árbol.
     * @return copia del paquete eliminado.
     */
    public Paquete eliminarPaquete(String id) {
        Paquete actual = paqueteExistente(id);
        validarSinSolicitudEnEspera(actual.getId(), "eliminar el paquete");
        quitarDeEstructuras(actual);
        historial.push(new OperacionHistorial(TipoOperacion.ELIMINACION, actual.getId(), actual,
                "Eliminación del paquete " + actual.getId()));
        return actual.copiar();
    }

    /** Todos los paquetes en orden de registro (copias). */
    public ListaDoblementeEnlazada<Paquete> listarPaquetes() {
        return copiarLista(paquetes);
    }

    public int totalPaquetes() {
        return paquetes.size();
    }

    // ---- Recorridos del árbol de clasificación (prioridad, peso, id) ----

    /** Preorden: raíz, izquierdo, derecho. */
    public ListaDoblementeEnlazada<Paquete> recorridoPreorden() {
        return copiarLista(arbolPaquetes.preorden());
    }

    /** Inorden: paquetes clasificados por prioridad (ALTA primero), luego peso y luego id. */
    public ListaDoblementeEnlazada<Paquete> recorridoInorden() {
        return copiarLista(arbolPaquetes.inorden());
    }

    /** Postorden: izquierdo, derecho, raíz. */
    public ListaDoblementeEnlazada<Paquete> recorridoPostorden() {
        return copiarLista(arbolPaquetes.postorden());
    }

    public int alturaArbol() {
        return arbolPaquetes.altura();
    }

    // =====================================================================
    // 2. HISTORIAL Y DESHACER
    // =====================================================================

    /** Historial de la más reciente a la más antigua, sin modificar la pila. */
    public ListaDoblementeEnlazada<OperacionHistorial> consultarHistorial() {
        ListaDoblementeEnlazada<OperacionHistorial> lista = new ListaDoblementeEnlazada<>();
        historial.recorrer(lista::insertarFinal);
        return lista;
    }

    public boolean hayOperacionesParaDeshacer() {
        return !historial.isEmpty();
    }

    /**
     * Deshace la última operación registrada, restaurando el paquete a como
     * estaba antes en las tres estructuras (lista, tabla hash y árbol).
     * Si no se puede deshacer, la operación se queda en la pila.
     * @return la operación que se deshizo.
     */
    public OperacionHistorial deshacerUltimaOperacion() {
        if (historial.isEmpty()) {
            throw new IllegalStateException("No hay operaciones para deshacer.");
        }
        OperacionHistorial ultima = historial.peek();     // se revisa antes de sacarla
        String id = ultima.getIdPaquete();
        validarSinSolicitudEnEspera(id, "deshacer una operación del paquete");

        Paquete actual = indicePaquetes.get(id);
        switch (ultima.getTipo()) {
            case REGISTRO:
                // Deshacer un registro = quitar el paquete
                if (actual == null) {
                    throw new IllegalStateException("Inconsistencia: el paquete " + id + " ya no existe.");
                }
                quitarDeEstructuras(actual);
                break;

            case MODIFICACION:
            case CAMBIO_ESTADO:
                // Deshacer un cambio = volver a los valores anteriores
                if (actual == null) {
                    throw new IllegalStateException("Inconsistencia: el paquete " + id + " ya no existe.");
                }
                reemplazarDatos(actual, ultima.getPaqueteAnterior());
                break;

            case ELIMINACION:
                // Deshacer una eliminación = volver a insertar el paquete
                if (actual != null) {
                    throw new IllegalStateException("Ya existe otro paquete con id " + id + ".");
                }
                agregarEnEstructuras(ultima.getPaqueteAnterior());
                break;

            default:
                throw new IllegalStateException("Tipo de operación desconocido.");
        }
        historial.pop();
        return ultima;
    }

    // =====================================================================
    // 3. SOLICITUDES DE ENVÍO
    // =====================================================================

    /**
     * Registra una solicitud de envío para un paquete PENDIENTE.
     * @param urgente true = cola de prioridad; false = cola normal.
     */
    public SolicitudEnvio registrarSolicitud(String idPaquete, boolean urgente) {
        Paquete paquete = paqueteExistente(idPaquete);
        if (solicitudesEnEspera.containsKey(paquete.getId())) {
            throw new IllegalStateException("El paquete " + paquete.getId()
                    + " ya tiene una solicitud de envío en espera.");
        }
        if (paquete.getEstado() != EstadoEnvio.PENDIENTE) {
            throw new IllegalStateException("Solo se puede solicitar el envío de un paquete PENDIENTE (está "
                    + paquete.getEstado() + ").");
        }

        contadorSolicitudes++;
        contadorLlegada++;
        String idSolicitud = String.format("SOL-%04d", contadorSolicitudes);
        SolicitudEnvio solicitud = new SolicitudEnvio(idSolicitud, paquete, urgente, contadorLlegada);

        if (urgente) {
            solicitudesUrgentes.enqueue(solicitud);
        } else {
            solicitudesNormales.enqueue(solicitud);
        }
        solicitudesEnEspera.put(paquete.getId(), solicitud);
        return copiarSolicitud(solicitud);
    }

    /** Atiende la siguiente solicitud normal (FIFO): el paquete pasa a EN_TRANSITO. */
    public SolicitudEnvio procesarSiguienteNormal() {
        if (solicitudesNormales.isEmpty()) {
            throw new IllegalStateException("No hay solicitudes normales en espera.");
        }
        SolicitudEnvio solicitud = solicitudesNormales.dequeue();
        enviosNormalesProcesados++;
        return despachar(solicitud);
    }

    /** Atiende la siguiente solicitud urgente (mayor prioridad; empate = primero en llegar). */
    public SolicitudEnvio procesarSiguienteUrgente() {
        if (solicitudesUrgentes.isEmpty()) {
            throw new IllegalStateException("No hay solicitudes urgentes en espera.");
        }
        SolicitudEnvio solicitud = solicitudesUrgentes.dequeue();
        enviosUrgentesProcesados++;
        return despachar(solicitud);
    }

    /** @return copia de la siguiente solicitud normal, o null si no hay. */
    public SolicitudEnvio verSiguienteNormal() {
        return solicitudesNormales.isEmpty() ? null : copiarSolicitud(solicitudesNormales.peek());
    }

    /** @return copia de la siguiente solicitud urgente, o null si no hay. */
    public SolicitudEnvio verSiguienteUrgente() {
        return solicitudesUrgentes.isEmpty() ? null : copiarSolicitud(solicitudesUrgentes.peek());
    }

    /** Solicitudes normales en espera, en orden de atención. */
    public ListaDoblementeEnlazada<SolicitudEnvio> listarSolicitudesNormales() {
        ListaDoblementeEnlazada<SolicitudEnvio> lista = new ListaDoblementeEnlazada<>();
        solicitudesNormales.recorrer(s -> lista.insertarFinal(copiarSolicitud(s)));
        return lista;
    }

    /** Solicitudes urgentes en espera, en orden de atención. */
    public ListaDoblementeEnlazada<SolicitudEnvio> listarSolicitudesUrgentes() {
        ListaDoblementeEnlazada<SolicitudEnvio> lista = new ListaDoblementeEnlazada<>();
        solicitudesUrgentes.recorrer(s -> lista.insertarFinal(copiarSolicitud(s)));
        return lista;
    }

    // =====================================================================
    // 4. RED DE DISTRIBUCIÓN Y RUTAS
    // =====================================================================

    public CentroDistribucion registrarCentro(String id, String nombre, String ciudad) {
        CentroDistribucion centro = new CentroDistribucion(id, nombre, ciudad);  // valida campos
        red.agregarCentro(centro);                                             // valida duplicados
        return centro;
    }

    /** Registra una ruta de ida y vuelta entre dos centros (distancia > 0, sin duplicados). */
    public void registrarRuta(String idOrigen, String idDestino, double distancia) {
        red.agregarConexion(normalizarId(idOrigen), normalizarId(idDestino), distancia);
    }

    public boolean existeCentro(String id) {
        return red.existeCentro(normalizarId(id));
    }

    public CentroDistribucion buscarCentro(String id) {
        return red.obtenerCentro(normalizarId(id));
    }

    public ListaDoblementeEnlazada<CentroDistribucion> listarCentros() {
        return red.obtenerCentros();
    }

    public ListaDoblementeEnlazada<Arista> consultarRutasDesde(String idCentro) {
        return red.obtenerVecinos(normalizarId(idCentro));
    }

    /** Ruta más corta entre dos centros (Dijkstra). */
    public ResultadoRuta calcularRutaMasCorta(String idOrigen, String idDestino) {
        return Dijkstra.calcularRuta(red, normalizarId(idOrigen), normalizarId(idDestino));
    }

    /**
     * Ruta más corta para un paquete, usando su origen y destino como ids de
     * centros de distribución.
     */
    public ResultadoRuta calcularRutaPaquete(String idPaquete) {
        Paquete paquete = paqueteExistente(idPaquete);
        if (!red.existeCentro(paquete.getOrigen()) || !red.existeCentro(paquete.getDestino())) {
            throw new IllegalArgumentException("El origen (" + paquete.getOrigen() + ") o el destino ("
                    + paquete.getDestino() + ") del paquete no es un centro registrado.");
        }
        return Dijkstra.calcularRuta(red, paquete.getOrigen(), paquete.getDestino());
    }

    /** Muestra la red con las listas de adyacencia. */
    public String describirRed() {
        return red.toString();
    }

    /**
     * Todas las rutas registradas, cada una UNA sola vez.
     * En la red de ida y vuelta, A-B aparece en la lista de A y en la de B;
     * solo se toma desde el centro con el id menor.
     */
    public ListaDoblementeEnlazada<Ruta> listarRutas() {
        ListaDoblementeEnlazada<Ruta> rutas = new ListaDoblementeEnlazada<>();
        CentroDistribucion[] centros = red.obtenerCentros().aArreglo(CentroDistribucion[]::new);
        for (CentroDistribucion centro : centros) {
            Arista[] aristas = red.obtenerVecinos(centro.getId()).aArreglo(Arista[]::new);
            for (Arista a : aristas) {
                if (red.isDirigido() || centro.getId().compareTo(a.getDestino().getId()) < 0) {
                    rutas.insertarFinal(new Ruta(centro.getId(), a.getDestino().getId(), a.getDistancia()));
                }
            }
        }
        return rutas;
    }

    // =====================================================================
    // 5. ORDENAMIENTO
    // =====================================================================

    /**
     * Devuelve los paquetes ordenados (copias) sin alterar el orden de registro.
     */
    public Paquete[] obtenerPaquetesOrdenados(AlgoritmoOrden algoritmo, CriterioOrden criterio) {
        if (algoritmo == null) {
            throw new IllegalArgumentException("Debe indicar el algoritmo de ordenamiento.");
        }
        Paquete[] arreglo = copiarLista(paquetes).aArreglo(Paquete[]::new);
        switch (algoritmo) {
            case INSERCION:
                Ordenamientos.ordenamientoInsercion(arreglo, ComparadoresPaquete.segun(criterio));
                break;
            case SELECCION:
                Ordenamientos.ordenamientoSeleccion(arreglo, ComparadoresPaquete.segun(criterio));
                break;
            default:
                Ordenamientos.quickSort(arreglo, ComparadoresPaquete.segun(criterio));
                break;
        }
        return arreglo;
    }

    // =====================================================================
    // 6. ESTADÍSTICAS
    // =====================================================================

    public EstadisticasSistema obtenerEstadisticas() {
        EstadisticasSistema e = new EstadisticasSistema();

        // ---- Paquetes: un solo recorrido de la lista ----
        int pendientes = 0, enTransito = 0, entregados = 0, cancelados = 0;
        int alta = 0, media = 0, baja = 0;
        Paquete[] todos = paquetes.aArreglo(Paquete[]::new);
        for (Paquete p : todos) {
            switch (p.getEstado()) {
                case PENDIENTE:   pendientes++; break;
                case EN_TRANSITO: enTransito++; break;
                case ENTREGADO:   entregados++; break;
                default:          cancelados++; break;
            }
            switch (p.getPrioridad()) {
                case ALTA:  alta++; break;
                case MEDIA: media++; break;
                default:    baja++; break;
            }
        }
        e.setTotalPaquetes(todos.length);
        e.setPendientes(pendientes);
        e.setEnTransito(enTransito);
        e.setEntregados(entregados);
        e.setCancelados(cancelados);
        e.setPrioridadAlta(alta);
        e.setPrioridadMedia(media);
        e.setPrioridadBaja(baja);

        // ---- Solicitudes ----
        e.setSolicitudesNormalesPendientes(solicitudesNormales.size());
        e.setSolicitudesUrgentesPendientes(solicitudesUrgentes.size());
        e.setEnviosNormalesProcesados(enviosNormalesProcesados);
        e.setEnviosUrgentesProcesados(enviosUrgentesProcesados);

        // ---- Red ----
        double total = 0, minima = 0, maxima = 0;
        Ruta[] rutas = listarRutas().aArreglo(Ruta[]::new);
        for (int i = 0; i < rutas.length; i++) {
            double d = rutas[i].getDistancia();
            if (i == 0 || d < minima) {
                minima = d;
            }
            if (i == 0 || d > maxima) {
                maxima = d;
            }
            total += d;
        }
        e.setTotalCentros(red.numeroCentros());
        e.setTotalRutas(rutas.length);
        e.setDistanciaTotal(total);
        e.setDistanciaPromedio(rutas.length == 0 ? 0 : total / rutas.length);
        e.setRutaMasCorta(minima);
        e.setRutaMasLarga(maxima);
        return e;
    }

    // =====================================================================
    // 7. RESTAURACIÓN (uso exclusivo de la capa de persistencia)
    // =====================================================================
    //
    // Al cargar desde archivo los paquetes ya tienen su estado y las
    // solicitudes su número de llegada: no deben registrarse como operaciones
    // nuevas en el historial. Por seguridad, estos métodos solo funcionan en
    // un sistema RECIÉN CREADO (historial vacío); así nunca se mezclan con
    // operaciones que se pudieran deshacer.

    /** Agrega un paquete tal como estaba guardado (con su estado), sin historial. */
    public void restaurarPaquete(Paquete paquete) {
        validarSistemaNuevo();
        if (paquete == null) {
            throw new IllegalArgumentException("El paquete no puede ser nulo.");
        }
        if (indicePaquetes.containsKey(paquete.getId())) {
            throw new IllegalArgumentException("Paquete duplicado: '" + paquete.getId() + "'.");
        }
        agregarEnEstructuras(paquete.copiar());
    }

    /** Vuelve a encolar una solicitud guardada, conservando su id y orden de llegada. */
    public void restaurarSolicitud(String idSolicitud, String idPaquete, boolean urgente, long ordenLlegada) {
        validarSistemaNuevo();
        Paquete paquete = paqueteExistente(idPaquete);
        if (solicitudesEnEspera.containsKey(paquete.getId())) {
            throw new IllegalStateException("El paquete " + paquete.getId() + " tiene más de una solicitud.");
        }
        if (paquete.getEstado() != EstadoEnvio.PENDIENTE) {
            throw new IllegalStateException("El paquete " + paquete.getId()
                    + " tiene solicitud en espera pero no está PENDIENTE.");
        }
        if (existeIdSolicitud(idSolicitud)) {
            throw new IllegalArgumentException("Solicitud duplicada: '" + idSolicitud + "'.");
        }
        SolicitudEnvio solicitud = new SolicitudEnvio(idSolicitud, paquete, urgente, ordenLlegada);
        if (urgente) {
            solicitudesUrgentes.enqueue(solicitud);
        } else {
            solicitudesNormales.enqueue(solicitud);
        }
        solicitudesEnEspera.put(paquete.getId(), solicitud);
        // Los contadores nunca deben quedar por detrás de lo ya usado
        if (ordenLlegada > contadorLlegada) {
            contadorLlegada = ordenLlegada;
        }
        int numero = numeroDeSolicitud(solicitud.getIdSolicitud());
        if (numero > contadorSolicitudes) {
            contadorSolicitudes = numero;
        }
    }

    /**
     * Restaura los contadores. Nunca los deja por debajo de lo que ya usan las
     * solicitudes restauradas (evita ids u órdenes de llegada repetidos).
     */
    public void restaurarContadores(int contadorSolicitudes, long contadorLlegada,
                                    int enviosNormalesProcesados, int enviosUrgentesProcesados) {
        validarSistemaNuevo();
        if (contadorSolicitudes < 0 || contadorLlegada < 0
                || enviosNormalesProcesados < 0 || enviosUrgentesProcesados < 0) {
            throw new IllegalArgumentException("Los contadores no pueden ser negativos.");
        }
        this.contadorSolicitudes = Math.max(this.contadorSolicitudes, contadorSolicitudes);
        this.contadorLlegada = Math.max(this.contadorLlegada, contadorLlegada);
        this.enviosNormalesProcesados = enviosNormalesProcesados;
        this.enviosUrgentesProcesados = enviosUrgentesProcesados;
    }

    public int getContadorSolicitudes() {
        return contadorSolicitudes;
    }

    public long getContadorLlegada() {
        return contadorLlegada;
    }

    // =====================================================================
    // AUXILIARES PRIVADOS (aquí se garantiza la sincronización)
    // =====================================================================

    /** Inserta el paquete en las tres estructuras de paquetes. */
    private void agregarEnEstructuras(Paquete paquete) {
        paquetes.insertarFinal(paquete);
        indicePaquetes.put(paquete.getId(), paquete);
        arbolPaquetes.insertar(paquete);
    }

    /** Quita el paquete de las tres estructuras de paquetes. */
    private void quitarDeEstructuras(Paquete paquete) {
        paquetes.eliminar(paquete);
        indicePaquetes.remove(paquete.getId());
        arbolPaquetes.eliminar(paquete);
    }

    /**
     * Copia los datos de 'nuevos' en el paquete real.
     * El árbol se ordena por prioridad y peso: si esos campos cambian, el nodo
     * quedaría en un lugar incorrecto. Por eso se saca del árbol ANTES de
     * cambiarlo (mientras su posición sigue siendo válida) y se vuelve a
     * insertar DESPUÉS. La lista y la tabla hash guardan el mismo objeto, así
     * que se actualizan solas.
     */
    private void reemplazarDatos(Paquete real, Paquete nuevos) {
        arbolPaquetes.eliminar(real);
        real.setRemitente(nuevos.getRemitente());
        real.setDestinatario(nuevos.getDestinatario());
        real.setOrigen(nuevos.getOrigen());
        real.setDestino(nuevos.getDestino());
        real.setPeso(nuevos.getPeso());
        real.setPrioridad(nuevos.getPrioridad());
        real.setEstado(nuevos.getEstado());
        arbolPaquetes.insertar(real);
    }

    /** Cambia el estado guardando antes una copia para poder deshacer. */
    private void aplicarCambioEstado(Paquete paquete, EstadoEnvio nuevoEstado) {
        Paquete anterior = paquete.copiar();
        paquete.setEstado(nuevoEstado);   // el estado no afecta el orden del árbol
        historial.push(new OperacionHistorial(TipoOperacion.CAMBIO_ESTADO, paquete.getId(), anterior,
                "Estado de " + paquete.getId() + ": " + anterior.getEstado() + " -> " + nuevoEstado));
    }

    /** Despacha una solicitud ya sacada de su cola. */
    private SolicitudEnvio despachar(SolicitudEnvio solicitud) {
        Paquete paquete = solicitud.getPaquete();
        solicitudesEnEspera.remove(paquete.getId());
        aplicarCambioEstado(paquete, EstadoEnvio.EN_TRANSITO);
        return copiarSolicitud(solicitud);
    }

    private static boolean esTransicionValida(EstadoEnvio actual, EstadoEnvio nuevo) {
        switch (actual) {
            case PENDIENTE:
                return nuevo == EstadoEnvio.EN_TRANSITO || nuevo == EstadoEnvio.CANCELADO;
            case EN_TRANSITO:
                return nuevo == EstadoEnvio.ENTREGADO || nuevo == EstadoEnvio.CANCELADO;
            default:
                return false;   // ENTREGADO y CANCELADO son estados finales
        }
    }

    private Paquete paqueteExistente(String id) {
        Paquete paquete = indicePaquetes.get(normalizarId(id));
        if (paquete == null) {
            throw new IllegalArgumentException("No existe un paquete con id '" + id + "'.");
        }
        return paquete;
    }

    private void validarSinSolicitudEnEspera(String idPaquete, String accion) {
        SolicitudEnvio solicitud = solicitudesEnEspera.get(idPaquete);
        if (solicitud != null) {
            throw new IllegalStateException("No se puede " + accion + " " + idPaquete
                    + ": tiene la solicitud " + solicitud.getIdSolicitud() + " en espera.");
        }
    }

    private void validarSistemaNuevo() {
        if (!historial.isEmpty()) {
            throw new IllegalStateException("Solo se pueden restaurar datos en un sistema recién creado.");
        }
    }

    private boolean existeIdSolicitud(String idSolicitud) {
        if (idSolicitud == null) {
            return false;
        }
        String buscado = idSolicitud.trim();
        // Arreglo de 1 posición: una lambda no puede modificar una variable local simple
        boolean[] encontrado = {false};
        solicitudesNormales.recorrer(s -> encontrado[0] |= s.getIdSolicitud().equals(buscado));
        solicitudesUrgentes.recorrer(s -> encontrado[0] |= s.getIdSolicitud().equals(buscado));
        return encontrado[0];
    }

    /** Número de una solicitud con formato "SOL-0007" (7); 0 si tiene otro formato. */
    private static int numeroDeSolicitud(String idSolicitud) {
        if (idSolicitud.startsWith("SOL-")) {
            try {
                return Integer.parseInt(idSolicitud.substring(4));
            } catch (NumberFormatException e) {
                return 0;
            }
        }
        return 0;
    }

    private static String normalizarId(String id) {
        if (id == null || id.trim().isEmpty()) {
            throw new IllegalArgumentException("El id no puede estar vacío.");
        }
        return id.trim();
    }

    private static ListaDoblementeEnlazada<Paquete> copiarLista(ListaDoblementeEnlazada<Paquete> origen) {
        ListaDoblementeEnlazada<Paquete> copia = new ListaDoblementeEnlazada<>();
        origen.recorrer(p -> copia.insertarFinal(p.copiar()));
        return copia;
    }

    private static SolicitudEnvio copiarSolicitud(SolicitudEnvio s) {
        return new SolicitudEnvio(s.getIdSolicitud(), s.getPaquete().copiar(),
                s.isEsPrioritaria(), s.getOrdenLlegada());
    }
}
