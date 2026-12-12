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

## 3. Nueva interfaz gráfica (`grid/ui/` y `grid/modelo/`)

La UI de P2 solo pintaba un tablero simple para un único objetivo. En P3 se ha ampliado para seguir tanto el mapa como la comunicación entre los 4 agentes.

### Qué ha cambiado y cómo funciona ahora

* **Ventana dividida (`VisorGrid`):** tablero a la izquierda y panel **Comunicaciones FIPA (ACL)** a la derecha con scroll automático, hora, performativa y colores por agente (`Santa`, `Buscador`, `Elfo`, `Rudolph`).
* **Progreso del rescate (`VistaGrid`, `TipoObjetivo`, `EventoMensaje`, `ObservadorRescate`):**
  * La cabecera muestra el `runId`, la fase actual, el contador `Renos: X / 8` y el estado de la cabaña.
  * El tablero diferencia visualmente renos activos (`R1`–`R8`), renos recogidos (`✓`), cabaña (`C`) y buscador (`A`).
  * `ObservadorRescate` ofrece un canal único para que cualquiera de los 4 agentes publique cambios de mapa, fase o mensajes FIPA.
* **Rendimiento para mapas grandes (M2 y M3) y cámara:**
  * Antes el dibujado recorría toda la cuadrícula `filas × columnas`. Ahora solo dibuja las celdas conocidas, evitando congelaciones en `1.000×1.000` o `10.000×10.000`.
  * Cuando las celdas son muy pequeñas (`< 8 px`), pinta un halo visible alrededor del buscador y del objetivo.
  * Con el botón o la tecla **`V`** se alterna entre **Vista Global** y **Seguir agente**.
* **`SesionVisorGrid`:** añade `abrirConLanzador(...)` para enchufar el arranque de los 4 agentes de P3 cuando estén implementados.

---

## 4. Nueva capa de protocolo FIPA (`protocolo/`)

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

## 5. Adaptación de `core/` y navegación `grid/`

Se ha preparado la base común multiagente y se ha optimizado la navegación para varios destinos y mapas grandes.

### Qué ha cambiado y cómo funciona ahora

* **`core/` (`ConfiguracionAgente`, `EntornoDBA`, `AgenteBaseDBA`):**
  * `ConfiguracionAgente` pasa el `RetoInfo` descubierto una sola vez, el cliente HTTP, el observador UI y el flag de cierre por argumentos JADE.
  * `AgenteBaseDBA` sirve de base común para los 4 agentes (prepara `MensajeroACL` y `ObservadorRescate`, con `EntornoDBA` opcional para el Elfo) y solo cierra el contenedor en el coordinador.
  * `EntornoDBA` separa `iniciarNuevoRun()` (Santa) de `vincularRun(runId)` (Buscador/Rudolph), usa `ejecutarAccionSegura` con `agentTypeId` y devuelve `AccionResultado` completo sin lanzar excepciones al rechazarse una acción.
* **`grid/entorno/EntornoGrid`:** eliminado `grid.target`, trabaja con rol `PRINCIPAL`, hace opcional `grid.energy` (y si el servidor devuelve `UNLIMITED`, lo recuerda para ese `runId` ahorrando consultas HTTP en cada paso).
* **Navegación (`EstrategiaHibridaGrid`, `BusquedaGrid`, `MapaGrid`):**
  * Añadido `reiniciarParaNuevoObjetivo()` para limpiar rodeos/fronteras entre renos manteniendo intacto `MapaGrid`.
  * Optimizado para M2/M3: evita calcular BFS completo en cada paso durante avance directo/rodeo y cachea las rutas calculadas con BFS de parada temprana.
  * `MapaGrid.vista(...)` incluye ahora los nuevos campos de rescate para la UI.
* **`EstrategiaRescateTest`:** nueva batería en `src/test` que prueba multiobjetivo con mapa persistente, trampa en U, mapa amplio y `EntornoGrid`.

