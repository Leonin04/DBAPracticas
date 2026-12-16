# Cambios de la P2 a la P3 (estado actual)

Resumen breve de lo que se ha modificado hasta ahora al pasar de `Practica2Modular` (P2) a `Practica3` (P3) y cómo funcionan las piezas nuevas.

---

## 1. Estructura del proyecto

* Nuevo proyecto Maven en **`Practica3/`** con paquete base `grupo101.practica3` (Java 21, Gson `2.11.0` y `jade.jar`).
* Se ha copiado de la P2 todo lo reutilizable de `api/`, `core/` y `grid/` (se descarta `termostato/`).
* Se han creado las carpetas para los nuevos componentes de P3: `santa/`, `rudolph/`, `elfo/` y `protocolo/`.

---

## 2. Capa `api/` adaptada al rescate multiagente

En la P2 solo había un agente (`PRINCIPAL`) y un objetivo fijo. En la P3 tres agentes comparten el mismo `runId` en DBA Lab (`SANTA`, `PRINCIPAL` y `RUDOLPH`).

### Qué ha cambiado y cómo funciona ahora

| Pieza | Cambio respecto a P2 | Cómo funciona ahora |
| :--- | :--- | :--- |
| `ParticipanteInfo` y `RetoInfo` | Nuevo modelo de roles y `missionType`. | Al consultar `GET /challenges/{id}`, se lee `missionType` (`RESCUE`) y el listado `agents` para sacar el `agentTypeId` de `SANTA`, `PRINCIPAL` y `RUDOLPH`. |
| `DBALabClient` | Rutas por participante y campo `request` opcional. | Todas las acciones, sensores y consultas usan `/runs/{runId}/agents/{agentTypeId}/...`. Las acciones aceptan un `JsonObject request` opcional (necesario para `FIRST` y `CONFIRM` de Rudolph). |
| `DBALabException` y `DBALabParser` | Errores HTTP estructurados en lugar de `RuntimeException` genérico. | Parsea `code` y `message` del JSON de error para distinguir `RUN_BUSY`, `RUN_NOT_ACTIVE`, `RESULT_UNCONFIRMED`, `SENSOR_NOT_AVAILABLE`, etc. |
| `ControlRun` y `AccionResultado` | Campos extra (`remainingObjectives`, `actionId`, `input`). | Permiten comprobar si una acción sigue en `STARTED` y verificar si un registro del servidor corresponde a la petición enviada (`coincideEntrada`). |
| `ejecutarAccionSegura` y `ejecutarPeticionIdempotente` | Recuperación automática ante fallos transitorios y cortes de red. | Si recibe `409 RUN_BUSY`, espera brevemente y reintenta. En lecturas/sensores reintenta automáticamente cortes *keep-alive* (`EOFException`/`IOException`). Si recibe `503 RESULT_UNCONFIRMED` o cae la conexión durante una acción, consulta `GET /actions/last` para ese rol para no repetirla si ya se registró (y sondea `GET /actions/{actionId}` si sigue en `STARTED`). |
| `ApiLayerTest` | Nueva batería de pruebas en `src/test`. | Usa un servidor HTTP local en `localhost` y sockets TCP simulados para comprobar parseo, errores, reintentos, recuperación `503` y cortes *keep-alive* (`EOF`). |

---

## 3. Nueva capa de protocolo FIPA (`protocolo/`)

En la P2 no había comunicación entre agentes. En la P3 se ha añadido el paquete `protocolo/` para estructurar todos los mensajes ACL conforme a FIPA.

### Qué se ha añadido y cómo funciona ahora

* **Flujo acordado entre agentes:**
  * **Santa ↔ Buscador (`santa-mision-<intento>`):** FIPA Contract Net (`CFP` → `PROPOSE` → `ACCEPT_PROPOSAL` / `REJECT_PROPOSAL`), con hasta 5 reintentos automáticos si falla el sorteo de validación (`retry=true`). La despedida final `HoHoHo!` viaja directa sin envoltorio.
  * **Buscador ↔ Elfo (`elfo-traduccion`):** FIPA Request con confirmación previa (`REQUEST` → `AGREE` → `INFORM`, o `NOT_UNDERSTOOD` si el formato es inválido).
  * **Buscador ↔ Rudolph (`rudolph-objetivos`):** intercambio directo en formato clave-valor (`Start runId=...`, `REINDEER id=... x=... y=...`, `Arrived objectiveId=...`, `CABIN ...`) sin traducción.
