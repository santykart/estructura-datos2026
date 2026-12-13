# Manual de usuario

**Proyecto Final – Sistema Inteligente de Logística y Distribución**
Estructuras de Datos · Universidad del Pedregal

---

## 1. Requisitos

- **JDK 17 o superior.** El proyecto se probó con **OpenJDK 21**.
- No necesita librerías externas, Maven ni Gradle: solo `javac` y `java`.

Para verificar la versión instalada:

```powershell
java -version
```
```powershell
javac -version
```

## 2. Estructura del proyecto

```
ProyectoFinal_Logistica/
├── src/
│   ├── modelo/         Entidades (Paquete, CentroDistribucion, ...)
│   ├── estructuras/    Las 7 estructuras de datos
│   ├── algoritmos/     Inserción, Selección, QuickSort, Dijkstra
│   ├── servicios/      Lógica de negocio (SistemaLogistica)
│   ├── persistencia/   Guardar / cargar archivos
│   ├── ui/             Menú de consola (Main)
│   └── pruebas/        10 casos de prueba (CasosDePrueba)
├── datos/              Datos precargados (.csv)
├── docs/               Documentación
└── bin/                Clases compiladas (se genera al compilar)
```

> **Importante:** compila y ejecuta siempre **desde la carpeta `ProyectoFinal_Logistica`**. El programa busca la carpeta `datos/` en el directorio desde donde se ejecuta.

---

## 3. Compilar

Elige el comando según tu terminal. Todos compilan **todo** `src/` dentro de `bin/`.

**PowerShell (Windows):**
```powershell
javac -encoding UTF-8 -Xlint:all -d bin (Get-ChildItem -Recurse src -Filter *.java).FullName
```

**Símbolo del sistema / CMD (Windows):**
```bat
dir /s /b src\*.java > fuentes.txt
javac -encoding UTF-8 -Xlint:all -d bin @fuentes.txt
```
(Si la ruta del proyecto tiene espacios, usa PowerShell.)

**Git Bash, Linux o macOS:**
```bash
javac -encoding UTF-8 -Xlint:all -d bin $(find src -name "*.java")
```

La compilación correcta **no imprime nada** (ni errores ni advertencias).

- `-encoding UTF-8` es necesario porque el código tiene acentos.
- `-Xlint:all` activa todas las advertencias del compilador; es opcional.

## 4. Ejecutar

**Programa principal (menú):**
```powershell
java -cp bin ui.Main
```

**Casos de prueba:**
```powershell
java -cp bin pruebas.CasosDePrueba
```

Los casos de prueba cargan `datos/`, ejecutan las 10 pruebas e imprimen `PASÓ` o `FALLÓ` en cada una, con un resumen al final. Resultado esperado:

```
 RESUMEN: 10 PASARON, 0 FALLARON (de 10)
 Resultado: 100% de casos aprobados
```

Los casos de prueba **no modifican** `datos/`: la prueba de guardado usa una carpeta temporal que se borra al terminar. Se puede indicar otra carpeta de datos como argumento: `java -cp bin pruebas.CasosDePrueba otra_carpeta`.

---

## 5. Primeros pasos: cargar los datos precargados

1. Ejecuta `java -cp bin ui.Main`.
2. Aparece el aviso *"Hay información guardada. Use la opción 14 para cargarla."*
3. Escribe **`14`** y presiona Enter.
4. Debe aparecer:
   ```
   OK Información cargada desde: ...\ProyectoFinal_Logistica\datos
      Paquetes: 60 | Centros: 11 | Rutas: 16 | Solicitudes en espera: 35
   ```

**Datos incluidos:**

| Dato | Cantidad | Detalle |
|---|---|---|
| Paquetes | 60 | `PKG-001` a `PKG-060`. 40 pendientes, 8 en tránsito, 8 entregados, 4 cancelados |
| Centros | 11 | `CDMX`, `QRO`, `GDL`, `MTY`, `PUE`, `LEO`, `SLP`, `AGS`, `VER`, `OAX` y `CUN` (Cancún, **sin rutas**: sirve para probar "no existe ruta") |
| Rutas | 16 | Distancias aproximadas por carretera, en km |
| Solicitudes normales | 20 | En espera en la cola FIFO |
| Solicitudes prioritarias | 15 | En espera en la cola de prioridad |

Paquetes útiles para probar:
- `PKG-056` a `PKG-060`: **pendientes sin solicitud**; se pueden modificar, eliminar o solicitar su envío.
- `PKG-001` a `PKG-035`: tienen una solicitud en espera, así que **no se pueden modificar** hasta procesarla.

---

## 6. Guía del menú principal

