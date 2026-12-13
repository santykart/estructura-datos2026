# Análisis de complejidad (Big O)

**Proyecto Final – Sistema Inteligente de Logística y Distribución**
Estructuras de Datos · Universidad del Pedregal

Este documento analiza la complejidad **temporal** (mejor, promedio y peor caso) y **espacial** de las 7 estructuras de datos y los 4 algoritmos del proyecto, **tal como están implementados** en `src/estructuras` y `src/algoritmos` (no la versión "de libro" de cada estructura).

## Notación usada

| Símbolo | Significado |
|---|---|
| `n` | Número de elementos guardados en la estructura |
| `h` | Altura del árbol binario de búsqueda (`log₂ n` ≤ `h` ≤ `n`) |
| `m` | Número de cubetas (capacidad) de la tabla hash |
| `V` | Número de vértices del grafo (centros de distribución) |
| `E` | Número de aristas del grafo (rutas) |
| `g` | Grado de un vértice (cantidad de rutas que salen de un centro) |
| `L` | Longitud de una clave `String` (para calcular su hash) |
| `k` | Cantidad de elementos que cumplen una condición o tienen la misma clave |

> **Espacio auxiliar** = memoria extra que usa la operación, además de la propia estructura.
> **Espacio de la estructura** = memoria total para guardar `n` elementos.

---

## 1. Estructuras de datos

### 1.1 `ListaDoblementeEnlazada<T>`

Nodos `NodoDoble` con referencias `anterior` y `siguiente`, más referencias a `cabeza` y `cola` y un contador `tamanio`.

| Operación | Mejor | Promedio | Peor | Espacio aux. | Comentario |
|---|---|---|---|---|---|
| `insertarInicio` / `insertarFinal` | O(1) | O(1) | O(1) | O(1) | Se usan `cabeza` y `cola`; no se recorre la lista |
| `buscar(condición)` / `contiene` | O(1) | O(n) | O(n) | O(1) | Búsqueda secuencial desde la cabeza |
| `eliminarSi(condición)` / `eliminar(valor)` | O(1) | O(n) | O(n) | O(1) | O(n) para encontrarlo + **O(1) para desenlazarlo** (ventaja de la lista doble: no hace falta buscar el nodo anterior) |
| `obtener(i)` / `eliminarEn(i)` | O(1) | O(n) | O(n/2) = O(n) | O(1) | Empieza por el extremo **más cercano**: recorre como máximo la mitad de la lista |
| `obtenerPrimero` / `obtenerUltimo` | O(1) | O(1) | O(1) | O(1) | |
| `size` / `isEmpty` | O(1) | O(1) | O(1) | O(1) | Se lleva un contador |
| `recorrer` / `recorrerInverso` | O(n) | O(n) | O(n) | O(1) | |
| `aArreglo` | O(n) | O(n) | O(n) | O(n) | Crea un arreglo nuevo |
| `limpiar` | O(1) | O(1) | O(1) | O(1) | El recolector de basura libera los nodos |

**Espacio de la estructura:** O(n). Cada nodo guarda el dato y 2 referencias.

### 1.2 `Pila<T>` (historial / deshacer)

Lista enlazada simple con referencia al `tope`.

| Operación | Mejor | Promedio | Peor | Espacio aux. |
|---|---|---|---|---|
| `push` | O(1) | O(1) | O(1) | O(1) |
| `pop` | O(1) | O(1) | O(1) | O(1) |
| `peek` / `size` / `isEmpty` | O(1) | O(1) | O(1) | O(1) |
| `recorrer` (consultar historial **sin destruir** la pila) | O(n) | O(n) | O(n) | O(1) |
| `aArreglo` | O(n) | O(n) | O(n) | O(n) |

**Espacio de la estructura:** O(n).

### 1.3 `Cola<T>` (solicitudes normales, FIFO)

Lista enlazada simple con referencias a `frente` (de donde se saca) y `fin` (donde se agrega).

| Operación | Mejor | Promedio | Peor | Espacio aux. |
|---|---|---|---|---|
| `enqueue` | O(1) | O(1) | O(1) | O(1) |
| `dequeue` | O(1) | O(1) | O(1) | O(1) |
| `peek` / `size` / `isEmpty` | O(1) | O(1) | O(1) | O(1) |
| `recorrer` / `aArreglo` | O(n) | O(n) | O(n) | O(1) / O(n) |

**Espacio de la estructura:** O(n). Gracias a la referencia `fin`, agregar no necesita recorrer la cola.

### 1.4 `ColaPrioridad<T>` (envíos urgentes)

