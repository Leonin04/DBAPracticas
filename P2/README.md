# Práctica 2: Percepción y Acción en DBA Lab (Termostato y Grid 2D)

Este directorio contiene la implementación modular de los agentes JADE y la infraestructura de comunicación para la **Práctica 2** de **Diseño Basado en Agentes (DBA)** (Universidad de Granada, Curso 2026/2027).

---

## 1. Requisitos previos y Conexión

* **Java:** JDK 21 o superior.
* **Maven** (opcional si usas el script `./run_P2.sh`, que compila directamente con `javac`).
* **Red:** Para comunicar con el servidor oficial de **DBA Lab**, es imprescindible estar dentro de la red de la UGR o conectado mediante la **VPN de la UGR** (CSIRC).

---

## 2. Configuración de Credenciales (`.env`)

Cada integrante del equipo tiene un **token personal e intransferible** que no debe escribirse en el código fuente ni subirse a Git.

1. Crea el archivo `.env` dentro de `P2/`:
   ```bash
   cp .env.example .env
   ```
2. Completa tus variables en `P2/.env`:
   ```env
   DBA_LAB_URL=http://orca.ugr.es:8080
   DBA_TOKEN=tu_token_personal_aqui
   ```

> [!NOTE]
> El archivo `.env` está incluido en `.gitignore` para evitar que las credenciales personales se suban al repositorio remoto.

---

## 3. Arquitectura del proyecto (`Practica2Modular`)

El proyecto sigue una arquitectura modular en `P2/Practica2Modular/src/main/java/com/mycompany/practica2modular/` con separación estricta de responsabilidades y programación estructurada:

```text
com.mycompany.practica2modular
├── Practica2Modular.java        # Lanzador único (menú interactivo o argumentos)
├── api/                         # Comunicación HTTP y protocolo común DBA Lab
│   ├── DBALabClient.java        # Cliente HTTP/JSON (java.net.http.HttpClient)
│   ├── DBALabParser.java        # Parseo común (retos, control y acciones)
│   ├── RetoInfo.java            # Record con metadatos del reto
│   ├── ControlRun.java          # Record con el estado de control del run
│   └── AccionResultado.java     # Record con el resultado de una acción
├── core/                        # Núcleo JADE y sesión común reutilizable
│   ├── EntornoDBA.java          # Ciclo de vida del run y abstracción de la API
│   └── AgenteBaseDBA.java       # Agente base JADE (desacoplado de la API)
├── termostato/                  # Bloque Termostato (completo)
│   ├── agente/                  # Agente JADE, comportamiento y estrategia
│   │   ├── AgenteTermostato.java
│   │   ├── ControlTermostatoBehaviour.java
│   │   └── EstrategiaTermostato.java
│   ├── entorno/                 # Encapsulación de sensores/acciones y parseo
│   │   ├── EntornoTermostato.java
│   │   └── TermostatoParser.java
│   ├── modelo/                  # Tipos de dominio y vistas inmutables
│   │   ├── LimitesTermostato.java
│   │   └── VistaTermostato.java
│   └── ui/                      # Visor Swing en directo para el termostato
│       ├── SesionVisorTermostato.java
│       └── VisorTermostato.java
└── grid/                        # Bloque Grid 2D
    ├── agente/                  # Agente JADE, navegación, estrategias y memoria
    │   ├── AgenteGrid.java
    │   ├── NavegacionGridBehaviour.java
    │   ├── EstrategiaGrid.java
    │   ├── EstrategiaHibridaGrid.java
    │   ├── BusquedaGrid.java
    │   ├── ContactoGrid.java
    │   ├── RutaGrid.java
    │   └── MapaGrid.java
    ├── entorno/                 # Encapsulación de sensores/acciones y parseo
    │   ├── EntornoGrid.java
    │   └── GridParser.java
    ├── modelo/                  # Tipos de dominio y vistas inmutables
    │   ├── Posicion.java
    │   ├── DireccionGrid.java
    │   ├── ObstaculosAdyacentes.java
    │   ├── Energia.java
    │   └── VistaGrid.java
    └── ui/                      # Visor Swing en directo para Grid 2D
        ├── SesionVisorGrid.java
        └── VisorGrid.java
```

---

## 4. Compilación y Ejecución

Desde la carpeta `P2/`:

* **Lanzar el menú interactivo** (permite elegir entre Termostato o Grid 2D y un `challengeId` opcional):
  ```bash
  ./run_P2.sh
  ```
* **Lanzar directamente por argumentos:**
  ```bash
  ./run_P2.sh -- termostato
  ./run_P2.sh -- grid 42
  ```
* **Solo compilar o limpiar:**
  ```bash
  ./run_P2.sh -c --only-compile
  ./run_P2.sh --clean
  ```

También puedes compilar y ejecutar con Maven desde `P2/Practica2Modular/`:
```bash
mvn compile exec:java
```

---

## 5. Cerrar un run activo manualmente

Si una ejecución queda activa tras una interrupción o error, puedes cerrarla expresamente (`POST /api/v1/runs/{runId}/close`) con:

```bash
./cerrar_run.sh <runId>
```

Si lo ejecutas sin argumentos (`./cerrar_run.sh`), te pedirá el `runId` por consola.

## Visores en directo

Desde `P2/`, con una sesión gráfica y la conexión habitual a DBA Lab:

```bash
./run_P2.sh -- termostato-gui
./run_P2.sh -- grid-gui
```

Cada visor empieza en el primer reto compatible, por orden de ID. Puedes añadir un ID para empezar en otro reto. Cuando termine la ejecución, pulsa **Siguiente reto** o la tecla **S** para abrir el siguiente en la misma ventana. En Grid muestra el mapa que el agente va descubriendo, el modo de navegación, el siguiente movimiento, los pasos y la energía; en Termostato muestra el indicador térmico de la cámara respecto a los límites y el margen del 20 %, la evolución de temperatura por paso y el estado de la refrigeración. El resultado oficial queda visible al terminar. Cerrar la ventana deja que el agente termine su ejecución.
