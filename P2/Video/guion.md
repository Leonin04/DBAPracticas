# Guion de Doblaje — Presentación Práctica 2 (DBA Lab)

Este guion está sincronizado con **`DBA_P2_Presentacion.mp4`** (sin voz ni audio, pensado para doblarlo encima o narrarlo en clase).

## Ficha técnica
- **Duración total:** **4 min 05 s** (`245 s` a `30 fps` — bajo el límite de 5 minutos).
- **Resolución:** `1920×1080` (Full HD), sin pista de audio.
- **Estilo visual:** Esquemas SVG animados, iconos, cero párrafos en pantalla e indicador en directo del ciclo del agente (`1. ¿VIVO? → 2. PERCIBE → 3. PIENSA → 4. EJECUTA`).
- **Reparto sugerido (3 voces):**
  - **Voz 1:** Intro + Organización Modular + Ciclo del Agente (`0:00 – 0:45.5`)
  - **Voz 2:** Bloque 1 · Termostato (`0:45.0 – 1:59.0`)
  - **Voz 3:** Bloque 2 · Grid 2D + Retos y Cierre (`1:58.5 – 4:05.0`)

---

## Mapa de capítulos

| Tramo | Tiempo | Escena | Qué aparece en pantalla | Voz |
|---|---|---|---|---|
| 1 | `0:00 – 0:10` | Intro | Portada *Agentes en DBA Lab* + iconos Stage 01 y Stage 02 | Voz 1 |
| 2 | `0:09.5 – 0:45.5` | Modularidad + Ciclo | Esquema SVG (`DBA LAB ↔ api/ ↔ core/ → termostato/ & grid/`) + Circuito del ciclo (`¿VIVO? → PERCIBE → PIENSA → EJECUTA`) | Voz 1 |
| 3 | `0:45.0 – 0:50.0` | Stage 01 · Termostato | Icono térmico + sensores/acciones | Voz 2 |
| 4 | `0:49.5 – 1:23.5` | Estrategia Termostato | Barra del ciclo arriba + termómetro `[15°, 25°]` con margen 20 % y `TARGET ≠ FIN` | Voz 2 |
| 5 | `1:23.0 – 1:59.0` | Demo GUI Termostato | Barra del ciclo sincronizada paso a paso + `VisorTermostato` real (`SUCCEEDED`) | Voz 2 |
| 6 | `1:58.5 – 2:03.5` | Stage 02 · Grid 2D | Cuadrícula + brújula `N/E/S/O`, `ENERGÍA FINITA` y `MAPA OCULTO` | Voz 3 |
| 7 | `2:03.0 – 2:51.0` | Estrategia Grid 2D | Ciclo en Grid + **3 modos** visuales: Directo, Bug0 y Fronteras BFS | Voz 3 |
| 8 | `2:50.5 – 3:48.5` | Demo GUI Grid 2D | Barra del ciclo en vivo + `VisorGrid` real en **2 niveles** (Barrera en U y Barrera en C) | Voz 3 |
| 9 | `3:48.0 – 4:05.0` | Retos y Cierre | 4 tarjetas icónicas (`Problema → Solución`) + `MISSION COMPLETE` | Voz 3 / Todos |

---

## Guion escena por escena

### 1. Introducción (`0:00 – 0:10`) — *Voz 1*
* **En pantalla:** Portada arcade *Agentes en DBA Lab* con las tarjetas visuales del Termostato y Grid 2D.
* **Locución:**
  > «¡Muy buenas! Os presentamos cómo hemos resuelto la Práctica 2 de DBA: conectando agentes JADE con DBA Lab para controlar un termostato y navegar por mundos 2D desconocidos.»

---

### 2. Organización Modular y Ciclo del Agente (`0:09.5 – 0:45.5`) — *Voz 1*

#### 2A · Esquema de paquetes (`0:09.5 – 0:27.5`)
* **En pantalla:** Diagrama SVG animado: `DBA LAB` ↔ `api/` (`DBALabClient`, `DBALabParser`) ↔ `core/` (`AgenteBaseDBA`, `EntornoDBA`), bifurcándose en `termostato/` y `grid/`.
* **Locución:**
  > «Para no duplicar código, organizamos el proyecto por capas. El paquete `api` encapsula las peticiones HTTP y el parseo JSON. Encima, el paquete `core` centraliza el ciclo de vida en `AgenteBaseDBA` y `EntornoDBA`. Desde ahí se bifurcan `termostato` y `grid`, que solo añaden sus sensores, su estrategia y su visor Swing.»