**Detalle de implementación:** es una **lista enlazada que siempre se mantiene ordenada** (no es un montículo/heap). Cada elemento nuevo se coloca **después de todos los que tienen prioridad mayor o igual**; por eso, en un empate, el que llegó antes sale primero (desempate FIFO).

| Operación | Mejor | Promedio | Peor | Espacio aux. | Comentario |
|---|---|---|---|---|---|
| `enqueue` | O(1) | O(n) | O(n) | O(1) | Mejor caso: el nuevo tiene prioridad **estrictamente mayor** que el frente. Peor caso: es de la prioridad más baja y recorre toda la lista |
| `dequeue` | O(1) | O(1) | O(1) | O(1) | El de mayor prioridad siempre está en el frente |
| `peek` / `size` / `isEmpty` | O(1) | O(1) | O(1) | O(1) | |
| `recorrer` / `aArreglo` | O(n) | O(n) | O(n) | O(1) / O(n) | Ya devuelve los elementos en orden de atención |

**Espacio de la estructura:** O(n).

**Comparación con un montículo binario (heap):**

| | Lista ordenada (nuestra) | Heap binario |
|---|---|---|
| Insertar | O(n) | O(log n) |
| Sacar el mayor | **O(1)** | O(log n) |
| Desempate por orden de llegada | **Automático** (inserción estable) | Necesita un contador extra en cada elemento |
| Recorrer en orden de atención sin destruirla | **O(n)** | O(n log n) (hay que ordenar una copia) |

Se eligió la lista ordenada porque es más fácil de explicar, garantiza el desempate FIFO sin datos extra y, con el volumen del proyecto (decenas de solicitudes), la diferencia práctica es despreciable. Además, el comparador `SOLICITUDES_URGENTES` desempata también por `ordenLlegada`, así que el orden es correcto aunque los datos se carguen desde archivo en cualquier orden.

### 1.5 `ArbolBinarioBusqueda<T>` (clasificación de paquetes)

**Detalles de implementación:**
- **No está balanceado** (no es AVL ni rojo-negro): su altura `h` depende del orden en que llegan los datos.
- Los empates (clave igual según el comparador) van al **subárbol derecho**: `izquierdo < nodo <= derecho`.
- Inserción, eliminación, recorridos y `altura` son **recursivos**; `buscar`, `contiene`, `minimo` y `maximo` son iterativos.
- En el sistema se clasifica por **prioridad, luego peso y luego ID**. Como el ID es único, nunca hay dos paquetes con la misma clave completa.

| Operación | Mejor | Promedio | Peor | Espacio aux. | Comentario |
|---|---|---|---|---|---|
| `insertar` | O(1) | O(log n) | O(n) | O(h) | Recursión de profundidad `h` |
| `buscar` / `contiene` | O(1) | O(log n) | O(n) | O(1) | Iterativos |
| `buscarIguales(clave)` | O(h) | O(log n + k) | O(n) | O(h + k) | `k` = elementos con esa clave |
| `eliminar` | O(log n) | O(log n) | O(n) | O(h) | `contiene` + eliminación recursiva. Con 2 hijos se reemplaza por el **sucesor inorden** (mínimo del subárbol derecho) |
| `minimo` / `maximo` | O(1) | O(log n) | O(n) | O(1) | El nodo más a la izquierda o a la derecha |
| `preorden` / `inorden` / `postorden` | O(n) | O(n) | O(n) | O(n) | O(h) de pila de recursión + O(n) de la lista resultado |
| `altura` | O(n) | O(n) | O(n) | O(h) | Visita todos los nodos |
| `size` / `isEmpty` | O(1) | O(1) | O(1) | O(1) | Se lleva un contador |

**Espacio de la estructura:** O(n).

**¿Por qué el peor caso es O(n)?** Si los paquetes llegan ya ordenados según el criterio, cada uno queda como hijo derecho del anterior y el árbol se convierte en una "lista". Con los datos de prueba (60 paquetes) la altura medida es **13**; lo ideal sería alrededor de 6 (`⌈log₂ 61⌉`). La diferencia se debe a que el primer criterio, la prioridad, solo tiene 3 valores, lo que desbalancea el árbol. Un árbol AVL garantizaría O(log n), pero queda fuera del alcance de la materia.

### 1.6 `TablaHash<K, V>` (búsqueda por ID)

