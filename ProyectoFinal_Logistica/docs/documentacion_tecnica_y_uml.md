# Documentación técnica y diagrama UML

**Proyecto Final – Sistema Inteligente de Logística y Distribución**
Estructuras de Datos · Universidad del Pedregal

---

## 1. Resumen

Sistema de consola en **Java 21 (POO)** que administra paquetes, solicitudes de envío y una red de centros de distribución. Implementa **desde cero**, sin usar el Java Collections Framework:

- **7 estructuras de datos genéricas**: lista doblemente enlazada, pila, cola, cola de prioridad, árbol binario de búsqueda, tabla hash y grafo ponderado.
- **4 algoritmos**: Inserción, Selección, QuickSort y Dijkstra.

| Requisito | Dónde se cumple |
|---|---|
| Administración de paquetes | `ListaDoblementeEnlazada` + `TablaHash` + `ArbolBinarioBusqueda` en `SistemaLogistica` |
| Historial y deshacer | `Pila<OperacionHistorial>` |
| Solicitudes normales (FIFO) | `Cola<SolicitudEnvio>` |
| Envíos urgentes (prioridad + desempate por llegada) | `ColaPrioridad<SolicitudEnvio>` |
| Clasificación y recorridos | `ArbolBinarioBusqueda<Paquete>` (preorden, inorden, postorden) |
| Búsqueda por identificador | `TablaHash<String, Paquete>` con función hash propia, encadenamiento y rehashing |
| Red de distribución y ruta más corta | `GrafoPonderado` + `Dijkstra` |
| Ordenamientos | `Ordenamientos` (Inserción, Selección, QuickSort) con `Comparador<T>` propio |

---

## 2. Arquitectura por paquetes

```mermaid
flowchart TD
    UI["ui<br/>Main · MenuConsola · LectorConsola"]
    PRU["pruebas<br/>CasosDePrueba"]
    PER["persistencia<br/>PersistenciaArchivos · PersistenciaException"]
    SER["servicios<br/>SistemaLogistica · EstadisticasSistema · Ruta<br/>ComparadoresPaquete · AlgoritmoOrden · CriterioOrden"]
    ALG["algoritmos<br/>Dijkstra · Ordenamientos · ResultadoRuta"]
    EST["estructuras<br/>7 estructuras + nodos + Comparador"]
    MOD["modelo<br/>Paquete · CentroDistribucion · SolicitudEnvio<br/>OperacionHistorial · Prioridad · EstadoEnvio"]

    UI --> SER
    UI --> PER
    PRU --> SER
    PRU --> PER
    PER --> SER
    SER --> ALG
    SER --> EST
    ALG --> EST
    ALG --> MOD
    EST --> MOD
    SER --> MOD
```

Las flechas indican "usa a". **Las dependencias solo van hacia abajo**: el modelo no conoce a las estructuras, las estructuras no conocen al servicio y nadie conoce a la interfaz.

| Paquete | Responsabilidad | Regla de diseño |
|---|---|---|
| `modelo` | Entidades del dominio con encapsulamiento y validaciones | Cada setter valida; un objeto nunca queda en estado inválido |
| `estructuras` | Las 7 estructuras genéricas y sus nodos | Los nodos son **package-private**: nadie fuera del paquete puede manipular los enlaces |
| `algoritmos` | Ordenamientos y Dijkstra | Clases utilitarias con métodos estáticos y constructor privado |
| `servicios` | Toda la lógica de negocio | `SistemaLogistica` es el **único** punto de entrada para modificar datos |
| `persistencia` | Guardar y cargar en archivos CSV | Solo usa la API pública del servicio |
| `ui` | Menú de consola | **Sin lógica de negocio**: pide datos, llama al servicio y muestra resultados |
| `pruebas` | 10 casos de prueba ejecutables | No modifica `datos/` |

---

## 3. Cómo se sincronizan las estructuras

`SistemaLogistica` mantiene **tres vistas** de los mismos paquetes:

```mermaid
flowchart LR
    P(("Objeto Paquete<br/>PKG-001"))
    L["ListaDoblementeEnlazada<br/>orden de registro"] --> P
    H["TablaHash<br/>id → paquete (O(1))"] --> P
    A["ArbolBinarioBusqueda<br/>prioridad, peso, id"] --> P
```

