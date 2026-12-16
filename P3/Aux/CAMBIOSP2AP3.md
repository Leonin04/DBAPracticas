# Cambios de la P2 a la P3 (archivo por archivo)

Comparativa directa entre `P2/Practica2Modular` (`com.mycompany.practica2modular`) y `P3/Practica3` (`grupo101.practica3`), omitiendo `grid/ui/`.

- **Modificados:** 15 archivos Java + lanzador, `pom.xml` y scripts.
- **Reutilizados sin cambios:** 7 archivos Java (solo cambia el `package`).
- **Nuevos en P3:** 18 archivos Java de código + 4 suites de tests.
- **Eliminados de P2:** todo el paquete `termostato/` (7 archivos Java + su UI).

---

## 1. Archivos modificados (P2 → P3)

### Raíz y scripts

- **`Practica2Modular.java` → `Practica3.java`**
  - Deja de lanzar un único agente (`termostato` o `grid`) y pasa a crear el contenedor JADE con los 4 agentes de rescate (`elfo`, `rudolph`, `buscador`, `santa`) pasándoles `ConfiguracionAgente`.
  - Añade modos de ejecución: un reto concreto (`consola <id>`, `gui <id>`), la secuencia completa `20 -> 21 -> 22` (`secuencia`, `secuencia-gui`) y `listar` retos compatibles.
  - Descubre y valida el detalle del reto (`GET /challenges/{id}`) comprobando roles (`PRINCIPAL`, `RUDOLPH`, `SANTA`) antes de arrancar.
- **`pom.xml`**
  - Cambia `groupId`/`artifactId`/`exec.mainClass` a `grupo101` / `Practica3` / `grupo101.practica3.Practica3`.
- **`run_P2.sh` → `run_P3.sh`**
  - Apunta a `P3/Practica3` y `grupo101.practica3.Practica3`.
  - Añade el flag `--test` para compilar y ejecutar las 4 suites de `src/test/java` y actualiza la ayuda de modos.
- **`cerrar_run.sh`**
  - Solo actualiza las rutas de búsqueda de `.env` y mensajes de error de `P2/Practica2Modular` a `P3/Practica3`.

### `api/`

- **`api/DBALabClient.java`**
  - Añade soporte multi-agente por `agentTypeId` en sensores y acciones (`/runs/{runId}/agents/{agentTypeId}/...`).
  - Añade `obtenerDetalleReto(long)`, `consultarAccion(...)`, `ejecutarAccion(...)` con cuerpo JSON (`request`), `ejecutarAccionSegura(...)`, `esperarFinAccion(...)` y `recuperarAccionIncierta(...)`.
  - Implementa reintentos con backoff ante errores HTTP/red transitorios (como `EOFException` o `5xx`) y comprobación de `last-action` para no duplicar acciones.
  - Sustituye errores genéricos por `DBALabException`.
- **`api/DBALabParser.java`**
  - Añade `parsearDetalleReto(...)` y el parseo de `participants` (`ParticipanteInfo`) para los roles de rescate.
  - Añade `parsearError(...)` para construir `DBALabException` con código HTTP y motivo estructurado.
  - Amplía el parseo de `AccionResultado` y `ControlRun` (`actionId`, `input`, `remainingObjectives`) y añade helpers `enteroOpcional`, `largoOpcional`, `booleanoOpcional` y `objetoOpcional`.
- **`api/AccionResultado.java`**
  - Amplía el record con `actionId`, `actionCode`, `request` (entrada enviada) y helpers: `isRechazada()`, `isEnCurso()`, `tieneMotivo(...)` y `coincideEntrada(...)`.
- **`api/ControlRun.java`**
  - Añade el campo `remainingObjectives` y los helpers `isFallido()` y `tieneMotivo(...)`.
- **`api/RetoInfo.java`**
  - Añade metadatos del reto (`code`, `name`, `mode`, `participants`) y helpers para multi-agente: `esRescate()`, `buscarParticipante(roleCode)`, `obtenerParticipante(roleCode)` y `tieneRoles(...)`.

### `core/`

- **`core/AgenteBaseDBA.java`**
  - Cambia el argumento de inicio de un simple `Long challengeId` a `ConfiguracionAgente` (reto, cliente compartido, observador).
  - Crea automáticamente un `MensajeroACL` por agente y sustituye `inicializarEntorno()` + `crearComportamientoControl()` por un único hook `iniciarAgente()`.
  - Añade `getConfiguracion()`, `getMensajero()`, `getObservador()` y `cerrarContenedorSeguro()` al terminar o fallar.
- **`core/EntornoDBA.java`**
  - Sustituye `getTipoEntorno()` / `iniciar(challengeId)` por un ciclo multi-agente basado en `getRoleCode()`: `configurar(reto, cliente)` + `iniciarNuevoRun()` (lo usa Santa) o `vincularRun(runId)` (lo usan Buscador y Rudolph).
  - Envía siempre el `agentTypeId` del rol en sensores y acciones, añade sobrecarga `enviarAccion(actionCode, request)` devolviendo `AccionResultado` (usando `ejecutarAccionSegura`) y expone `consultarEstadoActual()`.