**Detalles de implementación:**
- **Función hash propia** para `String`: polinomial, `h = 31·h + carácter`. Índice = `(h & 0x7FFFFFFF) % m`.
- **Capacidad siempre prima** (inicia en 11), porque con el módulo un número primo reparte mejor las claves.
- **Colisiones por encadenamiento**: cada cubeta es una lista enlazada de `NodoHash`.
- **Rehashing** cuando el factor de carga `n/m` supera **0.75**: la capacidad crece al siguiente primo de aproximadamente `2m` y se reubican todos los nodos (reutilizando los mismos nodos).

| Operación | Mejor | Promedio | Peor | Espacio aux. | Comentario |
|---|---|---|---|---|---|
| Calcular hash de un `String` | O(L) | O(L) | O(L) | O(1) | Recorre los caracteres de la clave (en el proyecto `L` ≈ 7, prácticamente constante) |
| `put` | O(1) | O(1) | O(n) | O(1) | Peor caso: todas las claves caen en la misma cubeta |
| `put` que provoca **rehash** | — | O(1) amortizado | O(n) | O(m) | El rehash cuesta O(n + m), pero ocurre cada vez que el tamaño se duplica, así que repartido entre todas las inserciones es O(1) |
| `get` / `containsKey` | O(1) | O(1) | O(n) | O(1) | |
| `remove` | O(1) | O(1) | O(n) | O(1) | |
| `size` / `isEmpty` | O(1) | O(1) | O(1) | O(1) | |
| `claves` / `valores` / `contarColisiones` | O(n + m) | O(n + m) | O(n + m) | O(n) | Se recorren todas las cubetas |

**Espacio de la estructura:** O(n + m). Como la tabla solo crece cuando `n` supera `0.75·m`, y entonces apenas duplica `m`, la capacidad se mantiene proporcional a `n` (como máximo unas 2.7 cubetas por elemento, salvo la capacidad inicial de 11). En la práctica es O(n).

**Por qué el promedio es O(1):** con factor de carga ≤ 0.75, cada cadena tiene en promedio menos de 1 elemento. Con los 1000 paquetes de prueba del Paso 3, la tabla terminó con 1597 cubetas y un factor de carga de 0.63.

### 1.7 `GrafoPonderado` (red de centros de distribución)

**Detalles de implementación:**
- **Listas de adyacencia**: cada `Vertice` tiene una `ListaDoblementeEnlazada<Arista>`.
- Los vértices se guardan en una **`TablaHash<String, Vertice>`** (búsqueda por ID en O(1)) **y** en una **`ListaDoblementeEnlazada<Vertice>`** (para listarlos en el orden en que se registraron).
- **No dirigido** por defecto: la ruta A–B se guarda en A y en B.

| Operación | Mejor | Promedio | Peor | Espacio aux. | Comentario |
|---|---|---|---|---|---|
| `agregarCentro` | O(1) | O(1) | O(V) | O(1) | `existeCentro` + `put` en la tabla + insertar al final de la lista |
| `existeCentro` / `obtenerCentro` | O(1) | O(1) | O(V) | O(1) | Tabla hash |
| `existeConexion` / `obtenerDistancia` | O(1) | O(g) | O(g) | O(1) | Recorre la lista de adyacencia del origen |
| `agregarConexion` | O(1) | O(g) | O(g) | O(1) | Verifica que no esté duplicada (O(g)) + 2 inserciones O(1) |
| `obtenerVecinos` | O(g) | O(g) | O(g) | O(g) | Devuelve una **copia** para proteger el grafo |
| `obtenerCentros` | O(V) | O(V) | O(V) | O(V) | Copia |
| `numeroCentros` / `numeroRutas` | O(1) | O(1) | O(1) | O(1) | |
| `toString` (mostrar la red) | O(V + E) | O(V + E) | O(V + E) | O(V + E) | |

**Espacio de la estructura:** O(V + E). En el grafo no dirigido cada ruta ocupa 2 aristas. Las listas de adyacencia son mejores que una matriz de adyacencia (O(V²)) porque la red es **dispersa**: 11 centros y 16 rutas, de 55 posibles.

---

## 2. Algoritmos

### 2.1 Ordenamiento por Inserción (`Ordenamientos.ordenamientoInsercion`)

Toma cada elemento y lo "inserta" en su lugar dentro de la parte izquierda ya ordenada, recorriendo una posición a la derecha los elementos **mayores** que él.

| Mejor | Promedio | Peor | Espacio | Estable |
|---|---|---|---|---|
| **O(n)** – arreglo ya ordenado | O(n²) | O(n²) – arreglo en orden inverso | O(1) | **Sí** |

