package grupo101.practica3.api;

import com.google.gson.JsonObject;
import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;
import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.net.ServerSocket;
import java.net.Socket;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * Batería de pruebas locales de la capa api/ (DBALabParser, modelos, DBALabException y DBALabClient)
 * sin dependencia de la red externa mediante un servidor HTTP embebido en localhost.
 */
public class ApiLayerTest {

    private static final String TOKEN_PRUEBA = "token-secreto-test";

    /** Ejecuta todas las pruebas de la capa api/ y muestra el resumen por consola. */
    public static void main(String[] args) throws Exception {
        probarParseoRetoYParticipantes();
        probarParseoControlYAccion();
        probarParseoErrores();
        probarClienteHttpYRecuperacion();
        probarRecuperacionCorteKeepAlive();
        System.out.println("[OK] Todas las pruebas de la capa api/ han pasado correctamente.");
    }

    /** Verifica el parseo de GET /challenges y GET /challenges/{id} con roles de rescate. */
    private static void probarParseoRetoYParticipantes() {
        DBALabParser parser = new DBALabParser();

        String jsonListado = """
                {
                  "challenges": [
                    { "id": 10, "environmentType": "GRID_2D", "missionType": "RESCUE" },
                    { "id": 11, "environmentType": "THERMOSTAT" }
                  ]
                }
                """;
        List<RetoInfo> lista = parser.parsearRetos(jsonListado);
        asegurar(lista.size() == 2, "Debe parsear 2 retos del listado");
        asegurar(lista.get(0).esRescate(), "El reto 10 debe identificarse como RESCUE en GRID_2D");
        asegurar(!lista.get(1).esRescate(), "El reto 11 no debe identificarse como RESCUE");

        String jsonDetalle = """
                {
                  "id": 10,
                  "environmentType": "GRID_2D",
                  "missionType": "RESCUE",
                  "agents": [
                    {
                      "roleCode": "SANTA",
                      "agentTypeId": 101,
                      "agentTypeCode": "grid.rescue.santa",
                      "isDefault": false,
                      "actionCodes": ["grid.rescue.validate", "grid.rescue.deliver"],
                      "sensorCodes": []
                    },
                    {
                      "roleCode": "PRINCIPAL",
                      "agentTypeId": 102,
                      "agentTypeCode": "grid.rescue.seeker",
                      "isDefault": true,
                      "actionCodes": ["grid.move.north", "grid.move.east", "grid.move.south", "grid.move.west"],
                      "sensorCodes": ["grid.position", "grid.bumpers", "grid.energy"]
                    },
                    {
                      "roleCode": "RUDOLPH",
                      "agentTypeId": 103,
                      "agentTypeCode": "grid.rescue.rudolph",
                      "isDefault": false,
                      "actionCodes": ["grid.rescue.next-objective"],
                      "sensorCodes": ["grid.rescue.objective"]
                    }
                  ]
                }
                """;
        RetoInfo detalle = parser.parsearDetalleReto(jsonDetalle);
        asegurar(detalle.esRescate(), "El detalle del reto 10 debe ser de rescate");
        asegurar(detalle.tieneRoles(List.of("SANTA", "PRINCIPAL", "RUDOLPH")), "Debe contener los 3 roles");

        ParticipanteInfo santa = detalle.obtenerParticipante("SANTA");
        ParticipanteInfo buscador = detalle.obtenerParticipante("PRINCIPAL");
        ParticipanteInfo rudolph = detalle.obtenerParticipante("RUDOLPH");

        asegurar("101".equals(santa.agentTypeId()), "agentTypeId de SANTA debe ser 101");
        asegurar(santa.tieneAccion("grid.rescue.validate"), "SANTA debe tener grid.rescue.validate");
        asegurar(buscador.isDefault(), "PRINCIPAL debe ser isDefault=true");
        asegurar(buscador.tieneSensor("grid.position"), "PRINCIPAL debe tener grid.position");
        asegurar(!buscador.tieneSensor("grid.target"), "PRINCIPAL en rescate no debe tener grid.target");
        asegurar("103".equals(rudolph.agentTypeId()), "agentTypeId de RUDOLPH debe ser 103");
        asegurar(rudolph.tieneSensor("grid.rescue.objective"), "RUDOLPH debe tener grid.rescue.objective");
    }

