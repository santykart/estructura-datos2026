# Reglas del Proyecto Final - Sistema Inteligente de Logística y Distribución

## Contexto
Proyecto en Java (POO) para la materia de Estructuras de Datos (Tercer Semestre, Universidad del Pedregal).

## Restricciones Estrictas (OBLIGATORIAS)
1. **NO usar Java Collections Framework** (`ArrayList`, `LinkedList`, `HashMap`, `HashSet`, `Stack`, `Queue`, `PriorityQueue`, `TreeMap`, `TreeSet`, `Collections.sort`, etc.) para sustituir las estructuras de datos.
2. Implementar las **7 estructuras de datos desde cero**, usando **clases genéricas (`<T>`)** cuando corresponda:
   - Lista doblemente enlazada (Administración de paquetes)
   - Pila (Historial y reversión de acciones / deshacer última modificación)
   - Cola (Solicitudes normales)
   - Cola de prioridad (Envíos urgentes, respetando orden de llegada en empates)
   - Árbol binario de búsqueda (Clasificación y recorridos preorden, inorden, postorden)
   - Tabla hash (Búsqueda por identificador con función hash y resolución de colisiones)
   - Grafo ponderado (Red de centros de distribución + Dijkstra para ruta más corta)
3. **Algoritmos obligatorios desde cero:** Inserción, Selección, QuickSort y Dijkstra.
4. **Arquitectura:** Separar lógica de negocio e interacción con el usuario (paquetes `modelo`, `estructuras`, `algoritmos`, `servicios`, `persistencia`, `ui`).
5. **Calidad:** Validar todas las entradas, controlar excepciones, evitar IDs duplicados e inconsistencias.
6. **Compilación:** El código debe compilar sin errores usando `javac` estándar (sin dependencias externas ni frameworks).
7. **Estilo de código:** Código limpio, claro y fácil de explicar en defensa técnica. No agregar librerías innecesarias.