1. **Un solo objeto, tres referencias.** La lista, la tabla hash y el árbol guardan el **mismo** objeto `Paquete`; no hay copias que se puedan desfasar.
2. **Altas y bajas centralizadas.** Todo pasa por dos métodos privados:
   - `agregarEnEstructuras(p)`: inserta en lista + tabla + árbol.
   - `quitarDeEstructuras(p)`: elimina de lista + tabla + árbol.
3. **Modificaciones y el árbol.** El árbol se ordena por prioridad y peso. Si esos campos cambiaran con el paquete dentro del árbol, el nodo quedaría en una posición incorrecta. Por eso `reemplazarDatos(real, nuevos)`:
   1. **saca** el paquete del árbol mientras su posición todavía es válida,
   2. copia los datos nuevos,
   3. lo **vuelve a insertar**.

   La lista y la tabla hash no necesitan cambios porque guardan el mismo objeto.
4. **Actualización atómica.** Antes de tocar el paquete real se aplican los cambios sobre una **copia**. Si algún dato es inválido (por ejemplo, peso negativo), se lanza la excepción y no se modifica nada.
5. **Encapsulamiento hacia afuera.** Todas las consultas (`buscarPaquete`, `listarPaquetes`, recorridos, solicitudes) devuelven **copias**. La interfaz no puede modificar un paquete sin pasar por el servicio.
6. **Historial para deshacer.** Antes de cada modificación se guarda en la `Pila` una `OperacionHistorial` con una **copia** del estado anterior. Para deshacer se revisa el tope con `peek()`; solo si la operación se puede deshacer se aplica y se hace `pop()`. Si falla, la operación se queda en la pila.

| Operación registrada | Cómo se deshace |
|---|---|
| `REGISTRO` | `quitarDeEstructuras` |
| `MODIFICACION` / `CAMBIO_ESTADO` | `reemplazarDatos` con el estado anterior (incluye reubicarlo en el árbol) |
| `ELIMINACION` | `agregarEnEstructuras` con el estado anterior |

7. **Solicitudes.** Una tabla hash `idPaquete → solicitud` registra qué paquetes tienen una solicitud en espera, para impedir solicitudes duplicadas y aplicar las reglas de negocio.

### Reglas de negocio

| Regla | Motivo |
|---|---|
| Los IDs de paquete y de centro son únicos | Evitar inconsistencias en la tabla hash y en el grafo |
| Estados: `PENDIENTE → EN_TRANSITO → ENTREGADO`; `PENDIENTE` o `EN_TRANSITO → CANCELADO` | `ENTREGADO` y `CANCELADO` son finales |
| Solo un paquete `PENDIENTE` puede solicitar envío, y solo una solicitud a la vez | Evitar envíos duplicados |
| Un paquete con solicitud en espera **no se puede** modificar, eliminar ni deshacer | Cambiar su prioridad desordenaría la cola de prioridad |
| Procesar un envío pasa el paquete a `EN_TRANSITO` y queda en el historial | Deshacerlo lo regresa a `PENDIENTE` sin volver a encolarlo |
| Las distancias de las rutas deben ser > 0 y no se permiten rutas duplicadas ni de un centro a sí mismo | Requisito de Dijkstra y consistencia del grafo |

### Manejo de errores

| Excepción | Significado | Quién la maneja |
|---|---|---|
| `IllegalArgumentException` | Dato inválido o inexistente (ID vacío, peso ≤ 0, ID duplicado…) | `MenuConsola` muestra el mensaje y continúa |
| `IllegalStateException` | La operación no está permitida ahora (estado final, solicitud en espera…) | `MenuConsola` |
| `EstructuraVaciaException` | Sacar o consultar algo de una estructura vacía | El servicio verifica antes; el menú tiene una red de seguridad |
| `IndexOutOfBoundsException` | Índice fuera de rango en la lista | Uso interno |
| `PersistenciaException` (verificada) | Archivo faltante, dañado o inconsistente; indica archivo y línea | `MenuConsola` (el compilador obliga a manejarla) |

---

## 4. Decisiones de diseño clave (para la defensa técnica)