    /** Verifica el parseo de ControlRun, AccionResultado y coincidencia de input. */
    private static void probarParseoControlYAccion() {
        DBALabParser parser = new DBALabParser();
        String jsonAccion = """
                {
                  "actionId": 42,
                  "actionStatus": "APPLIED",
                  "reasonCode": null,
                  "input": {
                    "actionCode": "grid.rescue.next-objective",
                    "request": { "objectiveId": 3, "kind": "CONFIRM" }
                  },
                  "control": {
                    "runId": "run-abc",
                    "runStatus": "ACTIVE",
                    "reasonCode": null,
                    "remainingObjectives": 1
                  }
                }
                """;
        AccionResultado res = parser.parsearResultadoAccion(jsonAccion);
        asegurar(Long.valueOf(42L).equals(res.actionId()), "actionId debe ser 42");
        asegurar(res.isAplicada(), "actionStatus debe ser APPLIED");
        asegurar(!res.isEnCurso() && !res.isRechazada(), "No debe estar en curso ni rechazada");
        asegurar("run-abc".equals(res.control().runId()), "runId debe ser run-abc");
        asegurar(res.control().isActivo(), "El run debe estar ACTIVE");
        asegurar(Integer.valueOf(1).equals(res.control().remainingObjectives()), "remainingObjectives debe ser 1");

        JsonObject reqEsperado = new JsonObject();
        reqEsperado.addProperty("kind", "CONFIRM");
        reqEsperado.addProperty("objectiveId", 3);
        asegurar(res.coincideEntrada("grid.rescue.next-objective", reqEsperado),
                "coincideEntrada debe ignorar orden de claves en JSON");

        JsonObject reqDistinto = new JsonObject();
        reqDistinto.addProperty("kind", "CONFIRM");
        reqDistinto.addProperty("objectiveId", 4);
        asegurar(!res.coincideEntrada("grid.rescue.next-objective", reqDistinto),
                "coincideEntrada debe rechazar objectiveId distinto");
    }

    /** Verifica el parseo de errores JSON y no-JSON a DBALabException. */
    private static void probarParseoErrores() {
        DBALabParser parser = new DBALabParser();

        DBALabException ex503 = parser.parsearError(
                "Error acción", 503, "{\"code\":\"RESULT_UNCONFIRMED\",\"message\":\"Timeout interno\"}");
        asegurar(ex503.esResultadoSinConfirmar(), "Debe detectar 503 RESULT_UNCONFIRMED");
        asegurar("Timeout interno".equals(ex503.getErrorMessage()), "Debe conservar el mensaje");

        DBALabException exBusy = parser.parsearError(
                "Error acción", 409, "{\"code\":\"RUN_BUSY\",\"message\":\"Operación pendiente\"}");
        asegurar(exBusy.esRunOcupado() && !exBusy.esRunNoActivo(), "Debe distinguir RUN_BUSY de RUN_NOT_ACTIVE");

        DBALabException exNoJson = parser.parsearError("Error proxy", 502, "<html>Bad Gateway</html>");
        asegurar(exNoJson.getStatusCode() == 502 && exNoJson.getErrorCode() == null,
                "Debe tolerar cuerpos de error no JSON");
    }