* **Piezas creadas:**
  * `NombresAgentes`: nombres locales JADE (`santa`, `buscador`, `rudolph`, `elfo`) y creación de `AID`.
  * `LenguajeSanta`: envuelve, valida y traduce en ambos sentidos entre `Bro <cuerpo> En Plan`, `Rakas Joulupukki <cuerpo> Kiitos` y `Hyvää joulua <cuerpo> Nähdään pian` respetando mayúsculas, tildes y el cuerpo íntegro.
  * `ObjetivoMensaje` y `ProtocoloRescate`: formato/parseo legible clave-valor de cuerpos y objetivos.
  * `MensajeroACL`: centraliza `enviar`, `responder` (`createReply()`), recepción filtrada por `conversation-id` y envío automático al panel de chat de `ObservadorRescate`.
  * `ProtocoloTest`: pruebas unitarias en `src/test` que validan traducciones, errores de formato y parseo de objetivos.

---

## 4. Adaptación de `core/` y navegación `grid/`

Se ha preparado la base común multiagente y se ha optimizado la navegación para varios destinos y mapas grandes.

### Qué ha cambiado y cómo funciona ahora

* **`core/` (`ConfiguracionAgente`, `EntornoDBA`, `AgenteBaseDBA`):**
  * `ConfiguracionAgente` pasa el `RetoInfo` descubierto una sola vez, el cliente HTTP, el observador UI y el flag de cierre por argumentos JADE.
  * `AgenteBaseDBA` sirve de base común para los 4 agentes (prepara `MensajeroACL` y `ObservadorRescate`, con `EntornoDBA` opcional para el Elfo) y solo cierra el contenedor en el coordinador.
  * `EntornoDBA` separa `iniciarNuevoRun()` (Santa) de `vincularRun(runId)` (Buscador/Rudolph), usa `ejecutarAccionSegura` con `agentTypeId` y devuelve `AccionResultado` completo sin lanzar excepciones al rechazarse una acción.
* **`grid/entorno/EntornoGrid`:** eliminado `grid.target`, trabaja con rol `PRINCIPAL`, hace opcional `grid.energy` (y si el servidor devuelve `UNLIMITED`, lo recuerda para ese `runId` ahorrando consultas HTTP en cada paso).
* **Navegación (`EstrategiaHibridaGrid`, `BusquedaGrid`, `MapaGrid`):**
  * `reiniciarParaNuevoObjetivo()` limpia rodeos, fronteras y las pisadas del objetivo actual (`visitadasEnObjetivo`) manteniendo intacto `MapaGrid` para poder cruzar huellas de renos previos sin rodeos falsos.
  * Sustituido Bug0 por **Bug2 inteligente** con avance directo pegado a la línea M (`inicioObjetivo → objetivo`), despegue del muro al cruzar la línea M o tener vía libre más cerca de la meta (`!avance.equals(rumbo.opuesta())`), y elección de lado priorizando no pisar huellas previas, menor distancia al reno y sondeo en `MapaGrid` sin falsos positivos.
  * `BusquedaGrid.explorarBFS(..., maxPasos)` poda el BFS según la energía restante: lanza un atajo inicial sin desvío (`Atajo conocido · BFS`) solo al cambiar de objetivo, sale limpiamente de modo frontera al alcanzarla y aplica un límite progresivo de rodeo (`80 → 240 → 720 → …`, tope `4096`) para saltar por BFS a fronteras pegadas a muro (`esFronteraDeMuro`) si un muro gigante aleja demasiado al agente, evitando rellenar espacio vacío en L invertidas.
  * `MapaGrid.leerObstaculosConocidos(...)` reconstruye localmente los bumpers cuando las 4 vecinas ya están confirmadas y `MapaGrid.vista(...)` expone los campos de rescate para la UI.
* **`EstrategiaRescateTest`:** batería en `src/test` que prueba multiobjetivo con mapa persistente, cruce de pisadas previas, bloque cuadrado, trampa en U profunda, despegue con vía libre en muro largo, elección de lado sin falso positivo, corte progresivo en muro asimétrico gigante, muro en L invertida sin rellenar el interior, atajo inicial BFS sin desvío, reconstrucción local de bumpers, rendimiento en `400×400` y `EntornoGrid`.

