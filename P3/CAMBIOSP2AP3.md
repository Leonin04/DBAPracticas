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
| `ejecutarAccionSegura` | Recuperación automática ante fallos transitorios. | Si recibe `409 RUN_BUSY`, espera brevemente y reintenta. Si recibe `503 RESULT_UNCONFIRMED`, **no repite la acción**: consulta `GET /actions/last` para ese rol, verifica `actionId` e `input` y, si sigue en `STARTED`, sondea `GET /actions/{actionId}` hasta obtener el resultado final. |
| `ApiLayerTest` | Nueva batería de pruebas en `src/test`. | Usa un servidor HTTP local en `localhost` (sin necesidad de VPN) para comprobar parseo, errores, reintentos y recuperación `503`. |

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

## 4. Qué falta por hacer

* Diseñar e implementar el protocolo FIPA en `protocolo/`.
* Implementar los 4 agentes (`Santa`, `Buscador`, `Rudolph`, `Elfo`) y adaptar `EntornoGrid` / `NavegacionGridBehaviour` para varios destinos sin `grid.target`.
* Actualizar el punto de entrada `Practica3.java` y `run_P3.sh`.