**¿Por qué un `Comparador<T>` propio y no `java.util.Comparator`?**
La documentación oficial de Java indica que `Comparator` *"is a member of the Java Collections Framework"*. Para cumplir la restricción al 100% se creó una interfaz funcional equivalente: `comparar(a, b)` es negativo si `a` va antes, cero si son equivalentes y positivo si va después.

**¿Por qué las estructuras no implementan `Iterable`?**
`Iterable` necesita `java.util.Iterator`, que también pertenece al Collections Framework. En su lugar, cada estructura ofrece `recorrer(Consumer<T>)` y `aArreglo(...)`.

**¿Qué se usa de `java.util`?**
Solo `java.util.Scanner`, para leer de la consola, y `java.util.function` (`Consumer`, `Predicate`, `IntFunction`), que son interfaces funcionales del lenguaje y no colecciones. La auditoría del Paso 8 lo verificó con búsquedas en todo `src/`.

**¿Por qué la cola de prioridad es una lista ordenada y no un heap?**
- `dequeue` es O(1) y `enqueue` O(n).
- El desempate FIFO es automático: el nuevo elemento se coloca **después** de todos los de prioridad mayor o igual.
- Además, el comparador de solicitudes desempata explícitamente por `ordenLlegada`.

Un heap insertaría en O(log n), pero necesitaría un contador extra para el desempate. Ver `analisis_complejidad_big_o.md`.

**¿Por qué el árbol manda los empates a la derecha?**
Para poder clasificar elementos con la misma clave. Si se ordena solo por peso, varios paquetes pueden pesar lo mismo, y el inorden los devuelve en orden de inserción. En el sistema el criterio es prioridad, luego peso y luego ID, así que nunca hay dos claves idénticas. Para eliminar un elemento concreto se usa `equals()`: el ID decide la identidad y el comparador decide la ubicación.

**¿Por qué la tabla hash usa capacidades primas y factor de carga 0.75?**
- Con el método del módulo, un número primo reparte mejor las claves que una potencia de 2.
- 0.75 es el equilibrio clásico entre memoria y longitud de las cadenas.
- El rehashing reutiliza los nodos existentes, sin crear nodos nuevos.

**¿Por qué el grafo guarda los vértices en una tabla hash y además en una lista?**
- La tabla da búsqueda O(1) por ID.
- La lista conserva el orden de registro para mostrar los centros de forma estable.

El grafo es no dirigido porque una carretera se recorre en ambos sentidos.

**¿Cómo funciona Dijkstra aquí?**
- Distancias, predecesores y visitados se guardan en tablas hash propias.
- Usa nuestra `ColaPrioridad` con inserción "perezosa": las entradas viejas se descartan al salir.
- Se detiene en cuanto saca el destino de la cola.
- Si no hay camino, devuelve `existeRuta = false` en lugar de lanzar una excepción.

**¿Por qué QuickSort usa el pivote del medio y la partición de Hoare?**
- El pivote del medio evita el peor caso O(n²) con datos ya ordenados o en orden inverso.
- Hoare divide en partes parecidas aunque haya muchos elementos iguales.

