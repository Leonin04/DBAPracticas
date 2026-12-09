# Guía de DBA Lab para la práctica 3 · Rescate en Grid

Desarrollo Basado en Agentes · Universidad de Granada · Curso 2026/2027

Esta guía amplía la [guía de conexión con DBA Lab](pr2/guia-api-dba-lab.md) de la práctica 2. Reutilizad su configuración de acceso mediante la red o la VPN de la UGR, el token personal y el cliente HTTP que ya desarrollasteis. Todas las rutas de esta guía empiezan por `/api/v1`. Enviad `Authorization: Bearer <token>` en cada petición y `Content-Type: application/json` cuando haya un cuerpo JSON.

## Descubrir el reto y sus participantes

1. Consultad `GET /api/v1/challenges` para obtener los retos disponibles y sus identificadores. Consultad `GET /api/v1/challenges/{challengeId}` para ver el detalle del reto de rescate. En ese detalle, `environmentType` es `GRID_2D` y `missionType` es `RESCUE`.
2. Cada entrada de `agents` incluye `roleCode`, `agentTypeId`, `agentTypeCode`, `isDefault`, `actionCodes` y `sensorCodes`. Seleccionad la entrada por `roleCode` y utilizad su `agentTypeId` en las rutas. Los roles en DBA Lab son `SANTA`, `PRINCIPAL` (buscador) y `RUDOLPH`. El elfo traductor se comunica solo mediante JADE y no necesita conectarse al laboratorio.
3. Santa inicia una vez el run con `POST /api/v1/runs` y el cuerpo `{"challengeId": 123}`, sustituyendo `123` por el identificador del reto. La respuesta `201` incluye `control.runId`. Esta operación registra los tres participantes y deja el run activo, pendiente de validar al candidato.

El `runId` identifica un intento concreto. El token autentica al estudiante propietario. Configurad la misma credencial personal en los tres agentes locales que participan en DBA Lab. Cada integrante del grupo utiliza su propia credencial para sus propias ejecuciones. Basta con usar el `runId` compartido y el `agentTypeId` del rol para operar como ese participante. Cada estudiante puede tener un único run activo.

```sh
curl -i -H "Authorization: Bearer $DBA_TOKEN" \
  "$DBA_LAB_URL/api/v1/challenges/$DBA_CHALLENGE_ID"
```

## Operaciones por participante

Usad el prefijo `/api/v1/runs/{runId}/agents/{agentTypeId}` para las acciones, las percepciones y las consultas de resultados de Santa, el buscador y Rudolph. Así podéis construir la ruta con una función común que reciba el `runId` y el `agentTypeId` del rol correspondiente.

| Método y sufijo | Uso |
| --- | --- |
| `POST /actions` | Ejecutar una acción. El cuerpo incluye `actionCode` y, cuando proceda, `request`. |
| `POST /perceptions/{sensorId}` | Consultar un sensor sin enviar cuerpo. Devuelve `sensorId`, `value` y `control`. |
| `GET /actions/{actionId}` | Consultar un resultado registrado por ese participante. |
| `GET /actions/last` | Consultar el registro de acción más reciente de ese participante. |

| Rol | Operación | Cuerpo JSON o lectura |
| --- | --- | --- |
| `SANTA` | Validar al candidato | `{"actionCode":"grid.rescue.validate"}` |
| `SANTA` | Comprobar la entrega | `{"actionCode":"grid.rescue.deliver"}` |
| `RUDOLPH` | Activar el primer destino | `{"actionCode":"grid.rescue.next-objective","request":{"kind":"FIRST"}}` |
| `RUDOLPH` | Confirmar una recogida y avanzar | `{"actionCode":"grid.rescue.next-objective","request":{"kind":"CONFIRM","objectiveId":1}}`. Sustituid `1` por el `id` del reno pendiente obtenido del sensor. |
| `RUDOLPH` | Leer el objetivo actual | Sensor `grid.rescue.objective`. El campo `value` contiene `{"kind":"NONE"}` antes del primer destino o un objeto con `kind` (`REINDEER` o `CABIN`), `id`, `x` e `y`. |
| `PRINCIPAL` | Moverse una celda | `grid.move.north`, `grid.move.east`, `grid.move.south` o `grid.move.west` en `actionCode`. Por ejemplo, `{"actionCode":"grid.move.east"}`. |
| `PRINCIPAL` | Consultar la posición | Sensor `grid.position`. Devuelve `x` e `y`, columna desde la izquierda y fila desde arriba, ambas desde cero. |
| `PRINCIPAL` | Consultar celdas adyacentes | Sensor `grid.bumpers`. Devuelve `north`, `east`, `south` y `west`, con valor `true` si la celda está bloqueada por un obstáculo o un límite. |
| `PRINCIPAL` | Consultar energía, si figura en `sensorCodes` | Sensor `grid.energy`. Devuelve `mode: "FINITE"` y `remaining`, o `mode: "UNLIMITED"`. |

