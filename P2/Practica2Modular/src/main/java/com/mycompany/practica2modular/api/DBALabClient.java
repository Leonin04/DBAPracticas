package com.mycompany.practica2modular.api;

import com.google.gson.JsonObject;
import java.io.File;
import java.io.FileInputStream;
import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.List;
import java.util.Properties;

/**
 * Cliente HTTP reutilizable para comunicarse con la API REST de DBA Lab (/api/v1).
 * Independiente del entorno (sirve tanto para Termostato como para Grid 2D).
 */
public class DBALabClient {

    private static final List<String> RUTAS_ENV = List.of(
            ".env",
            "Practica2Modular/.env",
            "../.env"
    );

    private final String url;
    private final String token;
    private final HttpClient cliente;

    /** Crea el cliente cargando la URL y el token desde .env o las variables de entorno. */
    public DBALabClient() {
        this(obtenerConfiguracion("DBA_LAB_URL"), obtenerConfiguracion("DBA_TOKEN"));
    }

    /** Crea el cliente validando y normalizando la URL base (/api/v1) y el token Bearer. */
    public DBALabClient(String url, String token) {
        if (url != null && !url.isBlank() && token != null && !token.isBlank()) {
            String base;
            if (url.endsWith("/")) {
                base = url.substring(0, url.length() - 1);
            } else {
                base = url;
            }

            if (base.endsWith("/api/v1")) {
                this.url = base;
            } else {
                this.url = base + "/api/v1";
            }
            this.token = token;
        } else {
            throw new IllegalArgumentException("La URL y el token no pueden ser nulos ni vacíos");
        }
        this.cliente = HttpClient.newBuilder()
                .connectTimeout(Duration.ofSeconds(10))
                .build();
    }

    /** Lee una clave de configuración desde el archivo .env o, en su defecto, del sistema. */
    private static String obtenerConfiguracion(String clave) {
        String resultado = null;
        File envFile = buscarArchivoEnv();

        if (envFile == null) {
            String envSistema = System.getenv(clave);
            if (envSistema != null && !envSistema.isBlank()) {
                resultado = envSistema.trim();
            } else {
                throw new IllegalStateException(
                        "No se ha encontrado el archivo .env. Asegúrate de crearlo en la carpeta P2 a partir de .env.example.");
            }
        } else {
            try (FileInputStream in = new FileInputStream(envFile)) {
                Properties props = new Properties();
                props.load(in);
                String val = props.getProperty(clave);
                if (val == null || val.isBlank()) {
                    throw new IllegalStateException(
                            "La propiedad '" + clave + "' no está definida o está vacía en el archivo .env.");
                }
                val = val.trim();
                if ((val.startsWith("\"") && val.endsWith("\"")) || (val.startsWith("'") && val.endsWith("'"))) {
                    val = val.substring(1, val.length() - 1);
                }
                resultado = val;
            } catch (IOException e) {
                throw new RuntimeException("Error al leer el archivo .env: " + envFile.getAbsolutePath(), e);
            }
        }

        return resultado;
    }

    /** Busca el archivo .env en las rutas habituales del proyecto. */
    private static File buscarArchivoEnv() {
        File archivoEncontrado = null;
        int i = 0;

        while (i < RUTAS_ENV.size() && archivoEncontrado == null) {
            File candidato = new File(RUTAS_ENV.get(i));
            if (candidato.exists() && candidato.isFile()) {
                archivoEncontrado = candidato;
            }
            i++;
        }

        return archivoEncontrado;
    }

    /** Construye una petición HTTP GET autenticada hacia el endpoint indicado. */
    private HttpRequest crearPeticionGet(String endpoint) {
        return HttpRequest.newBuilder(URI.create(this.url + endpoint))
                .timeout(Duration.ofSeconds(20))
                .header("Authorization", "Bearer " + this.token)
                .GET()
                .build();
    }

    /** Construye una petición HTTP POST autenticada, con o sin cuerpo JSON. */
    private HttpRequest crearPeticionPost(String endpoint, String jsonBody) {
        HttpRequest.Builder builder = HttpRequest.newBuilder(URI.create(this.url + endpoint))
                .timeout(Duration.ofSeconds(20))
                .header("Authorization", "Bearer " + this.token);
        if (jsonBody != null && !jsonBody.isBlank()) {
            builder.header("Content-Type", "application/json");
            builder.POST(HttpRequest.BodyPublishers.ofString(jsonBody));
        } else {
            builder.POST(HttpRequest.BodyPublishers.noBody());
        }
        return builder.build();
    }

    /** Envía la petición HTTP de forma síncrona y devuelve la respuesta como texto. */
    private HttpResponse<String> enviarPeticion(HttpRequest peticion) {
        HttpResponse<String> respuesta = null;
        try {
            respuesta = this.cliente.send(peticion, HttpResponse.BodyHandlers.ofString());
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new RuntimeException("Petición interrumpida", e);
        } catch (IOException e) {
            throw new RuntimeException("Error de comunicación de red con DBA Lab", e);
        }
        return respuesta;
    }