```
 MENÚ PRINCIPAL
  1. Administración de paquetes
  2. Administración de solicitudes de envío
  3. Procesar envíos prioritarios
  4. Administración de centros de distribución
  5. Administración de rutas
  6. Calcular ruta óptima
  7. Buscar paquetes
  8. Ordenar paquetes
  9. Recorridos del árbol
 10. Consultar historial
 11. Deshacer última modificación
 12. Generar estadísticas
 13. Guardar información
 14. Cargar información
  0. Salir
```

Si junto al título aparece **`(*) hay cambios sin guardar`**, hay modificaciones que todavía no se guardaron en `datos/`.

### Opción 1 · Administración de paquetes

| Sub-opción | Qué hace | Datos que pide |
|---|---|---|
| 1. Registrar paquete | Crea un paquete en estado `PENDIENTE` | ID (único), remitente, destinatario, origen y destino (IDs de centro, ej. `CDMX`), peso en kg (> 0), prioridad (1 ALTA, 2 MEDIA, 3 BAJA) |
| 2. Actualizar paquete | **1) Actualizar datos**: deja vacío (Enter) lo que no quieras cambiar. **2) Cambiar estado** | ID del paquete y los nuevos valores |
| 3. Eliminar paquete | Lo elimina de la lista, la tabla hash y el árbol (pide confirmación) | ID |
| 4. Consultar paquete | Muestra todos sus datos y la ruta sugerida de su origen a su destino | ID |
| 5. Listar paquetes | Tabla con todos los paquetes en orden de registro | — |
| 0. Volver | Regresa al menú principal | — |

**Cambios de estado permitidos:**
`PENDIENTE → EN_TRANSITO → ENTREGADO`; `PENDIENTE` o `EN_TRANSITO → CANCELADO`.
`ENTREGADO` y `CANCELADO` son finales.

### Opción 2 · Administración de solicitudes de envío

| Sub-opción | Qué hace |
|---|---|
| 1. Registrar solicitud normal | Agrega el paquete a la **cola normal (FIFO)** |
| 2. Registrar solicitud prioritaria | Agrega el paquete a la **cola de prioridad** |
| 3. Procesar envío normal | Atiende la solicitud **más antigua** de la cola normal; el paquete pasa a `EN_TRANSITO` |
| 4. Ver solicitudes en espera | Muestra ambas colas en el orden en que serán atendidas |

Solo se puede solicitar el envío de un paquete `PENDIENTE` que no tenga ya una solicitud en espera.

### Opción 3 · Procesar envíos prioritarios

Muestra la cola de prioridad y atiende la siguiente solicitud: **primero ALTA, luego MEDIA y al final BAJA**; entre solicitudes de la misma prioridad, la que **llegó primero**. El paquete pasa a `EN_TRANSITO` y se muestra cuál sigue. Cada vez que eliges la opción se procesa **una** solicitud.

### Opción 4 · Administración de centros de distribución

| Sub-opción | Qué hace |
|---|---|
| 1. Registrar centro | Pide ID (único), nombre y ciudad |
| 2. Listar centros | Tabla de centros en orden de registro |
| 3. Consultar centro y sus rutas | Muestra el centro y sus conexiones directas con la distancia |

### Opción 5 · Administración de rutas

| Sub-opción | Qué hace |
|---|---|
| 1. Registrar ruta entre centros | Pide centro origen, centro destino y distancia en km (> 0). La ruta es de **ida y vuelta**. No se permiten rutas duplicadas ni de un centro a sí mismo |
| 2. Listar rutas | Cada ruta una sola vez, por ejemplo `CDMX <-> QRO (213.00 km)` |
| 3. Ver red completa | Las listas de adyacencia de cada centro |

### Opción 6 · Calcular ruta óptima

Muestra los centros, pide el **origen** y el **destino** y calcula la ruta más corta con **Dijkstra**.

Ejemplo con los datos precargados (origen `CDMX`, destino `MTY`):
```
  Recorrido:
    1. CDMX - Centro de Distribución Central (Ciudad de México)
    2. QRO - Centro Bajío (Querétaro)
    3. SLP - Centro Altiplano (San Luis Potosí)
    4. MTY - Centro Norte (Monterrey)
  Ruta: CDMX -> QRO -> SLP -> MTY | Distancia total: 931.00 km | Tramos: 3
```
Si eliges `CUN` como destino aparece *"No existe ruta de CDMX a CUN."*

### Opción 7 · Buscar paquetes

Búsqueda instantánea por ID usando la **tabla hash**. Ejemplo: `PKG-025`. Si no existe, lo indica.

### Opción 8 · Ordenar paquetes

1. Elige el **algoritmo**: 1) Inserción, 2) Selección, 3) QuickSort.
2. Elige el **criterio**: 1) Peso, 2) Prioridad, 3) ID.

Muestra la tabla ordenada y el tiempo que tardó en microsegundos (µs). **No altera** el orden original de registro.

### Opción 9 · Recorridos del árbol