#### 2B · El ciclo del agente (`0:27.5 – 0:45.5`)
* **En pantalla:** Circuito animado con los 4 nodos: **`1. ¿VIVO?`** (con rama roja `NO → doDelete()`), **`2. PERCIBE`**, **`3. PIENSA`**, **`4. EJECUTA`**.
* **Locución:**
  > «Todos nuestros agentes siguen exactamente el mismo ciclo en cada turno del `CyclicBehaviour`. Primero comprueban si siguen vivos; si el run terminó, se cierran limpiamente con `doDelete()`. Si sigue activo, perciben los sensores, piensan la siguiente acción en su estrategia y la ejecutan en el laboratorio antes de volver a empezar.»

---

### 3. Bloque 1 · Stage 01: Termostato (`0:45.0 – 0:50.0`) — *Voz 2*
* **En pantalla:** Icono del termómetro y chips `temperature`, `limits`, `target`, `refrigeration.on / off`, `0 ⚡`.
* **Locución:**
  > «Empezamos por el Termostato, donde debemos mantener la cámara dentro de los límites sin límite de energía.»

---

### 4. Estrategia del Termostato (`0:49.5 – 1:23.5`) — *Voz 2*
* **En pantalla:** Barra superior del ciclo (`¿VIVO? → PERCIBE → PIENSA → EJECUTA`), termómetro `[15°, 25°]` con flechas `+ΔT`/`-ΔT` y las 3 zonas (`≥ 23° ON`, `17°–23° target`, `≤ 17° OFF`), más `TARGET ≠ FIN`.
* **Locución:**
  > «Mientras gira el ciclo del agente, en la fase de pensar aplicamos un margen de seguridad del veinte por ciento sobre la amplitud térmica. Si la temperatura entra en la franja superior —desde veintitrés grados— forzamos el frío; si baja al margen inferior —diecisiete grados— lo apagamos; y en el centro seguimos la temperatura orientativa. Muy importante: alcanzar el `target` no acaba el reto, seguimos hasta que DBA Lab devuelva `SUCCEEDED`.»

---

### 5. Demo GUI · Termostato (`1:23.0 – 1:59.0`) — *Voz 2*
* **En pantalla:** La barra superior del ciclo va marcando `1. ¿VIVO? → 2. PERCIBE → 3. PIENSA → 4. EJECUTA` en cada uno de los 16 pasos del visor **`DBA Lab · Termostato`** hasta `STAGE 01 CLEAR!`.
* **Locución:**
  > «Aquí lo vemos en directo sobre nuestro visor Swing. Arriba podéis seguir en cada paso cómo el agente comprueba que está activo, lee la temperatura, decide encender o apagar y manda la acción. Ante una subida entra en margen y enfría en cian; cuando llega una perturbación fría por debajo de diecisiete grados apaga al instante. Tras dieciséis pasos, DBA Lab confirma el éxito y la ventana programa su auto-cierre a los quince segundos.»

---

### 6. Bloque 2 · Stage 02: Grid 2D (`1:58.5 – 2:03.5`) — *Voz 3*
* **En pantalla:** Cuadrícula + brújula `N/E/S/O`, chips `position`, `bumpers`, `target`, `⚡ ENERGÍA FINITA` y `☁ MAPA OCULTO`.
* **Locución:**
  > «Pasamos al bloque de Grid 2D: ahora el mapa está oculto, la energía es finita y cualquier choque termina la partida.»

---

### 7. Estrategia de Grid 2D (`2:03.0 – 2:51.0`) — *Voz 3*

