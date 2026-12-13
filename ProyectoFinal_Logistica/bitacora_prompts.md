# Bitácora de Prompts - Proyecto Final (Logística)

## Prompt 1: Arquitectura y Modelos Base
- **Prompt enviado:**
  > Lee el archivo CLAUDE.md de esta carpeta antes de escribir código. Vamos a construir el proyecto paso a paso. Para este Primer Paso (Arquitectura y Modelos), crea la estructura de paquetes en `src/` (`modelo`, `estructuras`, `algoritmos`, `servicios`, `persistencia`, `ui`) y las clases base en `modelo` (`Prioridad`, `EstadoEnvio`, `Paquete`, `CentroDistribucion`, `SolicitudEnvio`, `OperacionHistorial`) con encapsulamiento, validaciones y compilación con `javac`.
- **Respuesta de la IA:**
  Creó la estructura de carpetas en `src/`, agregó `.gitignore` para excluir `bin/` y `*.class`, implementó las 6 clases/enums del paquete `modelo` con sus validaciones y verificó la compilación sin errores con `javac`.
- **Modificaciones / Revisión:**
  Se verificó que no se importara ninguna clase de Java Collections Framework y que las clases compilaran limpiamente.
- **Justificación de decisiones:**
  Se separó el proyecto en capas/paquetes para desacoplar la lógica de negocio de la interfaz de usuario, y se usaron `enum` para `Prioridad` y `EstadoEnvio` para evitar valores inválidos o inconsistencias en los estados.

  ## Prompt 2: Estructuras de Datos Lineales
- **Prompt enviado:**
  > Implementación desde cero con genéricos `<T>` en `src/estructuras/` de `ListaDoblementeEnlazada<T>`, `Pila<T>`, `Cola<T>` y `ColaPrioridad<T>` (con desempate estricto FIFO por orden de llegada), validando casos borde y compilando en `bin/`.
- **Respuesta de la IA:**
  Creó los nodos internos, excepciones personalizadas, un comparador propio y las 4 estructuras lineales sin usar Java Collections Framework; compiló en `bin/` y probó casos borde.
- **Modificaciones / Revisión:**
  Se verificó que `ColaPrioridad` mantenga el orden de llegada cuando dos solicitudes tienen la misma prioridad y que no haya imports de `java.util` prohibidos.
- **Justificación de decisiones:**
  Se usó lista doblemente enlazada para facilitar inserciones/eliminaciones de paquetes, pila (LIFO) para revertir modificaciones, cola (FIFO) para solicitudes normales y cola de prioridad para envíos urgentes.

  ## Prompt 3: Estructuras de Datos No Lineales
- **Prompt enviado:**
  > Implementación desde cero en `src/estructuras/` de `ArbolBinarioBusqueda<T>` (con recorridos preorden, inorden y postorden), `TablaHash<K, V>` (función hash propia, resolución de colisiones y rehashing) y `GrafoPonderado` (listas de adyacencia propias sin duplicados ni distancias <= 0), compilando en `bin/`.
- **Respuesta de la IA:**
  Creó `ArbolBinarioBusqueda`, `NodoArbol`, `TablaHash`, `NodoHash`, `GrafoPonderado`, `Vertice` y `Arista` apoyándose en `ListaDoblementeEnlazada` y `Comparador<T>` propios, validando duplicados y compilando sin errores.
- **Modificaciones / Revisión:**
  Se verificó que `obtenerVecinos` y `obtenerCentros` devuelvan copias para proteger el grafo de modificaciones externas, y se revisó que el grafo sea no dirigido por defecto (con opción a dirigido).
- **Justificación de decisiones:**
  Se usó ABB para clasificar paquetes y generar recorridos ordenados, Tabla Hash para búsquedas por ID en tiempo promedio O(1), y listas de adyacencia en el grafo por ser más eficientes en memoria para redes de distribución dispersas.

  ## Prompt 4: Algoritmos de Ruta Más Corta y Ordenamiento
- **Prompt enviado:**
  > Implementación desde cero en `src/algoritmos/` de `Dijkstra` (con `ResultadoRuta`, usando nuestra `ColaPrioridad` y `TablaHash` propias) y `Ordenamientos` (`ordenamientoInsercion`, `ordenamientoSeleccion` y `quickSort` genéricos con `Comparador<T>`), validando casos borde y compilando con `javac -Xlint:all`.
- **Respuesta de la IA:**
  Creó `Dijkstra.java`, `ResultadoRuta.java` y `Ordenamientos.java`. Probó Dijkstra en grafos con rutas directas, escalas y nodos desconectados, y validó los 3 ordenamientos sobre 300 arreglos (aleatorios, ordenados, invertidos y con repetidos).
- **Modificaciones / Revisión:**
  Se verificó que QuickSort use pivote central con partición de Hoare para evitar desbordamiento de pila con elementos repetidos, y que Inserción mantenga estabilidad en empates.
- **Justificación de decisiones:**
  Se implementó Dijkstra con cola de prioridad propia para calcular rutas óptimas sobre pesos positivos, y los tres algoritmos de ordenamiento para comparar enfoques cuadráticos simples (Inserción/Selección) frente a divide y vencerás (QuickSort).

  ## Prompt 5: Lógica de Negocio e Integración de Estructuras