El árbol binario de búsqueda clasifica los paquetes por **prioridad (ALTA primero), luego peso y luego ID**. Puedes elegir:
1) Preorden (raíz, izquierdo, derecho) · 2) Inorden (izquierdo, raíz, derecho = paquetes clasificados) · 3) Postorden (izquierdo, derecho, raíz) · 4) Los tres.

También muestra la altura del árbol.

### Opción 10 · Consultar historial

Lista las operaciones de la sesión (registros, modificaciones, cambios de estado y eliminaciones), de la **más reciente a la más antigua**, con fecha y hora. La primera es el tope de la pila, la que se desharía primero.

### Opción 11 · Deshacer última modificación

Muestra la última operación y pide confirmación (`s`/`n`). Al deshacerla, el paquete vuelve **exactamente** a como estaba:

| Última operación | Al deshacer |
|---|---|
| Registro | El paquete se elimina |
| Modificación o cambio de estado | Recupera sus valores anteriores |
| Eliminación | El paquete vuelve a existir |
| Procesar un envío | El paquete vuelve a `PENDIENTE` (la solicitud **no** regresa a la cola) |

No se puede deshacer una operación de un paquete que tiene una solicitud en espera.

### Opción 12 · Generar estadísticas

Muestra:
- **Paquetes**: total, pendientes, en tránsito, entregados y cancelados, y cuántos hay de prioridad ALTA, MEDIA y BAJA.
- **Solicitudes**: cuántas hay en espera y cuántos envíos se han procesado, normales y urgentes.
- **Red**: número de centros y rutas, distancia total, promedio, ruta más corta y ruta más larga.

### Opción 13 · Guardar información

Guarda todo en `datos/`. Si ya hay información guardada, pide confirmación para **sobrescribirla**.

> **Consejo:** si sobrescribes los datos precargados y quieres recuperarlos, ejecuta `git checkout -- datos/` en la carpeta del proyecto.

### Opción 14 · Cargar información

Carga los datos de `datos/`. Si tienes cambios sin guardar, pide confirmación porque se perderán.
- Si un archivo falta o está dañado, se muestra el **archivo y la línea** con el problema y **se conserva** la información actual sin cambios.
- Después de cargar, el **historial de deshacer empieza vacío**.

### Opción 0 · Salir

Si hay cambios sin guardar, pregunta si deseas guardarlos antes de salir.

---

## 7. Validación de entradas

El programa **nunca se cierra por un dato mal escrito**: vuelve a preguntar hasta recibir un valor válido.

| Entrada incorrecta | Mensaje |
|---|---|
| Texto donde va un número (`abc`) | `! 'abc' no es un número entero válido.` |
| Opción fuera de rango (`99`) | `! Debe ser un número entre 0 y 14.` |
| Campo obligatorio vacío | `! Este dato es obligatorio, no puede quedar vacío.` |
| Peso o distancia ≤ 0 | `! Debe ser un número mayor a 0.` |
| Respuesta distinta de s/n | `! Responda 's' o 'n'.` |

- Los decimales se aceptan con punto o con coma (`2.5` o `2,5`).
- Cuando una operación no está permitida (ID duplicado, paquete inexistente, estado final, etc.) se muestra `X No se pudo completar: <motivo>` y se regresa al menú.

---

## 8. Archivos de datos

Los archivos de `datos/` son texto plano (CSV separado por `;`, codificación UTF-8). La primera línea de cada uno es un encabezado obligatorio.

| Archivo | Columnas |
|---|---|
| `paquetes.csv` | `id;remitente;destinatario;origen;destino;peso;prioridad;estado` |
| `centros.csv` | `id;nombre;ciudad` |
| `rutas.csv` | `origen;destino;distancia` |
| `solicitudes_normales.csv` | `idSolicitud;idPaquete;ordenLlegada` |
| `solicitudes_prioritarias.csv` | `idSolicitud;idPaquete;ordenLlegada` |
| `sistema.csv` | `clave;valor` (contadores internos) |

Si un texto contiene `;` o `\`, se guarda con `\` delante (por ejemplo `Ana\; López`).

---

## 9. Solución de problemas

| Problema | Solución |
|---|---|
| `"javac" no se reconoce como un comando` | Instala el JDK y agrega su carpeta `bin` a la variable `PATH` |
| `Error: Could not find or load main class ui.Main` | Compila primero (sección 3) y ejecuta desde la carpeta del proyecto con `-cp bin` |
| Al cargar: `No hay datos guardados: no existe la carpeta ...` | Ejecuta el programa desde `ProyectoFinal_Logistica`, que es donde está `datos/` |
| Los acentos se ven mal en la consola | En CMD ejecuta `chcp 65001` antes del programa, o usa Windows Terminal / PowerShell |
| `CasosDePrueba` falla en el caso 1 | Verifica que `datos/` tenga los archivos originales (`git checkout -- datos/`) |
