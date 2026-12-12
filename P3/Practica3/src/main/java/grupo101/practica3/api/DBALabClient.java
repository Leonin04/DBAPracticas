package grupo101.practica3.api;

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
import java.util.Optional;
import java.util.Properties;

/**
 * Cliente HTTP reutilizable para comunicarse con la API REST de DBA Lab (/api/v1).
 * Soporta descubrimiento de retos y participantes, operaciones por rol (/agents/{agentTypeId}),
 * errores HTTP estructurados y recuperación ante resultados inciertos (503 RESULT_UNCONFIRMED).
 */
public class DBALabClient {

    private static final List<String> RUTAS_ENV = List.of(
            ".env",
            "Practica3/.env",
            "../.env"
    );

    private static final int MAX_REINTENTOS_BUSY = 6;
    private static final int MAX_REINTENTOS_RED = 4;
    private static final int MAX_SONDEOS_RECUPERACION = 12;
    private static final long PAUSA_REINTENTO_MS = 250L;
    private static final long PAUSA_RED_MS = 150L;

    private final String url;
    private final String token;
    private final HttpClient cliente;
    private final DBALabParser parser;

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
        this.parser = new DBALabParser();
    }

    /** Obtiene el listado JSON de retos disponibles en el servidor (GET /challenges). */
    public String descubrirRetos() {
        HttpRequest peticion = crearPeticionGet("/challenges");
        return ejecutarPeticionIdempotente(peticion, "Error al descubrir retos");
    }

    /** Obtiene el detalle JSON de un reto, incluyendo missionType y agents (GET /challenges/{challengeId}). */
    public String obtenerDetalleReto(long challengeId) {
        HttpRequest peticion = crearPeticionGet("/challenges/" + challengeId);
        return ejecutarPeticionIdempotente(peticion, "Error al obtener detalle del reto " + challengeId);
    }

    /** Inicia un nuevo run para el reto indicado (POST /runs). */
    public String iniciarRun(long challengeId) {
        JsonObject body = new JsonObject();
        body.addProperty("challengeId", challengeId);
        HttpRequest peticion = crearPeticionPost("/runs", body.toString());
        return ejecutarPeticionOk(peticion, "Error al iniciar run para reto " + challengeId);
    }

    /** Consulta el estado oficial de un run (GET /runs/{runId}). */
    public String consultarEstadoRun(String runId) {
        validarNoVacio(runId, "runId");
        HttpRequest peticion = crearPeticionGet("/runs/" + runId);
        return ejecutarPeticionIdempotente(peticion, "Error al comprobar estado del run " + runId);
    }

    /** Solicita el cierre expreso de un run activo (POST /runs/{runId}/close). */
    public String cerrarRun(String runId) {
        validarNoVacio(runId, "runId");
        HttpRequest peticion = crearPeticionPost("/runs/" + runId + "/close", null);
        return ejecutarPeticionOk(peticion, "Error al cerrar run " + runId);
    }

    /**
     * Solicita la lectura de un sensor para un participante concreto
     * (POST /runs/{runId}/agents/{agentTypeId}/perceptions/{sensorId}).
     */
    public String consultarSensor(String runId, String agentTypeId, String sensorId) {
        validarNoVacio(sensorId, "sensorId");
        String ruta = rutaAgente(runId, agentTypeId, "/perceptions/" + sensorId);
        HttpRequest peticion = crearPeticionPost(ruta, null);
        return ejecutarPeticionIdempotente(peticion, "Error al consultar sensor " + sensorId);
    }

    /** Sobrecarga de compatibilidad con P2 (selecciona por defecto el rol PRINCIPAL). */
    public String consultarSensor(String runId, String sensorId) {
        validarNoVacio(runId, "runId");
        validarNoVacio(sensorId, "sensorId");
        HttpRequest peticion = crearPeticionPost("/runs/" + runId + "/perceptions/" + sensorId, null);
        return ejecutarPeticionIdempotente(peticion, "Error al consultar sensor " + sensorId);
    }

    /**
     * Envía una acción sin campo request para un participante concreto
     * (POST /runs/{runId}/agents/{agentTypeId}/actions).
     */
    public String ejecutarAccion(String runId, String agentTypeId, String actionCode) {
        return ejecutarAccion(runId, agentTypeId, actionCode, null);
    }

    /**
     * Envía una acción con campo request opcional para un participante concreto
     * (POST /runs/{runId}/agents/{agentTypeId}/actions).
     */
    public String ejecutarAccion(String runId, String agentTypeId, String actionCode, JsonObject request) {
        validarNoVacio(actionCode, "actionCode");
        String ruta = rutaAgente(runId, agentTypeId, "/actions");
        JsonObject cuerpo = construirCuerpoAccion(actionCode, request);
        HttpRequest peticion = crearPeticionPost(ruta, cuerpo.toString());
        return ejecutarPeticionOk(peticion, "Error al ejecutar acción " + actionCode);
    }

    /** Sobrecarga de compatibilidad con P2 (selecciona por defecto el rol PRINCIPAL). */
    public String ejecutarAccion(String runId, String actionCode) {
        validarNoVacio(runId, "runId");
        validarNoVacio(actionCode, "actionCode");
        JsonObject cuerpo = construirCuerpoAccion(actionCode, null);
        HttpRequest peticion = crearPeticionPost("/runs/" + runId + "/actions", cuerpo.toString());
        return ejecutarPeticionOk(peticion, "Error al ejecutar acción " + actionCode);
    }

    /**
     * Consulta un registro de acción concreto de un participante
     * (GET /runs/{runId}/agents/{agentTypeId}/actions/{actionId}).
     */
    public String consultarAccion(String runId, String agentTypeId, long actionId) {
        String ruta = rutaAgente(runId, agentTypeId, "/actions/" + actionId);
        HttpRequest peticion = crearPeticionGet(ruta);
        return ejecutarPeticionIdempotente(peticion, "Error al consultar acción " + actionId);
    }

    /**
     * Consulta la última acción registrada por un participante
     * (GET /runs/{runId}/agents/{agentTypeId}/actions/last).
     */
    public String consultarUltimaAccion(String runId, String agentTypeId) {
        String ruta = rutaAgente(runId, agentTypeId, "/actions/last");
        HttpRequest peticion = crearPeticionGet(ruta);
        return ejecutarPeticionIdempotente(peticion, "Error al consultar última acción del participante " + agentTypeId);
    }

    /** Sobrecarga de compatibilidad con P2 (GET /runs/{runId}/actions/last). */
    public String consultarUltimaAccion(String runId) {
        validarNoVacio(runId, "runId");
        HttpRequest peticion = crearPeticionGet("/runs/" + runId + "/actions/last");
        return ejecutarPeticionIdempotente(peticion, "Error al comprobar última acción en el run " + runId);
    }

    /**
     * Ejecuta una acción gestionando reintentos ante 409 RUN_BUSY, recuperación ante
     * 503 RESULT_UNCONFIRMED y cortes transitorios de conexión keep-alive sin duplicar acciones.
     */
    public AccionResultado ejecutarAccionSegura(
            String runId,
            String agentTypeId,
            String actionCode,
            JsonObject request,
            Long ultimoActionIdConfirmado) {

        AccionResultado resultado = null;
        int intentosBusy = 0;
        int intentosRed = 0;
        boolean completado = false;

        while (!completado) {
            try {
                String json = ejecutarAccion(runId, agentTypeId, actionCode, request);
                AccionResultado inicial = parser.parsearResultadoAccion(json);
                resultado = esperarFinAccion(runId, agentTypeId, inicial);
                completado = true;
            } catch (DBALabException e) {
                if (e.esRunOcupado() && intentosBusy < MAX_REINTENTOS_BUSY) {
                    intentosBusy++;
                    esperarPausa(PAUSA_REINTENTO_MS);
                } else if (e.esResultadoSinConfirmar()) {
                    Optional<AccionResultado> recuperado = recuperarAccionIncierta(
                            runId, agentTypeId, actionCode, request, ultimoActionIdConfirmado);
                    if (recuperado.isPresent()) {
                        resultado = recuperado.get();
                        completado = true;
                    } else {
                        throw e;
                    }
                } else {
                    throw e;
                }
            } catch (RuntimeException e) {
                if (esErrorDeRedTransitorio(e)) {
                    Optional<AccionResultado> yaRegistrada = buscarAccionYaRegistrada(
                            runId, agentTypeId, actionCode, request, ultimoActionIdConfirmado);
                    if (yaRegistrada.isPresent()) {
                        resultado = esperarFinAccion(runId, agentTypeId, yaRegistrada.get());
                        completado = true;
                    } else if (intentosRed < MAX_REINTENTOS_RED) {
                        intentosRed++;
                        esperarPausa(PAUSA_RED_MS * intentosRed);
                    } else {
                        throw e;
                    }
                } else {
                    throw e;
                }
            }
        }

        return resultado;
    }

    /**
     * Intenta recuperar el resultado de una acción cuya respuesta se perdió o devolvió
     * 503 RESULT_UNCONFIRMED consultando GET /actions/last para ese participante.
     */
    public Optional<AccionResultado> recuperarAccionIncierta(
            String runId,
            String agentTypeId,
            String actionCode,
            JsonObject request,
            Long ultimoActionIdConfirmado) {

        AccionResultado recuperado = null;
        int intento = 0;

        while (intento < MAX_SONDEOS_RECUPERACION && recuperado == null) {
            Optional<AccionResultado> candidato = consultarUltimaAccionOpcional(runId, agentTypeId);
            if (candidato.isPresent()) {
                AccionResultado registro = candidato.get();
                boolean esPosterior = esActionIdPosterior(registro.actionId(), ultimoActionIdConfirmado);
                boolean mismaPeticion = registro.coincideEntrada(actionCode, request);

                if (esPosterior && mismaPeticion) {
                    recuperado = esperarFinAccion(runId, agentTypeId, registro);
                }
            }

            if (recuperado == null) {
                intento++;
                if (intento < MAX_SONDEOS_RECUPERACION) {
                    esperarPausa(PAUSA_REINTENTO_MS);
                }
            }
        }

        return Optional.ofNullable(recuperado);
    }

    /**
     * Si una acción sigue en estado STARTED y tiene actionId, sondea GET /actions/{actionId}
     * hasta que alcance su estado definitivo.
     */
    public AccionResultado esperarFinAccion(String runId, String agentTypeId, AccionResultado inicial) {
        AccionResultado actual = inicial;
        int sondeo = 0;

        while (actual != null && actual.isEnCurso() && actual.actionId() != null && sondeo < MAX_SONDEOS_RECUPERACION) {
            esperarPausa(PAUSA_REINTENTO_MS);
            String json = consultarAccion(runId, agentTypeId, actual.actionId());
            actual = parser.parsearResultadoAccion(json);
            sondeo++;
        }

        return actual;
    }

    /** Consulta /actions/last devolviendo vacío si todavía no existe ninguna acción para el rol. */
    private Optional<AccionResultado> consultarUltimaAccionOpcional(String runId, String agentTypeId) {
        Optional<AccionResultado> resultado = Optional.empty();
        try {
            String json = consultarUltimaAccion(runId, agentTypeId);
            resultado = Optional.of(parser.parsearResultadoAccion(json));
        } catch (DBALabException e) {
            if (e.getStatusCode() != 404) {
                throw e;
            }
        }
        return resultado;
    }

    /** Construye la ruta común /runs/{runId}/agents/{agentTypeId}{sufijo}. */
    private static String rutaAgente(String runId, String agentTypeId, String sufijo) {
        validarNoVacio(runId, "runId");
        validarNoVacio(agentTypeId, "agentTypeId");
        return "/runs/" + runId + "/agents/" + agentTypeId + sufijo;
    }

    /** Construye el cuerpo JSON para POST /actions con actionCode y request opcional. */
    private static JsonObject construirCuerpoAccion(String actionCode, JsonObject request) {
        JsonObject cuerpo = new JsonObject();
        cuerpo.addProperty("actionCode", actionCode);
        if (request != null) {
            cuerpo.add("request", request.deepCopy());
        }
        return cuerpo;
    }

    /** Comprueba si el actionId obtenido es estrictamente posterior al último confirmado. */
    private static boolean esActionIdPosterior(Long actionId, Long ultimoConfirmado) {
        boolean posterior = false;
        if (actionId != null) {
            if (ultimoConfirmado == null) {
                posterior = true;
            } else {
                posterior = actionId > ultimoConfirmado;
            }
        }
        return posterior;
    }

    /** Valida que un parámetro textual obligatorio no sea nulo ni esté vacío. */
    private static void validarNoVacio(String valor, String nombre) {
        if (valor == null || valor.isBlank()) {
            throw new IllegalArgumentException("El parámetro '" + nombre + "' no puede ser nulo ni vacío");
        }
    }

    /** Pausa el hilo actual el tiempo indicado preservando la bandera de interrupción. */
    private static void esperarPausa(long milisegundos) {
        try {
            Thread.sleep(milisegundos);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new RuntimeException("Espera de reintento interrumpida", e);
        }
    }

    /** Ejecuta una petición idempotente reintentando cortes transitorios de red o 409 RUN_BUSY. */
    private String ejecutarPeticionIdempotente(HttpRequest peticion, String contexto) {
        String cuerpoRespuesta = null;
        int intentosBusy = 0;
        int intentosRed = 0;
        boolean completado = false;

        while (!completado) {
            try {
                cuerpoRespuesta = ejecutarPeticionOk(peticion, contexto);
                completado = true;
            } catch (DBALabException e) {
                if (e.esRunOcupado() && intentosBusy < MAX_REINTENTOS_BUSY) {
                    intentosBusy++;
                    esperarPausa(PAUSA_REINTENTO_MS);
                } else {
                    throw e;
                }
            } catch (RuntimeException e) {
                if (esErrorDeRedTransitorio(e) && intentosRed < MAX_REINTENTOS_RED) {
                    intentosRed++;
                    esperarPausa(PAUSA_RED_MS * intentosRed);
                } else {
                    throw e;
                }
            }
        }

        return cuerpoRespuesta;
    }

    /** Comprueba si la última acción del rol ya coincide con la petición cuya conexión cayó. */
    private Optional<AccionResultado> buscarAccionYaRegistrada(
            String runId,
            String agentTypeId,
            String actionCode,
            JsonObject request,
            Long ultimoActionIdConfirmado) {

        Optional<AccionResultado> encontrada = Optional.empty();
        Optional<AccionResultado> candidato = consultarUltimaAccionOpcional(runId, agentTypeId);

        if (candidato.isPresent()) {
            AccionResultado registro = candidato.get();
            if (esActionIdPosterior(registro.actionId(), ultimoActionIdConfirmado)
                    && registro.coincideEntrada(actionCode, request)) {
                encontrada = Optional.of(registro);
            }
        }

        return encontrada;
    }

    /** Indica si la excepción envuelve un fallo transitorio de E/S o conexión HTTP. */
    private static boolean esErrorDeRedTransitorio(RuntimeException e) {
        return e != null && e.getCause() instanceof IOException;
    }

    /** Ejecuta la petición HTTP y devuelve el cuerpo si es 200/201 o lanza DBALabException. */
    private String ejecutarPeticionOk(HttpRequest peticion, String contexto) {
        String cuerpoRespuesta = null;
        HttpResponse<String> respuesta = enviarPeticion(peticion);
        int codigo = respuesta.statusCode();

        if (codigo == 200 || codigo == 201) {
            cuerpoRespuesta = respuesta.body();
        } else {
            throw parser.parsearError(contexto, codigo, respuesta.body());
        }

        return cuerpoRespuesta;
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
                        "No se ha encontrado el archivo .env. Asegúrate de crearlo en la carpeta P3 a partir de .env.example.");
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
}