    /** Verifica peticiones HTTP reales de DBALabClient, reintento RUN_BUSY y recuperación 503. */
    private static void probarClienteHttpYRecuperacion() throws Exception {
        AtomicInteger postsConfirm = new AtomicInteger(0);
        AtomicInteger postsMove = new AtomicInteger(0);
        AtomicInteger getsAction55 = new AtomicInteger(0);

        HttpServer servidor = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        servidor.createContext("/api/v1", exchange -> atenderPeticionMock(
                exchange, postsConfirm, postsMove, getsAction55));
        servidor.start();

        try {
            String baseUrl = "http://127.0.0.1:" + servidor.getAddress().getPort();
            DBALabClient client = new DBALabClient(baseUrl, TOKEN_PRUEBA);
            DBALabParser parser = new DBALabParser();

            // 1. Descubrir detalle de reto
            RetoInfo reto = parser.parsearDetalleReto(client.obtenerDetalleReto(10L));
            asegurar(reto.esRescate(), "El cliente debe recuperar el detalle del reto 10");

            // 2. Iniciar run
            ControlRun inicio = parser.parsearControl(client.iniciarRun(10L));
            asegurar("run-99".equals(inicio.runId()) && inicio.isActivo(), "Debe iniciar run-99 activo");

            // 3. Consultar sensor por participante
            String lecturaSensor = client.consultarSensor("run-99", "103", "grid.rescue.objective");
            asegurar("REINDEER".equals(DBALabParser.extraerObjetoValue(lecturaSensor).get("kind").getAsString()),
                    "Debe leer el sensor de Rudolph correctamente");

            // 4. Reintento automático ante 409 RUN_BUSY
            AccionResultado mov = client.ejecutarAccionSegura("run-99", "102", "grid.move.east", null, 50L);
            asegurar(mov.isAplicada() && Long.valueOf(51L).equals(mov.actionId()),
                    "Debe reintentar ante 409 RUN_BUSY y obtener acción 51");
            asegurar(postsMove.get() == 2, "Debe haber enviado exactamente 2 POST tras 1 RUN_BUSY");

            // 5. Recuperación ante 503 RESULT_UNCONFIRMED -> GET /actions/last (STARTED) -> GET /actions/55 (APPLIED)
            JsonObject reqConfirm = new JsonObject();
            reqConfirm.addProperty("kind", "CONFIRM");
            reqConfirm.addProperty("objectiveId", 1);

            AccionResultado confirm = client.ejecutarAccionSegura(
                    "run-99", "103", "grid.rescue.next-objective", reqConfirm, 51L);
            asegurar(confirm.isAplicada() && Long.valueOf(55L).equals(confirm.actionId()),
                    "Debe recuperar la acción 55 tras 503 y esperar hasta APPLIED");
            asegurar(postsConfirm.get() == 1,
                    "Nunca debe repetir el POST cuando recibe 503 RESULT_UNCONFIRMED");
            asegurar(getsAction55.get() == 2,
                    "Debe sondear GET /actions/55 hasta salir de STARTED");

            // 6. Error estructurado 409 RUN_NOT_ACTIVE
            boolean lanzoNoActivo = false;
            try {
                client.consultarSensor("run-99", "102", "grid.position");
            } catch (DBALabException e) {
                lanzoNoActivo = e.esRunNoActivo();
            }
            asegurar(lanzoNoActivo, "Debe lanzar DBALabException con esRunNoActivo() ante 409 RUN_NOT_ACTIVE");
        } finally {
            servidor.stop(0);
        }
    }

    /**
     * Simula el cierre abrupto de una conexión keep-alive (EOF sin cabeceras HTTP) tanto en lectura
     * de sensor como en ejecución segura de acción, verificando que DBALabClient se recupera.
     */
    private static void probarRecuperacionCorteKeepAlive() throws Exception {
        AtomicInteger peticionesSensor = new AtomicInteger(0);
        AtomicInteger peticionesAccion = new AtomicInteger(0);

        try (ServerSocket server = new ServerSocket(0, 50, InetAddress.getByName("127.0.0.1"))) {
            Thread hiloServidor = new Thread(() -> atenderCortesTcp(server, peticionesSensor, peticionesAccion));
            hiloServidor.setDaemon(true);
            hiloServidor.start();

            String baseUrl = "http://127.0.0.1:" + server.getLocalPort();
            DBALabClient client = new DBALabClient(baseUrl, TOKEN_PRUEBA);

            String lectura = client.consultarSensor("run-eof", "102", "grid.bumpers");
            asegurar(lectura.contains("\"east\":false"), "Debe reintentar el sensor tras EOF sin respuesta");
            asegurar(peticionesSensor.get() == 2, "Debe haber enviado 2 peticiones de sensor tras 1 EOF");

            AccionResultado mov = client.ejecutarAccionSegura("run-eof", "102", "grid.move.east", null, 10L);
            asegurar(mov.isAplicada() && Long.valueOf(11L).equals(mov.actionId()),
                    "Debe comprobar /actions/last y reintentar la acción tras 1 EOF");
            asegurar(peticionesAccion.get() == 2, "Debe haber enviado 2 POST de acción tras 1 EOF");
        }
    }

