# Estado y diseño de Grid 2D

Revisión de la rama main en d977dcc. El bloque Grid se encuentra en P2/Practica2Modular, junto al termostato.

## Estado de la maqueta antes de implementar el agente

| Componente | Responsabilidad actual |
| --- | --- |
| run_P2.sh y Practica2Modular | Compilan y lanzan JADE. El menú y la línea de comandos permiten seleccionar Grid y pasar un identificador de reto. |
| api | DBALabClient realiza las peticiones HTTP. DBALabParser interpreta retos, estado y resultado de acciones. RetoInfo, ControlRun y AccionResultado representan esas respuestas. |
| core | EntornoDBA descubre un reto compatible, inicia el run y actualiza su estado con las respuestas. AgenteBaseDBA inicia y detiene el agente. CicloControlBehaviour delega cada turno en el agente. |
| termostato | Agente, estrategia, entorno, parser y modelo de límites ya implementados. Sirven de referencia para integrar el ciclo de Grid. |
| EntornoGrid y GridParser | Traducen las lecturas de posición, objetivo, obstáculos y energía a tipos Java y las direcciones a acciones de DBA Lab. |
| Posicion, DireccionGrid, ObstaculosAdyacentes y Energia | Representan coordenadas, direcciones cardinales y percepciones. Posicion ya calcula Manhattan. |
| MapaGrid | Cuenta visitas y registra vecinos bloqueados. Para planificar rutas necesita registrar también los vecinos confirmados como libres. |
| AgenteGrid y EstrategiaGrid | La inicialización, el turno y la decisión lanzan UnsupportedOperationException. Los comentarios de EstrategiaGrid prevén elegir primero por número de visitas y después por Manhattan. |

## Estrategias candidatas

| Estrategia | Decisión y salida | Coste o límite |
| --- | --- | --- |
| Visitas y Manhattan | Entre vecinos libres, elige el menos visitado y desempata por cercanía al objetivo. | Encaja con el esqueleto. Puede dar prioridad a explorar por encima de una ruta ya conocida. |
| Bug0 con progreso | Guarda la distancia d₀ al iniciar el rodeo. Compara los giros laterales libres y mantiene la mano elegida. Sale si la posición actual está más cerca que d₀, existe un paso libre que reduce Manhattan y ha perdido el contacto lateral tras al menos dos decisiones de seguimiento. | Usa poca memoria. Elegir el primer giro por Manhattan no predice la longitud del rodeo. Conviene detectar la repetición de posición y rumbo durante el mismo seguimiento. |
| Bug1 | Completa el contorno y vuelve al mejor punto registrado antes de dirigirse a la meta. | La vuelta completa y el regreso consumen energía. |
| Bug2 | Retoma la línea de inicio a meta en un punto más cercano que el contacto y con el siguiente paso libre. | Puede salir antes de completar la vuelta. En Grid hay que definir una línea discreta para los desplazamientos cardinales. |
| BFS por fronteras | Busca por celdas libres conocidas. Si llega a la meta en la búsqueda, sigue la ruta mínima conocida. Si no llega, elige una celda libre sin observar desde la que quede terreno por descubrir. | Una búsqueda calcula las distancias y rutas a todas las fronteras alcanzables. La exploración depende de lo que revelen los sensores y puede consumir más energía que la ruta óptima con el mapa completo. |

## Propuesta

BFS por fronteras aprovecha el mapa parcial y los movimientos de coste unitario descritos en Tema 2 · Autonomía. Como criterio inicial, ordenar las fronteras por la suma de los pasos conocidos para alcanzarlas y la distancia Manhattan desde cada frontera a la meta. Esta suma es un límite inferior para una ruta que pase por esa frontera. Si supera la energía restante, se puede descartar esa opción. Un empate puede favorecer la frontera más cercana por BFS y resolverse después con el orden cardinal del temario.

El agente leería el objetivo al iniciar el run. En cada turno usaría posición, bumpers y energía para actualizar el mapa y pedir una dirección a la estrategia. Solo enviaría un movimiento si el bumper confirma que el paso está libre. El estado oficial del run determina el resultado. El mapa conserva las observaciones de esa ejecución y la estrategia trabaja con los modelos de Grid, separada de JADE y HTTP.

La lógica de BFS encajaría en una clase de búsqueda dentro del paquete grid. EstrategiaGrid conservaría la selección de meta o frontera y AgenteGrid coordinaría la percepción y la acción. Si se elige Bug0, EstrategiaGrid mantendría el modo de avance o seguimiento, la orientación, la mano y el punto de contacto.

Referencias de trabajo. Guion P3.pdf, guia-api-grid.md y Tema2-Autonomia.pdf, apartados de seguimiento de muros y exploración por fronteras.

## Implementación elegida

El agente combina Bug0 con progreso y BFS por fronteras. Por turno prioriza una ruta conocida a la meta que quepa en el saldo. Después, si tiene una frontera pendiente, continúa hacia ella. En los demás casos aplica avance directo o seguimiento de pared. Cambia a exploración si se repite una posición con el mismo rumbo durante el seguimiento, si vuelve al mismo bloqueo sin observaciones nuevas o si el siguiente paso del rodeo ya supera el saldo con la cota Manhattan. Si ninguna opción resulta viable, solicita el cierre del run. Tras al menos dos pasos de rodeo, el agente retoma el avance directo si está más cerca que en el punto de contacto, tiene un paso libre que lo acerca a la meta y ha perdido el contacto lateral o ese paso conduce a una frontera.

Para cambiar de estrategia, implementa la interfaz EstrategiaGrid y selecciónala en el constructor público de AgenteGrid. Las pruebas pueden inyectar otra estrategia y otro entorno mediante el segundo constructor.

## Validación

La variante con salida por frontera alcanzó la meta en los 18 retos Grid de DBA Lab. En Corredores horizontales (reto 9), el run 2433 terminó en 209 movimientos con una unidad de energía restante. También se verificó en DBA Lab el paso entre los retos 2, 3 y 4 desde el visor.