---

## 5. Arranque y scripts (`Practica3.java`, `run_P3.sh`, `cerrar_run.sh`)

En P2 el lanzador elegía entre Termostato y Grid para un único agente. En P3 se ha adaptado todo para descubrir retos `RESCUE` y levantar el equipo de 4 agentes.

### Qué ha cambiado y cómo funciona ahora

* **`Practica3.java`:**
  * Admite los modos **`consola`** (`[challengeId]`), **`gui`** (`[challengeId]`, usando `SesionVisorGrid.abrirConLanzador`), **`secuencia`** / **`secuencia-gui`** (ejecutan seguidos los retos `20, 21 y 22`) y **`listar`** (muestra retos `RESCUE` compatibles y los `agentTypeId` de sus roles), o menú interactivo si no se pasan argumentos.
  * `lanzarEquipoRescate(...)` arranca los agentes en orden seguro (`elfo` → `rudolph` → `buscador` → `santa`) para que nadie pierda el `CFP` inicial de Santa.
* **`run_P3.sh` y `cerrar_run.sh`:**
  * Apuntan a `P3/Practica3` y `grupo101.practica3.Practica3` (y a la ruta `.env` de P3), con soporte directo para reto único o secuencia `20, 21 y 22`.
  * `run_P3.sh --test` compila y ejecuta todas las pruebas locales (`ApiLayerTest`, `ProtocoloTest`, `EstrategiaRescateTest`, `RescateIntegracionTest`).

---

## 6. Los 4 agentes JADE y prueba de integración

Se han implementado los cuatro agentes con máquinas de estados `switch-case` y su prueba completa en JADE.

### Qué se ha añadido y cómo funciona ahora

* **Elfo traductor (`elfo/`: `AgenteElfo`, `TraduccionElfoBehaviour`):**
  * Sin conexión a DBA Lab; atiende `elfo-traduccion` mediante `REQUEST` → `AGREE` → `INFORM` (o `NOT_UNDERSTOOD` si el formato es inválido) y cierra con `CANCEL FIN`.
* **Santa Claus (`santa/`: `EntornoSanta`, `AgenteSanta`, `MisionSantaBehaviour`):**
  * Recluta por Contract Net (`CFP` → `PROPOSE` → `ACCEPT_PROPOSAL` / `REJECT_PROPOSAL` con hasta 5 reintentos), crea el run (`POST /runs`), ejecuta `grid.rescue.validate` y comprueba la entrega final (`grid.rescue.deliver`) respondiendo directamente `HoHoHo!`.
* **Rudolph (`rudolph/`: `EntornoRudolph`, `AgenteRudolph`, `GuiaRudolphBehaviour`):**
  * Recibe `Start runId=...` (`FIRST`) y cada `Arrived objectiveId=...` (`CONFIRM`), respondiendo `AGREE` y `INFORM` con las coordenadas leídas de `grid.rescue.objective` para los 8 renos y la cabaña.
* **Buscador (`grid/agente/`: `AgenteGrid`, `NavegacionGridBehaviour`):**
  * Coordina la oferta con Santa (vía Elfo), pide los destinos a Rudolph, navega reutilizando `MapaGrid`, reduce HTTP sincronizando `position`/`energy` al inicio de cada tramo y reutilizando bumpers conocidos, reserva 1 unidad de energía finita para entregar en la cabaña, limita el refresco UI en mapas grandes y cierra el run/agentes al finalizar.
* **`RescateIntegracionTest`:**
  * Ejecuta los 4 agentes en un contenedor JADE real contra un servidor HTTP mock completo: valida rechazo inicial + reintento automático, recogida en orden de los 8 renos, llegada a la cabaña, `HoHoHo!` directo y todas las reglas FIPA.

---

## 7. Memoria y qué falta por hacer

* **Memoria técnica (`Memoria/`):** ya redactada y compilada en `Memoria/Memoria_P3.pdf` (`Memoria_P3.tex`, 5 caras con portada, índice, arquitectura, diagrama de secuencia TikZ y justificación del protocolo FIPA).
* **Pendiente:**
  * Ejecutar contra DBA Lab real (con la VPN de la UGR) y resolver los retos `M1`, `M2` y `M3`.
  * Preparar el vídeo de teoría.