    /** Servidor TCP mínimo que cierra la primera petición de sensor y de acción sin cabeceras HTTP. */
    private static void atenderCortesTcp(
            ServerSocket server,
            AtomicInteger peticionesSensor,
            AtomicInteger peticionesAccion) {

        boolean seguir = true;
        while (seguir && !server.isClosed()) {
            try (Socket socket = server.accept()) {
                BufferedReader in = new BufferedReader(
                        new InputStreamReader(socket.getInputStream(), StandardCharsets.UTF_8));
                String primeraLinea = in.readLine();
                String linea = primeraLinea;
                int contentLength = 0;

                while (linea != null && !linea.isEmpty()) {
                    if (linea.toLowerCase().startsWith("content-length:")) {
                        contentLength = Integer.parseInt(linea.substring("content-length:".length()).trim());
                    }
                    linea = in.readLine();
                }
                for (int i = 0; i < contentLength; i++) {
                    in.read();
                }

                if (primeraLinea != null && primeraLinea.contains("/perceptions/grid.bumpers")) {
                    if (peticionesSensor.incrementAndGet() == 1) {
                        socket.close();
                    } else {
                        escribirHttp(socket, 200, """
                                {"sensorId":"grid.bumpers","value":{"north":false,"east":false,"south":false,"west":false},
                                 "control":{"runId":"run-eof","runStatus":"ACTIVE","reasonCode":null}}
                                """);
                    }
                } else if (primeraLinea != null && primeraLinea.contains("/actions/last")) {
                    escribirHttp(socket, 404, "{\"code\":\"NOT_FOUND\",\"message\":\"Sin acciones posteriores\"}");
                } else if (primeraLinea != null && primeraLinea.contains("/actions")) {
                    if (peticionesAccion.incrementAndGet() == 1) {
                        socket.close();
                    } else {
                        escribirHttp(socket, 200, """
                                {"actionId":11,"actionStatus":"APPLIED","reasonCode":null,
                                 "input":{"actionCode":"grid.move.east"},
                                 "control":{"runId":"run-eof","runStatus":"ACTIVE","reasonCode":null}}
                                """);
                    }
                }
            } catch (IOException ignored) {
                seguir = false;
            }
        }
    }

    /** Escribe una respuesta HTTP/1.1 Connection: close sobre un socket TCP. */
    private static void escribirHttp(Socket socket, int status, String json) throws IOException {
        byte[] body = json.getBytes(StandardCharsets.UTF_8);
        String headers = "HTTP/1.1 " + status + " OK\r\n"
                + "Content-Type: application/json\r\n"
                + "Content-Length: " + body.length + "\r\n"
                + "Connection: close\r\n\r\n";
        OutputStream out = socket.getOutputStream();
        out.write(headers.getBytes(StandardCharsets.UTF_8));
        out.write(body);
        out.flush();
    }