- Mejor caso: cada elemento se compara solo una vez con su vecino izquierdo.
- Es **estable** porque solo recorre elementos estrictamente mayores (`> 0`), así que los empates conservan su orden.

### 2.2 Ordenamiento por Selección (`Ordenamientos.ordenamientoSeleccion`)

En cada pasada busca el **mínimo** de la parte no ordenada y lo intercambia con la primera posición de esa parte.

| Mejor | Promedio | Peor | Espacio | Estable |
|---|---|---|---|---|
| O(n²) | O(n²) | O(n²) | O(1) | No |

- Siempre hace `n(n−1)/2` comparaciones, sin importar cómo vengan los datos.
- Hace como máximo `n − 1` **intercambios** (O(n)): es el que menos escribe en el arreglo.
- No es estable: el intercambio puede saltar por encima de un elemento con la misma clave.

### 2.3 QuickSort (`Ordenamientos.quickSort`)

**Detalles de implementación:**
- **Pivote = elemento del medio**: un arreglo ya ordenado o en orden inverso produce particiones balanceadas, en lugar del peor caso clásico.
- **Partición de Hoare** (dos índices que avanzan uno hacia el otro): con muchos elementos iguales también divide en mitades parecidas. Se probó con 20 000 elementos iguales sin desbordar la pila de llamadas.

| Mejor | Promedio | Peor | Espacio (pila de recursión) | Estable |
|---|---|---|---|---|
| O(n log n) | O(n log n) | O(n²) | O(log n) promedio · O(n) peor | No |

- El peor caso O(n²) sigue siendo posible con entradas diseñadas a propósito para que el elemento del medio sea siempre el mínimo o el máximo, pero es muy improbable con datos reales.

### Resumen de ordenamientos

| Algoritmo | Mejor | Promedio | Peor | Espacio | Estable | Cuándo conviene |
|---|---|---|---|---|---|---|
| Inserción | O(n) | O(n²) | O(n²) | O(1) | Sí | Pocos datos o datos casi ordenados |
| Selección | O(n²) | O(n²) | O(n²) | O(1) | No | Cuando escribir en memoria es costoso (mínimo de intercambios) |
| QuickSort | O(n log n) | O(n log n) | O(n²) | O(log n) | No | Muchos datos en general |

Los tres validan primero que no haya elementos nulos (O(n)) y regresan de inmediato si el arreglo es nulo, vacío o de 1 elemento.

**Mediciones reales** (caso 8 de `CasosDePrueba`, 60 paquetes): con tan pocos datos los tiempos son de microsegundos y varían de una ejecución a otra (calentamiento de la JVM), así que las diferencias asintóticas solo se notan con miles de elementos.

### 2.4 Dijkstra (`Dijkstra.calcularRuta`)

**Detalles de implementación:**
- Distancias, predecesores y visitados se guardan en **3 tablas hash propias** (O(1) promedio por operación).
- La frontera es nuestra **`ColaPrioridad`** (lista ordenada) de entradas `(idCentro, distancia)`.
- **Inserción "perezosa"**: cuando se encuentra un camino más corto a un centro, se agrega una **nueva entrada** en lugar de actualizar la anterior; las entradas viejas se descartan al sacarlas porque el centro ya está visitado. Así, el número de entradas en la cola puede llegar a `E`.
- **Parada temprana**: termina en cuanto saca el destino de la cola.
- La ruta se reconstruye siguiendo los predecesores desde el destino, insertando cada centro **al inicio** de una lista: O(V).

**Conteo de operaciones (peor caso, sin parada temprana):**

| Parte | Costo |
|---|---|
| Cada vértice se visita una vez y se recorren sus aristas (incluye copiar su lista de vecinos) | O(V + E) |
| Operaciones en las tablas hash (`get`, `put`, `containsKey`) | O(V + E) en promedio |
| `dequeue` (hasta `E + 1` veces) | O(1) cada una → O(E) |
| `enqueue` (hasta `E + 1` veces), cada una recorre la lista ordenada | O(E) cada una → **O(E²)** |
| Reconstrucción de la ruta | O(V) |

| Mejor | Promedio | Peor | Espacio |
|---|---|---|---|
| O(1) – origen = destino | O((V + E) · Q) | **O(E²)** | O(V + E) |

`Q` = tamaño promedio de la cola durante la ejecución (≤ E). Con un **heap binario** el peor caso sería **O((V + E) log V)**. La diferencia solo se nota en redes grandes; para los 11 centros y 16 rutas del proyecto la cola nunca pasa de unas pocas entradas.