El buscador recibe sus destinos a través de JADE. `grid.target`, usado en la práctica 2, no está disponible en rescate. El sensor de Rudolph revela solo el objetivo activo. Leerlo de nuevo devuelve el mismo objetivo hasta que una acción de avance cambie el estado.

Ejemplo aislado de lectura del objetivo de Rudolph en un run activo que ya ha superado la validación. `DBA_RUDOLPH_TYPE_ID` se obtiene del detalle del reto.

```sh
curl -i -X POST -H "Authorization: Bearer $DBA_TOKEN" \
  "$DBA_LAB_URL/api/v1/runs/$DBA_RUN_ID/agents/$DBA_RUDOLPH_TYPE_ID/perceptions/grid.rescue.objective"
```

> **Nota de compatibilidad con P2.** En las peticiones `POST` de acciones y percepciones, la variante sin `/agents/{agentTypeId}` selecciona por defecto al buscador (`PRINCIPAL`).

## Condiciones y resultado oficial

- **Validación.** Antes de validar, podéis consultar el estado o abandonar el run. Dentro del mundo, la única operación permitida es la validación de Santa. Una lectura reconocida de Grid antes de validar cierra el run y devuelve `409 RUN_NOT_ACTIVE` sin lectura. Consultad el estado para ver `RESCUE_VALIDATION_REQUIRED`. Otra acción válida de Grid antes de validar también produce ese fallo. Una validación aplicada con `control.runStatus: "ACTIVE"` indica aceptación. El rechazo es `FAILED` con `RESCUE_CANDIDATE_REJECTED`.
- **Recogida.** `FIRST` activa el primer destino. `CONFIRM` exige el identificador del reno pendiente y que el buscador esté en su posición oficial. La misma acción confirma la recogida y activa el siguiente destino. Tras el último reno, se activa `CABIN`. Una posición incorrecta produce `RESCUE_WRONG_POSITION`. Una operación de misión fuera de secuencia, como validar de nuevo o volver a avanzar una vez activada la cabaña, cierra el run con `RESCUE_OUT_OF_SEQUENCE`.
- **Entrega.** Llegar a la cabaña mantiene la ejecución activa mientras las demás condiciones lo permitan. La acción de Santa comprueba que se hayan recogido todos los renos y que el buscador esté en la cabaña. Si falla, el laboratorio cierra el run. Si se cumplen las condiciones, registra `SUCCEEDED` con motivo `RESCUE_DELIVERED`. En energía finita, consumir la última unidad al entrar en la cabaña cierra el run por agotamiento antes de la entrega. Los movimientos cardinales siguen consumiendo una unidad cada uno cuando hay energía finita. Las tres acciones de misión y las lecturas no consumen energía.

Una respuesta HTTP `200` puede contener una acción `APPLIED` o `REJECTED`. Incluso una acción `APPLIED` puede terminar la misión con fallo. Consultad `control.runStatus` y `control.reasonCode`. `ACTIVE` permite continuar. `SUCCEEDED`, `FAILED`, `EXPIRED` e `INTERRUPTED` cierran el run para todos sus participantes. `control.remainingObjectives` representa la misión completa y no el número de renos que quedan.

## Resultados inciertos y cierre

`GET /api/v1/runs/{runId}` devuelve el estado actual del run. Puede consultarse después del cierre. `POST /api/v1/runs/{runId}/close`, sin cuerpo, permite abandonar una ejecución activa. El plazo por defecto es de cinco minutos, a contar desde el inicio o desde la última acción aplicada por cualquiera de los participantes. Los mensajes JADE, las lecturas y las acciones rechazadas no renuevan el plazo.

Los errores HTTP incluyen `code` y `message`. `400 MALFORMED_REQUEST` indica una petición inválida, `404 PARTICIPANT_NOT_FOUND` un selector que no corresponde al run, `409 RUN_BUSY` una operación en curso o pendiente y `422 SENSOR_NOT_AVAILABLE` un sensor que el participante no puede consultar. `503 RESULT_UNCONFIRMED` indica que la acción pudo quedar registrada sin un resultado final confirmado.

Si se pierde la respuesta de una acción, consultad su registro mediante `GET /actions/{actionId}` para ese participante si conocéis el ID, o `GET /actions/last` de ese mismo participante. La respuesta incluye `actionId`, `actionStatus`, `reasonCode`, `control` e `input`. Si usáis `/last`, comprobad que `input` coincida con la petición y que el `actionId` sea posterior al último confirmado para ese rol. Conservad a lo sumo una acción incierta por participante. Si sigue en `STARTED`, consultad por su ID hasta que termine. Los ID se asignan para todo el run, por lo que pueden quedar saltos entre las acciones de un rol. Así se recupera el resultado registrado sin repetir el sorteo, la recogida ni el movimiento.
