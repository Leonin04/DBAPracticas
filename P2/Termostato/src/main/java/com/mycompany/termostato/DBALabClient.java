/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package com.mycompany.termostato;

import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.net.URI;
import java.time.Duration;
import java.io.IOException;

import java.io.FileInputStream;
import java.io.File;
import java.util.Properties;

/**
 *
 * @author david
 */
public class DBALabClient {

    private final String url;
    private final String token;
    private final HttpClient cliente;

    public DBALabClient() {
        this(obtenerConfiguracion("DBA_LAB_URL"), obtenerConfiguracion("DBA_TOKEN"));
    }

    public DBALabClient(String url, String token) {

        if (url != null && token != null) {
            String base = url.endsWith("/") ? url.substring(0, url.length() - 1) : url;
            this.url = base.endsWith("/api/v1") ? base : base + "/api/v1"; //Por si usamos localhost, que no se pierda el /v1/...
            this.token = token;
        } else {
            throw new IllegalArgumentException("La URL y el token no pueden ser nulos ni vacíos");
        }
        this.cliente = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(10)).build();

    }

    private static String obtenerConfiguracion(String clave) {
        File envFile = new File(".env");
        if (!envFile.exists()) {
            envFile = new File("Termostato/.env"); // Por si se ejecuta desde P2
        }
        if (!envFile.exists()) {
            envFile = new File("../.env"); // Por si se ejecuta desde la subcarpeta Termostato
        }

        if (!envFile.exists()) {
            throw new IllegalStateException("No se ha encontrado el archivo .env. Asegúrate de crearlo en la carpeta P2 a partir de .env.example.");
        }

        try (FileInputStream in = new FileInputStream(envFile)) {
            Properties props = new Properties();
            props.load(in);
            String val = props.getProperty(clave);
            if (val == null || val.isBlank()) {
                throw new IllegalStateException("La propiedad '" + clave + "' no está definida o está vacía en el archivo .env.");
            }
            val = val.trim();
            if ((val.startsWith("\"") && val.endsWith("\"")) || (val.startsWith("'") && val.endsWith("'"))) {
                val = val.substring(1, val.length() - 1);
            }
            return val;
        } catch (IOException e) {
            throw new RuntimeException("Error al leer el archivo .env: " + envFile.getAbsolutePath(), e);
        }
    }

    private HttpRequest crearPeticionGet(String endpoint) {
        return HttpRequest.newBuilder(URI.create(this.url + endpoint)).timeout(Duration.ofSeconds(20)).header("Authorization", "Bearer " + this.token).GET().build();
    }

    private HttpRequest crearPeticionPost(String endpoint, String jsonBody) {
        HttpRequest.Builder builder = HttpRequest.newBuilder(URI.create(this.url + endpoint)).timeout(Duration.ofSeconds(20)).header("Authorization", "Bearer " + this.token);
        if (jsonBody != null && !jsonBody.isBlank()) {
            builder.header("Content-Type", "application/json");
            builder.POST(HttpRequest.BodyPublishers.ofString(jsonBody));
        } else {
            builder.POST(HttpRequest.BodyPublishers.noBody());
        }

        return builder.build();
    }

    private HttpResponse<String> enviarPeticion(HttpRequest peticion) {
        try {
            return this.cliente.send(peticion, HttpResponse.BodyHandlers.ofString());
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new RuntimeException("Petición interrumpida", e);
        } catch (IOException e) {
            throw new RuntimeException("Error de comunicación de red con DBA Lab", e);
        }
    }

    public String descubrirRetos() {
        HttpRequest peticion = crearPeticionGet("/challenges");
        HttpResponse<String> respuesta = enviarPeticion(peticion);
        if (respuesta.statusCode() == 200) {
            return respuesta.body();
        } else {
            throw new RuntimeException("Error al descubrir retos (HTTP " + respuesta.statusCode() + "): " + respuesta.body());
        }
    }

    public String iniciarRun(long challengeId) {
        String json = "{\"challengeId\":" + challengeId + "}";
        HttpRequest peticion = crearPeticionPost("/runs", json);
        HttpResponse<String> respuesta = enviarPeticion(peticion);
        if (respuesta.statusCode() == 200 || respuesta.statusCode() == 201) {
            return respuesta.body();
        } else {
            throw new RuntimeException("Error al iniciar Run (HTTP " + respuesta.statusCode() + "): " + respuesta.body());
        }
    }

    public String consultarSensor(String runId, String sensorId) {
        HttpRequest peticion = crearPeticionPost("/runs/" + runId + "/perceptions/" + sensorId, null);
        HttpResponse<String> respuesta = enviarPeticion(peticion);
        if (respuesta.statusCode() == 200 || respuesta.statusCode() == 201) {
            return respuesta.body();
        } else {
            throw new RuntimeException("Error al consultar sensor (HTTP " + respuesta.statusCode() + "): " + respuesta.body());
        }
    }

    public String ejecutarAccion(String runId, String actionCode) {
        String json = "{\"actionCode\":\"" + actionCode + "\"}";
        HttpRequest peticion = crearPeticionPost("/runs/" + runId + "/actions", json);
        HttpResponse<String> respuesta = enviarPeticion(peticion);
        if (respuesta.statusCode() == 200 || respuesta.statusCode() == 201) {
            return respuesta.body();
        } else {
            throw new RuntimeException("Error al ejecutar accion (HTTP " + respuesta.statusCode() + "): " + respuesta.body());
        }
    }
    
    public String consultarEstadoRun(String runId){
        HttpRequest peticion = crearPeticionGet("/runs/" + runId);
        HttpResponse<String> respuesta = enviarPeticion(peticion);
        if (respuesta.statusCode() == 200 || respuesta.statusCode() == 201) {
            return respuesta.body();
        } else {
            throw new RuntimeException("Error al comprobar estado de la run (HTTP " + respuesta.statusCode() + "): " + respuesta.body());
        }
    }
    
    public String cerrarRun(String runId){
         HttpRequest peticion = crearPeticionPost("/runs/" + runId + "/close",null);
        HttpResponse<String> respuesta = enviarPeticion(peticion);
        if (respuesta.statusCode() == 200 || respuesta.statusCode() == 201) {
            return respuesta.body();
        } else {
            throw new RuntimeException("Error al cerrar run (HTTP " + respuesta.statusCode() + "): " + respuesta.body());
        }
    }
    
    public String consultarUltimaAccion(String runId){
         HttpRequest peticion = crearPeticionGet("/runs/" + runId + "/actions/last");
        HttpResponse<String> respuesta = enviarPeticion(peticion);
        if (respuesta.statusCode() == 200 || respuesta.statusCode() == 201) {
            return respuesta.body();
        } else {
            throw new RuntimeException("Error al comprobar ultima accion en la run (HTTP " + respuesta.statusCode() + "): " + respuesta.body());
        }
    }

}
