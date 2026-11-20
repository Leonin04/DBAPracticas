# Prácticas de Diseño Basado en Agentes (DBA) — Curso 2026/2027

Repositorio del equipo para el desarrollo de las prácticas de **Diseño Basado en Agentes (DBA)** de la Universidad de Granada.

---

## Estructura del repositorio

* **`P2/`** — **Práctica 2: Percepción y Acción en DBA Lab (Termostato y Grid 2D)**
  * **`Practica2Modular/`**: Proyecto Maven principal en Java 21 con JADE 4.6.0 y Gson 2.11.0, organizado de forma modular:
    * `api`: Cliente HTTP (`DBALabClient`), parser común (`DBALabParser`) y records de protocolo (`RetoInfo`, `ControlRun`, `AccionResultado`).
    * `core`: Abstracción de sesión (`EntornoDBA`), agente base JADE (`AgenteBaseDBA`) y comportamiento cíclico (`CicloControlBehaviour`).
    * `termostato`: Entorno, parser, estrategia y agente del bloque **Termostato** (implementado).
    * `grid`: Entorno, parser, modelos (`Posicion`, `ObstaculosAdyacentes`, `Energia`, `DireccionGrid`) y memoria (`MapaGrid`) para el bloque **Grid 2D** (agente y navegación híbrida Bug0 + BFS).
  * **`run_P2.sh`**: Script de compilación y ejecución con menú interactivo para elegir entorno y reto.
  * **`cerrar_run.sh`**: Utilidad para cerrar manualmente un `runId` activo en DBA Lab.
  * **Guías y enunciado**: `Pr2.pdf`, `guia-api-dba-lab.md`, `guia-api-termostato.md`, `guia-api-grid.md`.

---

## Inicio rápido (Práctica 2)

1. Configura tus credenciales personales en `P2/.env` a partir de `P2/.env.example`:
   ```bash
   cp P2/.env.example P2/.env
   ```
2. Conéctate a la red de la UGR o a su VPN (CSIRC).
3. Ejecuta el lanzador desde `P2/`:
   ```bash
   cd P2
   ./run_P2.sh
   ```

Consulta [P2/README.md](P2/README.md) para ver todos los detalles de arquitectura, comandos y cierre manual de runs.
