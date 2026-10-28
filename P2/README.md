# Práctica 2: Percepción y Acción en DBA Lab (Termostato y Grid 2D)

Este repositorio contiene la implementación de los agentes JADE y la infraestructura de comunicación para la **Práctica 2** de la asignatura **Diseño Basado en Agentes (DBA)** de la Universidad de Granada (Curso 2026/2027).

---

## 1. Requisitos previos y Conexión

* **Java:** JDK 21 o superior.
* **Red:** Para que el cliente pueda comunicarse con el servidor oficial de **DBA Lab**, es imprescindible estar conectado a la red universitaria de la UGR o a través de la **VPN de la UGR** (servicio CSIRC).

---

## 2. Configuración de Credenciales (`.env`)

Cada integrante del equipo tiene un **token personal e intransferible**. Por seguridad y para evitar conflictos en Git, las credenciales no se deben escribir directamente en el código Java.

Para configurar tu entorno de trabajo:

1. Crea un archivo llamado `.env` dentro de la carpeta `P2/`:
   ```bash
   cp .env.example .env
   ```
2. Define tus variables en `.env`:
   ```env
   DBA_LAB_URL=http://orca.ugr.es:8080
   DBA_TOKEN=tu_token_personal_aqui
   ```

> [!NOTE]
> El archivo `.env` está añadido al `.gitignore` para garantizar que tus credenciales personales nunca se suban al repositorio remoto.

---

## 3. Cliente de Comunicación: `DBALabClient`

La clase [`DBALabClient`](file:///home/david/5º/PrimerCuatri/DBAPracticas/P2/Termostato/src/main/java/com/mycompany/termostato/DBALabClient.java) abstrae todas las peticiones HTTP/JSON contra la API de DBA Lab (`/api/v1`) utilizando el cliente nativo `java.net.http.HttpClient` de Java.

Está diseñada para ser **100 % reutilizable** tanto en el reto del **Termostato** como en el de **Grid 2D**.

### Inicialización

El cliente lee **únicamente** la configuración desde el archivo `.env` local (buscando automáticamente en `./.env`, `Termostato/.env` o `../.env`).

Si falta el archivo `.env` o alguna de las claves (`DBA_LAB_URL`, `DBA_TOKEN`), lanzará una excepción clara avisando al desarrollador.

```java
import com.mycompany.termostato.DBALabClient;

// Constructor estándar: carga automáticamente desde el archivo .env
DBALabClient cliente = new DBALabClient();

// Constructor explícito (útil para pruebas puntuales o mocks):
// DBALabClient cliente = new DBALabClient("http://orca.ugr.es:8080", "mi_token");
```

---

## 4. Métodos Disponibles

### Descubrimiento de Retos (`descubrirRetos`)
Consulta los retos y capacidades disponibles en el laboratorio (`GET /api/v1/challenges`). **No inicia ningún run ni consume recursos de inactividad.**

* **Firma:** `public String descubrirRetos()`
* **Retorno:** Cadena en formato JSON con la lista de retos activos, tipos de entorno (`THERMOSTAT`, `GRID_2D`), `sensorCodes` y `actionCodes`.
* **Excepciones:** Lanza `RuntimeException` con el código HTTP y mensaje de error si la petición falla (ej. `401 Unauthorized` por token inválido).

#### Ejemplo de uso:
```java
package com.mycompany.termostato;

public class Termostato {
    public static void main(String[] args) {
        try {
            DBALabClient cliente = new DBALabClient();
            String retosJson = cliente.descubrirRetos();
            
            System.out.println("Retos activos en el servidor:");
            System.out.println(retosJson);
        } catch (Exception e) {
            System.err.println("Error al comunicar con DBA Lab: " + e.getMessage());
        }
    }
}
```

---

## 5. Ejecutar el agente del termostato

Desde `P2/Termostato`, con JDK 21 y Maven instalados:

```sh
mvn compile exec:java
```

El proyecto utiliza Gson para interpretar JSON y el `jade/lib/jade.jar` incluido en el repositorio. El main crea un contenedor JADE y arranca `AgenteTermostato`, que elige el primer reto THERMOSTAT compatible descubierto en el servidor.

Los límites y la temperatura orientativa se leen una sola vez. Cada paso lee la temperatura, enciende la refrigeración por encima de la orientativa y la apaga en caso contrario. En el 20 % próximo a cada extremo prioriza alejarse de ese límite. El estado oficial se comprueba tras cada interacción y el agente termina con `doDelete()` al recibir un resultado terminal.

Cada petición tiene un máximo de 20 segundos. Ante un error el agente se detiene sin repetir POST; si conoce el runId, consulta el estado y la última acción. Un run que siga activo requiere revisión y cierre expreso con `cerrarRun(runId)` si se quiere abandonar. Esta política no garantiza superar cualquier perturbación: el resultado válido es el comunicado por DBA Lab.