    /** Router mínimo del servidor mock local para probar los endpoints de P3. */
    private static void atenderPeticionMock(
            HttpExchange exchange,
            AtomicInteger postsConfirm,
            AtomicInteger postsMove,
            AtomicInteger getsAction55) throws IOException {

        String auth = exchange.getRequestHeaders().getFirst("Authorization");
        String metodo = exchange.getRequestMethod();
        String ruta = exchange.getRequestURI().getPath();
        String cuerpo = new String(exchange.getRequestBody().readAllBytes(), StandardCharsets.UTF_8);

        if (!("Bearer " + TOKEN_PRUEBA).equals(auth)) {
            responder(exchange, 401, "{\"code\":\"UNAUTHORIZED\",\"message\":\"Token inválido\"}");
        } else if ("GET".equals(metodo) && "/api/v1/challenges/10".equals(ruta)) {
            responder(exchange, 200, """
                    {"id":10,"environmentType":"GRID_2D","missionType":"RESCUE","agents":[]}
                    """);
        } else if ("POST".equals(metodo) && "/api/v1/runs".equals(ruta)) {
            responder(exchange, 201, """
                    {"control":{"runId":"run-99","runStatus":"ACTIVE","reasonCode":null,"remainingObjectives":1}}
                    """);
        } else if ("POST".equals(metodo)
                && "/api/v1/runs/run-99/agents/103/perceptions/grid.rescue.objective".equals(ruta)) {
            responder(exchange, 200, """
                    {"sensorId":"grid.rescue.objective","value":{"kind":"REINDEER","id":1,"x":4,"y":7},
                     "control":{"runId":"run-99","runStatus":"ACTIVE","reasonCode":null}}
                    """);
        } else if ("POST".equals(metodo)
                && "/api/v1/runs/run-99/agents/102/perceptions/grid.position".equals(ruta)) {
            responder(exchange, 409, """
                    {"code":"RUN_NOT_ACTIVE","message":"Requiere validación previa"}
                    """);
        } else if ("POST".equals(metodo)
                && "/api/v1/runs/run-99/agents/102/actions".equals(ruta)) {
            int intento = postsMove.incrementAndGet();
            if (intento == 1) {
                responder(exchange, 409, "{\"code\":\"RUN_BUSY\",\"message\":\"Ocupado\"}");
            } else {
                responder(exchange, 200, """
                        {"actionId":51,"actionStatus":"APPLIED","reasonCode":null,
                         "input":{"actionCode":"grid.move.east"},
                         "control":{"runId":"run-99","runStatus":"ACTIVE","reasonCode":null}}
                        """);
            }
        } else if ("POST".equals(metodo)
                && "/api/v1/runs/run-99/agents/103/actions".equals(ruta)) {
            postsConfirm.incrementAndGet();
            if (cuerpo.contains("CONFIRM")) {
                responder(exchange, 503, "{\"code\":\"RESULT_UNCONFIRMED\",\"message\":\"Sin confirmar\"}");
            } else {
                responder(exchange, 400, "{\"code\":\"MALFORMED_REQUEST\",\"message\":\"Body inesperado\"}");
            }
        } else if ("GET".equals(metodo)
                && "/api/v1/runs/run-99/agents/103/actions/last".equals(ruta)) {
            responder(exchange, 200, """
                    {"actionId":55,"actionStatus":"STARTED","reasonCode":null,
                     "input":{"actionCode":"grid.rescue.next-objective","request":{"kind":"CONFIRM","objectiveId":1}},
                     "control":{"runId":"run-99","runStatus":"ACTIVE","reasonCode":null}}
                    """);
        } else if ("GET".equals(metodo)
                && "/api/v1/runs/run-99/agents/103/actions/55".equals(ruta)) {
            int sondeo = getsAction55.incrementAndGet();
            String estadoAccion = sondeo == 1 ? "STARTED" : "APPLIED";
            responder(exchange, 200, """
                    {"actionId":55,"actionStatus":"%s","reasonCode":null,
                     "input":{"actionCode":"grid.rescue.next-objective","request":{"kind":"CONFIRM","objectiveId":1}},
                     "control":{"runId":"run-99","runStatus":"ACTIVE","reasonCode":null}}
                    """.formatted(estadoAccion));
        } else {
            responder(exchange, 404, "{\"code\":\"PARTICIPANT_NOT_FOUND\",\"message\":\"Ruta desconocida\"}");
        }
    }

    /** Envía una respuesta JSON con el código HTTP indicado. */
    private static void responder(HttpExchange exchange, int codigo, String cuerpo) throws IOException {
        byte[] bytes = cuerpo.getBytes(StandardCharsets.UTF_8);
        exchange.getResponseHeaders().set("Content-Type", "application/json");
        exchange.sendResponseHeaders(codigo, bytes.length);
        try (OutputStream out = exchange.getResponseBody()) {
            out.write(bytes);
        }
    }

    /** Comprueba una aserción de prueba lanzando AssertionError descriptivo si falla. */
    private static void asegurar(boolean condicion, String mensaje) {
        if (!condicion) {
            throw new AssertionError("Fallo de prueba: " + mensaje);
        }
    }
}