**¿Cómo evita la persistencia dejar datos corruptos?**
- **Guardar**: primero escribe archivos `.tmp` y solo si todos salieron bien reemplaza los anteriores.
- **Cargar**: construye un `SistemaLogistica` **nuevo**; el actual solo se reemplaza si todo cargó sin errores.
- Los textos con `;`, `\` o saltos de línea se escapan.
- El historial de deshacer **no** se guarda: pertenece a la sesión de trabajo, y los métodos `restaurar*` solo funcionan en un sistema recién creado.

---

## 5. Diagrama de clases UML

Notación: `+` público, `-` privado, `~` de paquete, `$` estático. Los genéricos se escriben `Clase~T~`. Se muestran todos los atributos y los métodos principales; los getters, setters y `toString()` triviales se omiten en algunas clases para que el diagrama sea legible.

```mermaid
classDiagram
    direction LR

    %% ======================= MODELO =======================
    namespace modelo {
        class Prioridad {
            <<enumeration>>
            ALTA
            MEDIA
            BAJA
            -int nivel
            +getNivel() int
        }
        class EstadoEnvio {
            <<enumeration>>
            PENDIENTE
            EN_TRANSITO
            ENTREGADO
            CANCELADO
        }
        class Paquete {
            -String id
            -String remitente
            -String destinatario
            -String origen
            -String destino
            -double peso
            -Prioridad prioridad
            -EstadoEnvio estado
            +Paquete(id, remitente, destinatario, origen, destino, peso, prioridad)
            +copiar() Paquete
            +getId() String
            +setPeso(double peso) void
            +setPrioridad(Prioridad p) void
            +setEstado(EstadoEnvio e) void
            +equals(Object o) boolean
            +hashCode() int
        }
        class CentroDistribucion {
            -String id
            -String nombre
            -String ciudad
            +getId() String
            +getNombre() String
            +getCiudad() String
            +equals(Object o) boolean
        }
        class SolicitudEnvio {
            -String idSolicitud
            -Paquete paquete
            -boolean esPrioritaria
            -long ordenLlegada
            +getIdSolicitud() String
            +getPaquete() Paquete
            +isEsPrioritaria() boolean
            +getOrdenLlegada() long
        }
        class OperacionHistorial {
            -TipoOperacion tipo
            -String idPaquete
            -Paquete paqueteAnterior
            -String descripcion
            -LocalDateTime fechaHora
            +getTipo() TipoOperacion
            +getIdPaquete() String
            +getPaqueteAnterior() Paquete
        }
        class TipoOperacion {
            <<enumeration>>
            REGISTRO
            MODIFICACION
            CAMBIO_ESTADO
            ELIMINACION
        }
    }

    %% ===================== ESTRUCTURAS =====================
    namespace estructuras {
        class Comparador~T~ {
            <<interface>>
            +comparar(T a, T b) int
        }
        class EstructuraVaciaException {
            +EstructuraVaciaException(String mensaje)
        }
        class Nodo~T~ {
            -T dato
            -Nodo~T~ siguiente
        }
        class NodoDoble~T~ {
            -T dato
            -NodoDoble~T~ anterior
            -NodoDoble~T~ siguiente
        }
        class NodoArbol~T~ {
            -T dato
            -NodoArbol~T~ izquierdo
            -NodoArbol~T~ derecho
            ~esHoja() boolean
        }
        class NodoHash~K,V~ {
            -K clave
            -V valor
            -NodoHash~K,V~ siguiente
        }
        class ListaDoblementeEnlazada~T~ {
            -NodoDoble~T~ cabeza
            -NodoDoble~T~ cola
            -int tamanio
            +insertarInicio(T dato) void
            +insertarFinal(T dato) void
            +eliminarSi(Predicate~T~ condicion) T
            +eliminar(T valor) boolean
            +eliminarEn(int indice) T
            +buscar(Predicate~T~ condicion) T
            +contiene(T valor) boolean
            +obtener(int indice) T
            +obtenerPrimero() T
            +obtenerUltimo() T
            +recorrer(Consumer~T~ accion) void
            +recorrerInverso(Consumer~T~ accion) void
            +aArreglo(IntFunction generador) T[]
            +size() int
            +isEmpty() boolean
            -nodoEn(int indice) NodoDoble~T~
            -desenlazar(NodoDoble~T~ nodo) void
        }
        class Pila~T~ {
            -Nodo~T~ tope
            -int tamanio
            +push(T dato) void
            +pop() T
            +peek() T
            +recorrer(Consumer~T~ accion) void
            +aArreglo() Object[]
            +size() int
            +isEmpty() boolean
        }
        class Cola~T~ {
            -Nodo~T~ frente
            -Nodo~T~ fin
            -int tamanio
            +enqueue(T dato) void
            +dequeue() T
            +peek() T
            +recorrer(Consumer~T~ accion) void
            +size() int
            +isEmpty() boolean
        }
        class ColaPrioridad~T~ {
            -Comparador~T~ comparador
            -Nodo~T~ frente
            -int tamanio
            +ColaPrioridad(Comparador~T~ comparador)
            +enqueue(T dato) void
            +dequeue() T
            +peek() T
            +recorrer(Consumer~T~ accion) void
            +size() int
            +isEmpty() boolean
        }
        class ArbolBinarioBusqueda~T~ {
            -Comparador~T~ comparador
            -NodoArbol~T~ raiz
            -int tamanio
            +insertar(T dato) void
            +buscar(T clave) T
            +buscarIguales(T clave) ListaDoblementeEnlazada~T~
            +contiene(T dato) boolean
            +eliminar(T dato) boolean
            +minimo() T
            +maximo() T
            +preorden() ListaDoblementeEnlazada~T~
            +inorden() ListaDoblementeEnlazada~T~
            +postorden() ListaDoblementeEnlazada~T~
            +altura() int
            +size() int
        }
        class TablaHash~K,V~ {
            -int CAPACIDAD_INICIAL$
            -double FACTOR_CARGA_MAXIMO$
            -NodoHash~K,V~[] cubetas
            -int tamanio
            +put(K clave, V valor) V
            +get(K clave) V
            +remove(K clave) V
            +containsKey(K clave) boolean
            +size() int
            +claves() ListaDoblementeEnlazada~K~
            +valores() ListaDoblementeEnlazada~V~
            +factorDeCarga() double
            +contarColisiones() int
            -calcularHash(K clave) int
            -indice(K clave, int capacidad) int
            -rehash() void
        }
        class Arista {
            -CentroDistribucion destino
            -double distancia
            +getDestino() CentroDistribucion
            +getDistancia() double
        }
        class Vertice {
            -CentroDistribucion centro
            -ListaDoblementeEnlazada~Arista~ adyacentes
            ~buscarArista(String idDestino) Arista
        }
        class GrafoPonderado {
            -TablaHash~String,Vertice~ vertices
            -ListaDoblementeEnlazada~Vertice~ ordenRegistro
            -boolean dirigido
            -int numeroRutas
            +agregarCentro(CentroDistribucion c) void
            +existeCentro(String id) boolean
            +obtenerCentro(String id) CentroDistribucion
            +obtenerCentros() ListaDoblementeEnlazada~CentroDistribucion~
            +agregarConexion(String origen, String destino, double distancia) void
            +existeConexion(String origen, String destino) boolean
            +obtenerDistancia(String origen, String destino) double
            +obtenerVecinos(String id) ListaDoblementeEnlazada~Arista~
            +numeroCentros() int
            +numeroRutas() int
            +isDirigido() boolean
        }
    }

    %% ===================== ALGORITMOS =====================
    namespace algoritmos {
        class Dijkstra {
            <<utility>>
            +calcularRuta(GrafoPonderado g, String origen, String destino)$ ResultadoRuta
        }
        class Entrada {
            -String idCentro
            -double distancia
        }
        class ResultadoRuta {
            -CentroDistribucion origen
            -CentroDistribucion destino
            -ListaDoblementeEnlazada~CentroDistribucion~ ruta
            -double distanciaTotal
            -boolean existeRuta
            +getRuta() ListaDoblementeEnlazada~CentroDistribucion~
            +getDistanciaTotal() double
            +isExisteRuta() boolean
            +getNumeroTramos() int
        }
        class Ordenamientos {
            <<utility>>
            +ordenamientoInsercion(T[] arreglo, Comparador~T~ c)$ void
            +ordenamientoSeleccion(T[] arreglo, Comparador~T~ c)$ void
            +quickSort(T[] arreglo, Comparador~T~ c)$ void
            -particionar(T[] arreglo, int inicio, int fin, Comparador~T~ c)$ int
        }
    }

    %% ===================== SERVICIOS =====================
    namespace servicios {
        class SistemaLogistica {
            -ListaDoblementeEnlazada~Paquete~ paquetes
            -TablaHash~String,Paquete~ indicePaquetes
            -ArbolBinarioBusqueda~Paquete~ arbolPaquetes
            -Pila~OperacionHistorial~ historial
            -Cola~SolicitudEnvio~ solicitudesNormales
            -ColaPrioridad~SolicitudEnvio~ solicitudesUrgentes
            -TablaHash~String,SolicitudEnvio~ solicitudesEnEspera
            -GrafoPonderado red
            -long contadorLlegada
            -int contadorSolicitudes
            +registrarPaquete(...) Paquete
            +buscarPaquete(String id) Paquete
            +actualizarPaquete(...) Paquete
            +cambiarEstado(String id, EstadoEnvio e) Paquete
            +eliminarPaquete(String id) Paquete
            +listarPaquetes() ListaDoblementeEnlazada~Paquete~
            +recorridoPreorden() ListaDoblementeEnlazada~Paquete~
            +recorridoInorden() ListaDoblementeEnlazada~Paquete~
            +recorridoPostorden() ListaDoblementeEnlazada~Paquete~
            +consultarHistorial() ListaDoblementeEnlazada~OperacionHistorial~
            +deshacerUltimaOperacion() OperacionHistorial
            +registrarSolicitud(String idPaquete, boolean urgente) SolicitudEnvio
            +procesarSiguienteNormal() SolicitudEnvio
            +procesarSiguienteUrgente() SolicitudEnvio
            +registrarCentro(String id, String nombre, String ciudad) CentroDistribucion
            +registrarRuta(String origen, String destino, double distancia) void
            +listarRutas() ListaDoblementeEnlazada~Ruta~
            +calcularRutaMasCorta(String origen, String destino) ResultadoRuta
            +obtenerPaquetesOrdenados(AlgoritmoOrden a, CriterioOrden c) Paquete[]
            +obtenerEstadisticas() EstadisticasSistema
            +restaurarPaquete(Paquete p) void
            +restaurarSolicitud(...) void
            +restaurarContadores(...) void
            -agregarEnEstructuras(Paquete p) void
            -quitarDeEstructuras(Paquete p) void
            -reemplazarDatos(Paquete real, Paquete nuevos) void
        }
        class ComparadoresPaquete {
            <<utility>>
            +POR_PESO$ Comparador~Paquete~
            +POR_PRIORIDAD$ Comparador~Paquete~
            +POR_ID$ Comparador~Paquete~
            +CLASIFICACION$ Comparador~Paquete~
            +SOLICITUDES_URGENTES$ Comparador~SolicitudEnvio~
            +segun(CriterioOrden c)$ Comparador~Paquete~
        }
        class EstadisticasSistema {
            -int totalPaquetes
            -int pendientes
            -int enTransito
            -int entregados
            -int cancelados
            -int prioridadAlta
            -int solicitudesNormalesPendientes
            -int solicitudesUrgentesPendientes
            -int totalCentros
            -int totalRutas
            -double distanciaTotal
            -double distanciaPromedio
            +getTotalPaquetes() int
            +getDistanciaPromedio() double
        }
        class Ruta {
            -String idOrigen
            -String idDestino
            -double distancia
        }
        class AlgoritmoOrden {
            <<enumeration>>
            INSERCION
            SELECCION
            QUICKSORT
        }
        class CriterioOrden {
            <<enumeration>>
            PESO
            PRIORIDAD
            ID
        }
    }

    %% ==================== PERSISTENCIA ====================
    namespace persistencia {
        class PersistenciaArchivos {
            -Path carpeta
            +guardar(SistemaLogistica s) void
            +cargar() SistemaLogistica
            +existenDatosGuardados() boolean
            +getRutaCarpeta() String
            -leerLineas(String archivo, String encabezado) String[]
            -dividirCampos(String linea, int esperados, String archivo, int numero)$ String[]
            -unirCampos(String... campos)$ String
        }
        class PersistenciaException {
            +PersistenciaException(String mensaje)
        }
    }

    %% ========================= UI =========================
    namespace ui {
        class Main {
            +main(String[] args)$ void
        }
        class MenuConsola {
            -LectorConsola lector
            -PersistenciaArchivos persistencia
            -SistemaLogistica sistema
            -boolean cambiosSinGuardar
            +iniciar() void
            -ejecutarOpcion(int opcion) boolean
        }
        class LectorConsola {
            -Scanner scanner
            +leerTexto(String mensaje) String
            +leerTextoOpcional(String mensaje) String
            +leerEntero(String mensaje, int min, int max) int
            +leerDecimalPositivo(String mensaje) double
            +leerPrioridad(String mensaje) Prioridad
            +leerEstado(String mensaje) EstadoEnvio
            +confirmar(String mensaje) boolean
        }
        class EntradaTerminadaException
    }

    %% ======================= PRUEBAS =======================
    namespace pruebas {
        class CasosDePrueba {
            +main(String[] args)$ void
        }
    }

    %% ===================== RELACIONES =====================
    %% Modelo
    Paquete --> Prioridad
    Paquete --> EstadoEnvio
    SolicitudEnvio --> "1" Paquete
    OperacionHistorial --> TipoOperacion
    OperacionHistorial --> "0..1" Paquete : paqueteAnterior (copia)

    %% Estructuras: composición con sus nodos
    ListaDoblementeEnlazada *-- NodoDoble
    Pila *-- Nodo
    Cola *-- Nodo
    ColaPrioridad *-- Nodo
    ArbolBinarioBusqueda *-- NodoArbol
    TablaHash *-- NodoHash
    ColaPrioridad --> Comparador
    ArbolBinarioBusqueda --> Comparador
    ArbolBinarioBusqueda ..> ListaDoblementeEnlazada : devuelve recorridos
    TablaHash ..> ListaDoblementeEnlazada : claves y valores
    GrafoPonderado *-- Vertice
    GrafoPonderado --> TablaHash : id a vértice
    GrafoPonderado --> ListaDoblementeEnlazada : orden de registro
    Vertice *-- Arista : adyacentes
    Vertice --> CentroDistribucion
    Arista --> CentroDistribucion
    RuntimeException <|-- EstructuraVaciaException

    %% Algoritmos
    Dijkstra ..> GrafoPonderado
    Dijkstra ..> ColaPrioridad
    Dijkstra ..> TablaHash
    Dijkstra *-- Entrada
    Dijkstra ..> ResultadoRuta : crea
    ResultadoRuta --> CentroDistribucion
    Ordenamientos ..> Comparador

    %% Servicios
    SistemaLogistica *-- ListaDoblementeEnlazada : paquetes
    SistemaLogistica *-- TablaHash : índice y solicitudes en espera
    SistemaLogistica *-- ArbolBinarioBusqueda : clasificación
    SistemaLogistica *-- Pila : historial
    SistemaLogistica *-- Cola : solicitudes normales
    SistemaLogistica *-- ColaPrioridad : solicitudes urgentes
    SistemaLogistica *-- GrafoPonderado : red
    SistemaLogistica --> "*" Paquete
    SistemaLogistica --> "*" SolicitudEnvio
    SistemaLogistica --> "*" OperacionHistorial
    SistemaLogistica ..> Dijkstra
    SistemaLogistica ..> Ordenamientos
    SistemaLogistica ..> ComparadoresPaquete
    SistemaLogistica ..> EstadisticasSistema : crea
    SistemaLogistica ..> Ruta : crea
    SistemaLogistica ..> AlgoritmoOrden
    SistemaLogistica ..> CriterioOrden
    ComparadoresPaquete ..> Comparador : crea instancias

    %% Persistencia
    PersistenciaArchivos ..> SistemaLogistica : guarda / reconstruye
    PersistenciaArchivos ..> PersistenciaException : lanza
    Exception <|-- PersistenciaException

    %% UI y pruebas
    Main ..> MenuConsola : crea
    Main ..> LectorConsola : crea
    MenuConsola --> SistemaLogistica
    MenuConsola --> PersistenciaArchivos
    MenuConsola --> LectorConsola
    LectorConsola ..> EntradaTerminadaException : lanza
    RuntimeException <|-- EntradaTerminadaException
    CasosDePrueba ..> SistemaLogistica
    CasosDePrueba ..> PersistenciaArchivos
```

### Lectura del diagrama

| Símbolo | Significado | Ejemplo |
|---|---|---|
| `*--` composición | La parte no existe sin el todo | `SistemaLogistica` crea y posee sus 7 estructuras; cada estructura posee sus nodos |
| `-->` asociación | Guarda una referencia como atributo | `SolicitudEnvio --> Paquete` |
| `..>` dependencia | La usa sin guardarla como atributo | `SistemaLogistica ..> Dijkstra` |
| `<\|--` herencia | Extiende a otra clase | `RuntimeException <\|-- EstructuraVaciaException` |

> Para ver el diagrama renderizado: GitHub, VS Code (con una extensión de Mermaid) o https://mermaid.live