**Requisito del algoritmo:** todas las distancias deben ser **positivas**. `Arista` y `GrafoPonderado` rechazan distancias ≤ 0, NaN o infinitas.

---

## 3. Operaciones del sistema (`SistemaLogistica`)

Cada operación de negocio combina varias estructuras. `n` = paquetes, `q` = solicitudes en espera, `p` = operaciones en el historial.

| Operación | Estructuras involucradas | Complejidad (promedio) | Peor caso |
|---|---|---|---|
| Registrar paquete | Tabla hash (duplicado) + lista (final) + ABB + pila | **O(log n)** | O(n) (ABB degenerado) |
| Buscar paquete por ID | Tabla hash | **O(1)** | O(n) |
| Actualizar paquete | Tabla hash + ABB (sacar y reinsertar) + pila | **O(log n)** | O(n) |
| Cambiar estado | Tabla hash + pila (el estado no cambia el orden del ABB) | **O(1)** | O(n) |
| Eliminar paquete | Tabla hash + **lista (búsqueda O(n))** + ABB + pila | **O(n)** | O(n) |
| Deshacer (modificación / cambio de estado) | Pila + tabla hash + ABB | O(log n) | O(n) |
| Deshacer (registro o eliminación) | Pila + lista + tabla hash + ABB | O(n) / O(log n) | O(n) |
| Registrar solicitud normal | Tabla hash + cola | **O(1)** | O(n) |
| Registrar solicitud urgente | Tabla hash + cola de prioridad | **O(q)** | O(q) |
| Procesar envío normal o urgente | Cola o cola de prioridad + tabla hash + pila | **O(1)** | O(n) |
| Listar paquetes / recorridos del árbol | Lista o ABB (devuelven **copias**) | O(n) | O(n) |
| Ordenar paquetes | Copia a arreglo O(n) + algoritmo elegido | Según el algoritmo | Según el algoritmo |
| Ruta más corta | Grafo + Dijkstra | Ver 2.4 | O(E²) |
| Estadísticas | Lista + grafo | O(n + V + E) | O(n + V + E) |
| Guardar | Todas (lectura) | O(n + V + E + q) | O(n + V + E + q) |
| Cargar | Todas (reconstrucción) | O(n log n + V + E + q²) | O(n² + V·E + q²) |

**Notas:**
- **Eliminar es O(n)** porque la lista doble necesita encontrar el nodo (búsqueda secuencial). La tabla hash guarda el *paquete*, no el *nodo* de la lista. Guardar el nodo en la tabla haría la eliminación O(1), pero expondría los nodos fuera del paquete `estructuras`.
- **Cargar tiene el término q²** porque, al restaurar cada solicitud, se verifica que su ID no esté repetido recorriendo ambas colas (O(q)), y las urgentes se reinsertan en la cola de prioridad. Con 35 solicitudes es insignificante.
- Las consultas devuelven **copias** de los paquetes (O(n) de memoria extra al listar) para que la interfaz no pueda modificar los objetos internos y desincronizar las estructuras.

---

## 4. Resumen general

| Estructura / algoritmo | Inserción | Búsqueda | Eliminación | Recorrido | Espacio |
|---|---|---|---|---|---|
| Lista doblemente enlazada | O(1) | O(n) | O(n) (desenlace O(1)) | O(n) | O(n) |
| Pila | O(1) | — | O(1) | O(n) | O(n) |
| Cola | O(1) | — | O(1) | O(n) | O(n) |
| Cola de prioridad (lista ordenada) | O(n) | O(1) (frente) | O(1) | O(n) | O(n) |
| ABB sin balancear | O(log n) prom. · O(n) peor | O(log n) prom. · O(n) peor | O(log n) prom. · O(n) peor | O(n) | O(n) |
| Tabla hash (encadenamiento + rehash) | O(1) prom. · O(n) peor | O(1) prom. · O(n) peor | O(1) prom. · O(n) peor | O(n + m) | O(n + m) |
| Grafo ponderado (listas de adyacencia) | Vértice O(1) · Arista O(g) | Vértice O(1) · Arista O(g) | — | O(V + E) | O(V + E) |

| Algoritmo | Mejor | Promedio | Peor | Espacio |
|---|---|---|---|---|
| Inserción | O(n) | O(n²) | O(n²) | O(1) |
| Selección | O(n²) | O(n²) | O(n²) | O(1) |
| QuickSort | O(n log n) | O(n log n) | O(n²) | O(log n) |
| Dijkstra (cola de prioridad con lista ordenada) | O(1) | O((V + E)·Q) | O(E²) | O(V + E) |