    /** Obtiene el listado JSON de retos disponibles en el servidor (GET /challenges). */
    public String descubrirRetos() {
        String cuerpoRespuesta = null;
        HttpRequest peticion = crearPeticionGet("/challenges");
        HttpResponse<String> respuesta = enviarPeticion(peticion);
        if (respuesta.statusCode() == 200) {
            cuerpoRespuesta = respuesta.body();
        } else {
            throw new RuntimeException("Error al descubrir retos (HTTP " + respuesta.statusCode() + "): " + respuesta.body());
        }
        return cuerpoRespuesta;
    }

    /** Inicia un nuevo run para el reto indicado (POST /runs). */
    public String iniciarRun(long challengeId) {
        String cuerpoRespuesta = null;
        JsonObject body = new JsonObject();
        body.addProperty("challengeId", challengeId);
        HttpRequest peticion = crearPeticionPost("/runs", body.toString());
        HttpResponse<String> respuesta = enviarPeticion(peticion);
        if (respuesta.statusCode() == 200 || respuesta.statusCode() == 201) {
            cuerpoRespuesta = respuesta.body();
        } else {
            throw new RuntimeException("Error al iniciar Run (HTTP " + respuesta.statusCode() + "): " + respuesta.body());
        }
        return cuerpoRespuesta;
    }

    /** Solicita la lectura de un sensor del run activo (POST /runs/{runId}/perceptions/{sensorId}). */
    public String consultarSensor(String runId, String sensorId) {
        String cuerpoRespuesta = null;
        HttpRequest peticion = crearPeticionPost("/runs/" + runId + "/perceptions/" + sensorId, null);
        HttpResponse<String> respuesta = enviarPeticion(peticion);
        if (respuesta.statusCode() == 200 || respuesta.statusCode() == 201) {
            cuerpoRespuesta = respuesta.body();
        } else {
            throw new RuntimeException("Error al consultar sensor (HTTP " + respuesta.statusCode() + "): " + respuesta.body());
        }
        return cuerpoRespuesta;
    }

    /** Envía una acción al run activo (POST /runs/{runId}/actions). */
    public String ejecutarAccion(String runId, String actionCode) {
        String cuerpoRespuesta = null;
        JsonObject body = new JsonObject();
        body.addProperty("actionCode", actionCode);
        HttpRequest peticion = crearPeticionPost("/runs/" + runId + "/actions", body.toString());
        HttpResponse<String> respuesta = enviarPeticion(peticion);
        if (respuesta.statusCode() == 200 || respuesta.statusCode() == 201) {
            cuerpoRespuesta = respuesta.body();
        } else {
            throw new RuntimeException("Error al ejecutar acción (HTTP " + respuesta.statusCode() + "): " + respuesta.body());
        }
        return cuerpoRespuesta;
    }

    /** Consulta el estado oficial de un run (GET /runs/{runId}). */
    public String consultarEstadoRun(String runId) {
        String cuerpoRespuesta = null;
        HttpRequest peticion = crearPeticionGet("/runs/" + runId);
        HttpResponse<String> respuesta = enviarPeticion(peticion);
        if (respuesta.statusCode() == 200 || respuesta.statusCode() == 201) {
            cuerpoRespuesta = respuesta.body();
        } else {
            throw new RuntimeException("Error al comprobar estado de la run (HTTP " + respuesta.statusCode() + "): " + respuesta.body());
        }
        return cuerpoRespuesta;
    }

    /** Solicita el cierre expreso de un run activo (POST /runs/{runId}/close). */
    public String cerrarRun(String runId) {
        String cuerpoRespuesta = null;
        HttpRequest peticion = crearPeticionPost("/runs/" + runId + "/close", null);
        HttpResponse<String> respuesta = enviarPeticion(peticion);
        if (respuesta.statusCode() == 200 || respuesta.statusCode() == 201) {
            cuerpoRespuesta = respuesta.body();
        } else {
            throw new RuntimeException("Error al cerrar run (HTTP " + respuesta.statusCode() + "): " + respuesta.body());
        }
        return cuerpoRespuesta;
    }

    /** Consulta la última acción registrada en el run (GET /runs/{runId}/actions/last). */
    public String consultarUltimaAccion(String runId) {
        String cuerpoRespuesta = null;
        HttpRequest peticion = crearPeticionGet("/runs/" + runId + "/actions/last");
        HttpResponse<String> respuesta = enviarPeticion(peticion);
        if (respuesta.statusCode() == 200 || respuesta.statusCode() == 201) {
            cuerpoRespuesta = respuesta.body();
        } else {
            throw new RuntimeException("Error al comprobar última acción en la run (HTTP " + respuesta.statusCode() + "): " + respuesta.body());
        }
        return cuerpoRespuesta;
    }
}