#### 7A · Ciclo y Modo 1: Directo (`2:03.0 – 2:19.0`)
* **En pantalla:** Los 4 bloques del ciclo aplicados a Grid (`¿VIVO?` → `pos · bumpers · ⚡` → `Directo / Bug0 / BFS` → `N/E/S/O`), seguido del mini-tablero con flechas azules reduciendo Manhattan `d`.
* **Locución:**
  > «En cada turno de Grid el agente sigue el mismo ciclo: comprueba si está vivo, lee posición, bumpers y energía, decide el movimiento en uno de sus tres modos y ejecuta un paso cardinal. Por defecto usa el Modo 1, Avance directo: tira hacia una casilla libre no visitada que reduzca la distancia Manhattan a la meta.»

#### 7B · Modo 2: Rodeo Bug0 + Antibucles (`2:19.0 – 2:34.0`)
* **En pantalla:** Mini-tablero chocando con muro (`d₀ = 3`), rodeando con mano derecha, saliendo al mejorar `d₀`, y alerta roja `↻ (pos, rumbo) → BFS`.
* **Locución:**
  > «Si un muro le bloquea, pasa al Modo 2, Rodeo Bug0: guarda la distancia de contacto `d₀`, bordea el obstáculo por mano derecha o izquierda y retoma el avance directo cuando está más cerca. Y si detecta que repite posición y rumbo en un bucle, corta el rodeo.»

#### 7C · Modo 3: Fronteras BFS y Prioridad (`2:34.0 – 2:51.0`)
* **En pantalla:** Mini-tablero con niebla oscura, números de onda BFS (`1, 2, 3`), fronteras `F` en púrpura, poda `pasos + d(F, M) ≤ ⚡` y los 4 nodos de prioridad.
* **Locución:**
  > «Ahí activa el Modo 3, Exploración BFS: lanza una búsqueda en anchura sobre las celdas libres conocidas para ir a la mejor frontera que quepa en la energía restante. Así, en cada turno prioriza: ruta BFS a meta si la conoce, avance directo, rodeo o nueva frontera.»

---

### 8. Demo GUI · Grid 2D (`2:50.5 – 3:48.5`) — *Voz 3*

#### Nivel 1 · Barrera en U (`2:50.5 – 3:18.0`)
* **En pantalla:** Barra superior del ciclo + ventana **`DBA Lab · Grid`** en *Barrera en U*. Pasa de `Avance directo` a `Rodeo · mano derecha` y remata con `Ruta conocida · BFS`. Aviso `AUTO-AVANCE 8 s`.
* **Locución:**
  > «En el visor de Grid vemos los dos niveles con el ciclo activo en tiempo real arriba. En el primer nivel —la barrera en U— el agente baja en avance directo, choca con la base, activa el rodeo por la derecha y en cuanto ve el camino despejado cierra por BFS hasta la meta. Al terminar, espera ocho segundos y pasa solo al siguiente reto.»

#### Nivel 2 · Isla + Barrera en C (`3:18.0 – 3:48.5`)
* **En pantalla:** *Barrera en C*: el agente rodea la isla izquierda (`Rodeo · mano izquierda`), detecta el bucle, cambia a **`Exploración · BFS`** en púrpura para salir por arriba, bordea la gran C con `Rodeo · mano derecha` y entra en `M` con `Ruta conocida · BFS`. Salta `★ STAGE 02 CLEAR!`.
* **Locución:**
  > «El segundo nivel muestra toda la estrategia junta. Primero entra en una trampa cerrada y la bordea con mano izquierda; al completar la vuelta detecta el bucle, salta a Exploración BFS y escapa hacia el norte. Luego avanza, rodea la barrera en C por la derecha y remata con ruta óptima BFS hasta alcanzar la meta.»

---

### 9. Retos, Soluciones y Cierre (`3:48.0 – 4:05.0`) — *Voz 3 / Todos*
* **En pantalla:** 4 tarjetas visuales (`Bucles → (pos, rumbo) + BFS`, `Energía → Poda Manhattan`, `Mapa oculto → Mapa + Fronteras`, `Fallos HTTP → GET diagnóstico`) y cierre `MISSION COMPLETE`.
* **Locución:**
  > «Como veis, pudimos resolver los bucles, la energía limitada, la niebla del mapa y los posibles fallos de red. Con esta arquitectura completamos el termostato y los dieciocho retos en Grid. ¡Muchas gracias!»