- **Prompt enviado:**
  > Implementación en `src/servicios/` de `SistemaLogistica` y clases de apoyo para integrar y mantener sincronizadas las 7 estructuras de datos (paquetes, historial con deshacer, colas normal y prioritaria, red de centros con Dijkstra, ordenamientos y estadísticas), compilando con `javac -Xlint:all`.
- **Respuesta de la IA:**
  Creó `SistemaLogistica`, `EstadisticasSistema`, `ComparadoresPaquete`, `CriterioOrden` y `AlgoritmoOrden`. Centralizó altas/bajas para mantener sincronizadas lista, tabla hash y árbol, y validó el sistema con pruebas de flujo completo y 4,000 operaciones aleatorias.
- **Modificaciones / Revisión:**
  Se revisaron las reglas de negocio (bloqueo de edición en estados finales `ENTREGADO`/`CANCELADO`, re-inserción en el ABB al modificar un paquete para mantener el orden, y protección devolviendo copias hacia afuera).
- **Justificación de decisiones:**
  Centralizar la sincronización en métodos privados evita inconsistencias entre estructuras, y validar los cambios sobre una copia antes de aplicarlos garantiza que un dato inválido no corrompa el estado del sistema.

  ## Prompt 6: Persistencia en Archivos y Menú de Consola
- **Prompt enviado:**
  > Implementación de `PersistenciaArchivos` en `src/persistencia/` (guardar y cargar el estado completo en archivos de texto plano) e interfaz de consola en `src/ui/` (`Main`, `MenuConsola`, `LectorConsola`) con las 14 opciones obligatorias más Salir, validación robusta de `Scanner` y compilación con `javac -Xlint:all`.
- **Respuesta de la IA:**
  Creó `PersistenciaArchivos.java` (exportando/importando 6 archivos `.csv` en `datos/` con escritura segura mediante `.tmp` y carga atómica ante archivos dañados), agregó `Ruta.java` y métodos de restauración en `SistemaLogistica`, e implementó el menú completo con validación de entradas y aviso de cambios sin guardar.
- **Modificaciones / Revisión:**
  Se verificó que los únicos imports de `java.util` sean `Scanner` y `java.util.function`, y que se probaran 16 escenarios de archivos corruptos y sesiones completas de guardado/carga sin pérdida de datos.
- **Justificación de decisiones:**
  Usar guardado atómico con archivos temporales y carga "todo o nada" evita dejar la base de datos a medias ante un fallo; además, separar `LectorConsola` y `MenuConsola` mantiene la interfaz desacoplada de la lógica de negocio.

  ## Prompt 7: Datos Mínimos y 10 Casos de Prueba
- **Prompt enviado:**
  > Generación de archivos `.csv` precargados en `datos/` cumpliendo los mínimos obligatorios (50 paquetes, 10 centros, 15 conexiones, 20 solicitudes normales y 15 prioritarias) y creación de `src/pruebas/CasosDePrueba.java` con 10 casos de prueba ejecutables que validen cada módulo y compilen con `javac -Xlint:all`.
- **Respuesta de la IA:**
  Generó los archivos en `datos/` con 60 paquetes, 11 centros (10 conectados y Cancún sin rutas para probar el caso "sin ruta"), 16 rutas, 20 solicitudes normales y 15 prioritarias. Creó `CasosDePrueba.java` con 10 pruebas independientes que pasaron al 100% sin modificar los archivos originales.
- **Modificaciones / Revisión:**
  Se verificó que los datos cargaran correctamente desde la opción 14 del menú real, que las solicitudes prioritarias se atendieran en orden estricto (ALTA > MEDIA > BAJA + FIFO) y que la prueba de persistencia limpiara su carpeta temporal al terminar.
- **Justificación de decisiones:**
  Generar los datos pasando por `SistemaLogistica` y `PersistenciaArchivos` garantizó consistencia total desde el origen, e incluir un centro desconectado permitió validar el manejo de grafos no conexos en Dijkstra.

  ## Prompt 8: Auditoría Final, Análisis Big O y Documentación
- **Prompt enviado:**
  > Auditoría estricta de `src/` para descartar cualquier uso de Java Collections Framework, compilación limpia con `javac -Xlint:all`, re-ejecución de `CasosDePrueba` y generación de documentación en `docs/` (`analisis_complejidad_big_o.md`, `documentacion_tecnica_y_uml.md` con UML en Mermaid, y `manual_usuario.md`).
- **Respuesta de la IA:**
  Verificó que no existan colecciones de `java.util` en las 43 clases, confirmó 10/10 en pruebas y generó los 3 documentos en `docs/`, validando los comandos de PowerShell/CMD y el renderizado del diagrama UML de 41 clases en Mermaid.
- **Modificaciones / Revisión:**
  Se verificó que el análisis Big O refleje la implementación real (inserción O(n) en `ColaPrioridad` con lista ordenada, Dijkstra en O(E²) por esa misma cola, y ABB sin balancear de altura 13 con los datos de prueba).
- **Justificación de decisiones:**
  Documentar las complejidades reales de cada estructura (en lugar de teóricas genéricas) y añadir una guía de decisiones de diseño prepara el proyecto para una defensa técnica transparente y precisa.