---

## 6. Arranque y scripts (`Practica3.java`, `run_P3.sh`, `cerrar_run.sh`)

En P2 el lanzador elegía entre Termostato y Grid para un único agente. En P3 se ha adaptado todo para descubrir retos `RESCUE` y levantar el equipo de 4 agentes.

### Qué ha cambiado y cómo funciona ahora

* **`Practica3.java`:**
  * Admite los modos **`consola`** (`[challengeId]`), **`gui`** (`[challengeId]`, usando `SesionVisorGrid.abrirConLanzador`) y **`listar`** (muestra retos `RESCUE` compatibles y los `agentTypeId` de sus roles), o menú interactivo si no se pasan argumentos.
  * `lanzarEquipoRescate(...)` arranca los agentes en orden seguro (`elfo` → `rudolph` → `buscador` → `santa`) para que nadie pierda el `CFP` inicial de Santa.
* **`run_P3.sh` y `cerrar_run.sh`:**
  * Apuntan a `P3/Practica3` y `grupo101.practica3.Practica3` (y a la ruta `.env` de P3).
  * `run_P3.sh --test` compila y ejecuta todas las pruebas locales (`ApiLayerTest`, `ProtocoloTest`, `EstrategiaRescateTest`).

---

## 7. Los 4 agentes JADE y prueba de integración

Se han implementado los cuatro agentes con máquinas de estados `switch-case` y su prueba completa en JADE.

### Qué se ha añadido y cómo funciona ahora

* **Elfo traductor (`elfo/`: `AgenteElfo`, `TraduccionElfoBehaviour`):**
  * Sin conexión a DBA Lab; atiende `elfo-traduccion` mediante `REQUEST` → `AGREE` → `INFORM` (o `NOT_UNDERSTOOD` si el formato es inválido) y cierra con `CANCEL FIN`.
* **Santa Claus (`santa/`: `EntornoSanta`, `AgenteSanta`, `MisionSantaBehaviour`):**
  * Recluta por Contract Net (`CFP` → `PROPOSE` → `ACCEPT_PROPOSAL` / `REJECT_PROPOSAL` con hasta 5 reintentos), crea el run (`POST /runs`), ejecuta `grid.rescue.validate` y comprueba la entrega final (`grid.rescue.deliver`) respondiendo directamente `HoHoHo!`.
* **Rudolph (`rudolph/`: `EntornoRudolph`, `AgenteRudolph`, `GuiaRudolphBehaviour`):**
  * Recibe `Start runId=...` (`FIRST`) y cada `Arrived objectiveId=...` (`CONFIRM`), respondiendo `AGREE` y `INFORM` con las coordenadas leídas de `grid.rescue.objective` para los 8 renos y la cabaña.
* **Buscador (`grid/agente/`: `AgenteGrid`, `NavegacionGridBehaviour`):**
  * Coordina la oferta con Santa (vía Elfo), pide los destinos a Rudolph, navega reutilizando `MapaGrid`, vigila la reserva de energía finita al entrar en la cabaña, limita el refresco UI en mapas grandes y cierra el run/agentes al finalizar.
* **`RescateIntegracionTest`:**
  * Ejecuta los 4 agentes en un contenedor JADE real contra un servidor HTTP mock completo: valida rechazo inicial + reintento automático, recogida en orden de los 8 renos, llegada a la cabaña, `HoHoHo!` directo y todas las reglas FIPA.

---

## 8. Memoria y qué falta por hacer

* **Memoria técnica (`Memoria/`):** ya redactada y compilada en `Memoria/Memoria_P3.pdf` (`Memoria_P3.tex`, 5 caras con portada, índice, arquitectura, diagrama de secuencia TikZ y justificación del protocolo FIPA).
* **Pendiente:**
  * Ejecutar contra DBA Lab real (con la VPN de la UGR) y resolver los retos `M1`, `M2` y `M3`.
  * Preparar el vídeo de teoría.