### `grid/entorno/`

- **`grid/entorno/EntornoGrid.java`**
  - Cambia `getTipoEntorno()` por `getRoleCode()` (`"PRINCIPAL"`) y añade `vincularRun(String runId)` y `tieneSensorEnergia()`.
  - Elimina `leerObjetivo()` (en P3 el objetivo ya no viene de un sensor de la API, sino de Rudolph por FIPA).
  - `mover(DireccionGrid)` pasa a devolver `AccionResultado` en vez de `boolean`.

### `grid/modelo/`

- **`grid/modelo/VistaGrid.java`**
  - Añade campos de estado de misión al record: `tipoObjetivo` (`TipoObjetivo`), `idObjetivo`, `renosRecogidos`, `fase` y `runId` (manteniendo constructor de compatibilidad).

### `grid/agente/`

- **`grid/agente/AgenteGrid.java`**
  - Se adapta al nuevo ciclo de `AgenteBaseDBA` (`iniciarAgente()`), recibe `ConfiguracionAgente`, configura `EntornoGrid` sin iniciar el run por sí mismo y lanza `NavegacionGridBehaviour` esperando a Santa.
- **`grid/agente/NavegacionGridBehaviour.java`**
  - Pasa de `CyclicBehaviour` de un solo objetivo a `Behaviour` con máquina de estados completa del Buscador: espera `CFP` de Santa → traduce con Elfo → propone (`PROPOSE`) → recibe `runId` → pide primer objetivo a Rudolph → navega a cada uno de los 8 renos confirmando con Rudolph → navega a la cabaña → informa a Santa → espera `HoHoHo!` → envía `CANCEL` de cierre ordenado.
  - Minimiza peticiones HTTP: lee `gps`, `bumper` y `energy` al inicio, luego mantiene posición y energía localmente tras cada `mover(...)` (solo re-consulta sensor si falta dato) y reconstruye obstáculos desde `MapaGrid.leerObstaculosConocidos(...)` cuando la celda ya se conoce.
  - Reserva 1 punto de energía para que Santa pueda ejecutar `deliver` al llegar a la cabaña.
- **`grid/agente/EstrategiaGrid.java`**
  - Añade el método por defecto `reiniciarParaNuevoObjetivo()` para limpiar el estado interno al pasar de un reno al siguiente.
- **`grid/agente/EstrategiaHibridaGrid.java`**
  - Añade `reiniciarParaNuevoObjetivo()` y un conjunto `visitadasEnObjetivo` separado del historial global del mapa (para poder cruzar zonas ya exploradas en renos anteriores sin atascarse).
  - Añade atajo inicial con BFS (`buscarAtajoInicialBFS`) y caché de ruta (`consumirPasoCacheado`) cuando ya existe un camino conocido sin rodeos al destino.
  - Evoluciona Bug0 a un **Bug2 inteligente**: avance directo sobre la línea M (`elegirMejorEjeLineaM`), elección de lado de rodeo por prioridad (`visitadasEnObjetivo` → Manhattan → `sondearLadoEnMapa` → línea M), despegue automático del muro en cuanto hay camino libre hacia el objetivo y límite progresivo de rodeo (`80 → 240 → 720`) con escape por BFS priorizando puntas de muro (`esFronteraDeMuro`).
- **`grid/agente/BusquedaGrid.java`**
  - Añade `ResultadoBFS` (rutas + padres), `explorarBFS(origen, mapa, maxPasos)` con poda por energía restante y `calcularCaminoBFS(origen, destino, mapa)` con parada temprana para reconstruir rutas completas.
- **`grid/agente/MapaGrid.java`**
  - Añade `leerObstaculosConocidos(Posicion)` (para evitar llamadas redundantes al sensor `bumper`), `celdasConocidas()` y sobrecarga de `vista(...)` con los datos de misión (`tipoObjetivo`, `idObjetivo`, `renosRecogidos`, `fase`, `runId`).

---

## 2. Archivos reutilizados tal cual (sin cambios de lógica)

Solo cambia la declaración de paquete (`com.mycompany.practica2modular` → `grupo101.practica3`):

| Archivo | Qué hace |
| :--- | :--- |
| `grid/agente/ContactoGrid.java` | Record inmutable `(celda, direccionMuro)` para detectar ciclos al rodear obstáculos. |
| `grid/agente/RutaGrid.java` | Record inmutable `(pasos, primerPaso)` devuelto por el BFS. |
| `grid/entorno/GridParser.java` | Parsea los JSON de los sensores `gps`, `bumper` y `energy`. |
| `grid/modelo/DireccionGrid.java` | Enum de las 4 direcciones cardinales (`NORTE`, `ESTE`, `SUR`, `OESTE`), giros y `actionCode`. |
| `grid/modelo/Energia.java` | Record de energía restante y método `agotada()`. |
| `grid/modelo/ObstaculosAdyacentes.java` | Record booleano de obstáculos en N, S, E, O. |
| `grid/modelo/Posicion.java` | Record `(x, y)` con distancia Manhattan. |

---

## 3. Archivos nuevos en P3

### `api/`, `core/` y `grid/modelo/`

| Archivo | Qué hace |
| :--- | :--- |
| `api/DBALabException.java` | Excepción estructurada para errores HTTP/lógicos de DBA Lab (`statusCode`, `errorCode`, `rawBody`). |
| `api/ParticipanteInfo.java` | Record con los datos de un rol del reto (`agentTypeId`, `roleCode`, sensores y acciones permitidas). |
| `core/ConfiguracionAgente.java` | Record que pasa `RetoInfo`, `DBALabClient` compartido y observador a los 4 agentes al arrancar. |
| `grid/modelo/TipoObjetivo.java` | Enum `NINGUNO`, `RENO`, `CABANA` para distinguir la fase del objetivo activo. |

### `protocolo/`

| Archivo | Qué hace |
| :--- | :--- |
| `protocolo/NombresAgentes.java` | Constantes con los nombres locales JADE (`buscador`, `santa`, `rudolph`, `elfo`). |
| `protocolo/ProtocoloRescate.java` | Constantes de `conversation-id`, constructores y parsers de los mensajes del protocolo (`runId=...`, `REINDEER`, `CABIN`, `HoHoHo!`, etc.). |
| `protocolo/LenguajeSanta.java` | Reglas de envoltorio y traducción entre habla Gen Z (`Bro ... En Plan`) y finlandés (`Hyvää joulua ... Nähdään pian` / `Rakas Joulupukki ... Kiitos`). |
| `protocolo/MensajeroACL.java` | Fachada sobre `ACLMessage` de JADE para enviar, responder, filtrar/recibir y notificar trazas FIPA. |
| `protocolo/ObjetivoMensaje.java` | Record que encapsula un destino enviado por Rudolph (`tipo`, `id`, `posicion`). |
| `protocolo/EventoMensaje.java` | Record inmutable de un evento FIPA (emisor, receptor, performativa, conversación, contenido). |

### `elfo/`

| Archivo | Qué hace |
| :--- | :--- |
| `elfo/AgenteElfo.java` | Agente JADE traductor puro (sin conexión a DBA Lab). |
| `elfo/TraduccionElfoBehaviour.java` | Atiende FIPA Request en `elfo-traduccion` (`REQUEST` → `AGREE` → `INFORM`, o `NOT_UNDERSTOOD`) usando `LenguajeSanta`. |

### `santa/`

| Archivo | Qué hace |
| :--- | :--- |
| `santa/AgenteSanta.java` | Agente JADE que coordina el reclutamiento y la entrega final con el rol `SANTA`. |
| `santa/EntornoSanta.java` | Encapsula las acciones HTTP de Santa (`startRun`, `validate-candidate`, `deliver`) y el cierre del run. |
| `santa/MisionSantaBehaviour.java` | Máquina de estados FIPA Contract Net: envía `CFP`, recibe `PROPOSE`, valida candidato (hasta 5 intentos), acepta/rechaza y al final confirma entrega con `HoHoHo!`. |

### `rudolph/`

| Archivo | Qué hace |
| :--- | :--- |
| `rudolph/AgenteRudolph.java` | Agente JADE que sirve la secuencia de objetivos con el rol `RUDOLPH`. |
| `rudolph/EntornoRudolph.java` | Encapsula `next-objective` (`FIRST` / `CONFIRM`) y la lectura del sensor `objective` de Rudolph. |
| `rudolph/GuiaRudolphBehaviour.java` | Atiende `rudolph-objetivos` (FIPA Request): `Start runId=...` devuelve el primer reno y cada `Arrived objectiveId=...` confirma y devuelve el siguiente reno o la cabaña final. |

### `src/test/java/grupo101/practica3/`

| Archivo | Qué hace |
| :--- | :--- |
| `api/ApiLayerTest.java` | Pruebas unitarias de `DBALabParser`, `RetoInfo`, `AccionResultado`, `ControlRun` y `DBALabException`. |
| `protocolo/ProtocoloTest.java` | Pruebas unitarias de `LenguajeSanta` y `ProtocoloRescate`. |
| `grid/EstrategiaRescateTest.java` | Pruebas unitarias de navegación (muros en U, L invertida, atajo BFS, poda por energía, re-visitas). |
| `RescateIntegracionTest.java` | Simulación local de la integración multi-agente y el flujo completo de rescate. |

---

## 4. Archivos eliminados de P2

- **Paquete `termostato/` completo:** se descartan `AgenteTermostato.java`, `ControlTermostatoBehaviour.java`, `EstrategiaTermostato.java`, `EntornoTermostato.java`, `TermostatoParser.java`, `LimitesTermostato.java`, `VistaTermostato.java` (y su UI `SesionVisorTermostato.java` / `VisorTermostato.java`), porque la P3 es exclusivamente el escenario de rescate en `GRID_2D`.
