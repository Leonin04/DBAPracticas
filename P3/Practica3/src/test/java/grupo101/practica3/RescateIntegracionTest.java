package grupo101.practica3;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;
import grupo101.practica3.api.DBALabClient;
import grupo101.practica3.api.DBALabParser;
import grupo101.practica3.api.RetoInfo;
import grupo101.practica3.grid.modelo.DireccionGrid;
import grupo101.practica3.grid.modelo.Posicion;
import grupo101.practica3.grid.modelo.VistaGrid;
import grupo101.practica3.grid.ui.ObservadorRescate;
import grupo101.practica3.protocolo.EventoMensaje;
import grupo101.practica3.protocolo.LenguajeSanta;
import grupo101.practica3.protocolo.NombresAgentes;
import jade.core.Profile;
import jade.core.ProfileImpl;
import jade.core.Runtime;
import jade.wrapper.AgentContainer;
import java.io.IOException;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Set;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * Prueba de integración end-to-end levantando un contenedor JADE real con los 4 agentes
 * (Elfo, Rudolph, Buscador y Santa) frente a un servidor HTTP mock completo que simula DBA Lab:
 * rechazo inicial en sorteo, reintento automático, validación, recogida de 8 renos con obstáculos
 * y energía finita, llegada a la cabaña y entrega final «HoHoHo!».
 */
public class RescateIntegracionTest {

    private static final String TOKEN_PRUEBA = "token-integracion";

    /** Ejecuta la prueba de integración completa con JADE real y servidor mock local. */
    public static void main(String[] args) throws Exception {
        SimulacionRescue simulacion = new SimulacionRescue();
        HttpServer servidor = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        servidor.createContext("/api/v1", simulacion::atender);
        servidor.start();

        Runtime runtime = Runtime.instance();
        runtime.setCloseVM(false);
        Profile perfil = new ProfileImpl();
        perfil.setParameter(Profile.GUI, "false");
        AgentContainer contenedor = runtime.createMainContainer(perfil);

        try {
            String baseUrl = "http://127.0.0.1:" + servidor.getAddress().getPort();
            DBALabClient cliente = new DBALabClient(baseUrl, TOKEN_PRUEBA);
            DBALabParser parser = new DBALabParser();
            RetoInfo reto = Practica3.obtenerRetoPorId(cliente, parser, 77L);

            List<EventoMensaje> eventos = Collections.synchronizedList(new ArrayList<>());
            CountDownLatch finMision = new CountDownLatch(1);
            AtomicBoolean vioTablero = new AtomicBoolean(false);

            ObservadorRescate observador = new ObservadorRescate() {
                @Override
                public void registrarMensaje(EventoMensaje evento) {
                    eventos.add(evento);
                }

                @Override
                public void actualizarProgreso(String runId, String fase, int renosRecogidos,
                        boolean cabanaHabilitada, String estado) {
                }

                @Override
                public void terminado() {
                    finMision.countDown();
                }

                @Override
                public void accept(VistaGrid vista) {
                    if (vista != null && vista.posicion() != null) {
                        vioTablero.set(true);
                    }
                }
            };

            Practica3.lanzarEquipoRescate(contenedor, reto, cliente, observador, true);

            boolean completado = finMision.await(25, TimeUnit.SECONDS);
            asegurar(completado, "La misión JADE de integración excedió el tiempo límite");

            asegurar(simulacion.validaciones.get() == 2,
                    "Debe validar 2 veces (1 rechazo sorteado + 1 aceptación)");
            asegurar(simulacion.renosConfirmados.get() == 8,
                    "Debe confirmar exactamente los 8 renos en orden");
            asegurar(simulacion.entregado.get(),
                    "Santa debe haber verificado grid.rescue.deliver con éxito");
            asegurar(!simulacion.errorAntesDeValidar.get(),
                    "No debe haber ninguna lectura ni movimiento antes de validar");
            asegurar(!simulacion.cierreManualInvocado.get(),
                    "No debe invocar /close tras SUCCEEDED (RESCUE_DELIVERED)");
            asegurar(vioTablero.get(),
                    "El observador debe haber recibido instantáneas del tablero");

            verificarReglasFipa(eventos);
            System.out.println("[OK] Prueba de integración end-to-end JADE + DBA Lab mock superada.");
        } finally {
            try {
                Thread.sleep(150);
                contenedor.kill();
            } catch (Exception ignored) {
            }
            runtime.shutDown();
            servidor.stop(0);
        }
        System.exit(0);
    }

    /** Verifica sobre la traza real FIPA todas las reglas de lenguaje y protocolos de la P3. */
    private static void verificarReglasFipa(List<EventoMensaje> eventos) {
        boolean vioRejectConRetry = false;
        boolean vioAccept = false;
        boolean vioHoHoHo = false;

        for (EventoMensaje ev : eventos) {
            boolean esSanta = NombresAgentes.SANTA.equals(ev.emisor())
                    || NombresAgentes.SANTA.equals(ev.receptor());
            boolean esElfo = NombresAgentes.ELFO.equals(ev.emisor())
                    || NombresAgentes.ELFO.equals(ev.receptor());
            asegurar(!(esSanta && esElfo), "El Elfo nunca debe comunicarse directamente con Santa");

            if (NombresAgentes.BUSCADOR.equals(ev.emisor())
                    && NombresAgentes.SANTA.equals(ev.receptor())
                    && !"CANCEL".equals(ev.performativa())) {
                asegurar(LenguajeSanta.esMensajeParaSanta(ev.contenido()),
                        "Todo mensaje Buscador -> Santa debe llevar formato Rakas Joulupukki ... Kiitos: "
                                + ev.contenido());
            }

            if (NombresAgentes.SANTA.equals(ev.emisor())
                    && NombresAgentes.BUSCADOR.equals(ev.receptor())
                    && !"CANCEL".equals(ev.performativa())) {
                if (LenguajeSanta.esDespedidaSanta(ev.contenido())) {
                    vioHoHoHo = true;
                } else {
                    asegurar(LenguajeSanta.esMensajeDeSanta(ev.contenido()),
                            "Todo mensaje Santa -> Buscador salvo HoHoHo! debe usar Hyvää joulua ... Nähdään pian: "
                                    + ev.contenido());
                }
                if ("REJECT-PROPOSAL".equals(ev.performativa()) || "REJECT_PROPOSAL".equals(ev.performativa())) {
                    vioRejectConRetry = true;
                }
                if ("ACCEPT-PROPOSAL".equals(ev.performativa()) || "ACCEPT_PROPOSAL".equals(ev.performativa())) {
                    vioAccept = true;
                }
            }

            boolean esRudolph = NombresAgentes.RUDOLPH.equals(ev.emisor())
                    || NombresAgentes.RUDOLPH.equals(ev.receptor());
            if (esRudolph) {
                asegurar(!LenguajeSanta.esMensajeGenZ(ev.contenido())
                                && !LenguajeSanta.esMensajeParaSanta(ev.contenido())
                                && !LenguajeSanta.esMensajeDeSanta(ev.contenido()),
                        "La comunicación con Rudolph no debe llevar envoltorios de lenguaje Santa/Gen Z");
            }
        }

        asegurar(vioRejectConRetry, "Debe existir al menos un REJECT_PROPOSAL tras rechazo inicial");
        asegurar(vioAccept, "Debe existir un ACCEPT_PROPOSAL tras el reintento");
        asegurar(vioHoHoHo, "Debe existir el mensaje final directo 'HoHoHo!'");
    }

    /** Comprueba una aserción lanzando AssertionError descriptivo si no se cumple. */
    private static void asegurar(boolean condicion, String mensaje) {
        if (!condicion) {
            throw new AssertionError("Fallo en integración: " + mensaje);
        }
    }

    /** Estado simulado de un reto RESCUE completo (10x8, muros, energía 200, 8 renos + cabaña). */
    private static final class SimulacionRescue {

        private static final int ANCHO = 10;
        private static final int ALTO = 8;
        private static final Set<Posicion> MUROS = Set.of(
                new Posicion(2, 1), new Posicion(2, 2), new Posicion(2, 3),
                new Posicion(5, 3), new Posicion(5, 4), new Posicion(5, 5),
                new Posicion(7, 1), new Posicion(7, 2)
        );
        private static final List<Posicion> RENOS = List.of(
                new Posicion(1, 0),
                new Posicion(3, 1),
                new Posicion(4, 4),
                new Posicion(1, 5),
                new Posicion(3, 7),
                new Posicion(6, 6),
                new Posicion(8, 3),
                new Posicion(9, 1)
        );
        private static final Posicion CABANA = new Posicion(8, 6);

        private final AtomicInteger validaciones = new AtomicInteger(0);
        private final AtomicInteger renosConfirmados = new AtomicInteger(0);
        private final AtomicBoolean entregado = new AtomicBoolean(false);
        private final AtomicBoolean errorAntesDeValidar = new AtomicBoolean(false);
        private final AtomicBoolean cierreManualInvocado = new AtomicBoolean(false);
        private final AtomicInteger contadorAcciones = new AtomicInteger(0);

        private String runId = "";
        private String status = "IDLE";
        private String reasonCode;
        private boolean validado;
        private int indiceObjetivo = -1;
        private Posicion posBuscador = new Posicion(0, 0);
        private int energia = 200;

        /** Atiende secuencialmente las peticiones HTTP del equipo de agentes. */
        synchronized void atender(HttpExchange exchange) throws IOException {
            String metodo = exchange.getRequestMethod();
            String ruta = exchange.getRequestURI().getPath();
            String cuerpo = new String(exchange.getRequestBody().readAllBytes(), StandardCharsets.UTF_8);

            if ("GET".equals(metodo) && "/api/v1/challenges/77".equals(ruta)) {
                responder(exchange, 200, detalleReto77());
            } else if ("POST".equals(metodo) && "/api/v1/runs".equals(ruta)) {
                iniciarRun(exchange);
            } else if ("POST".equals(metodo) && ruta.startsWith("/api/v1/runs/" + runId + "/agents/")) {
                despacharAgente(exchange, ruta, cuerpo);
            } else if ("GET".equals(metodo) && ("/api/v1/runs/" + runId).equals(ruta)) {
                responder(exchange, 200, "{\"control\":" + jsonControl() + "}");
            } else if ("POST".equals(metodo) && ("/api/v1/runs/" + runId + "/close").equals(ruta)) {
                cierreManualInvocado.set(true);
                status = "INTERRUPTED";
                reasonCode = "MANUAL_CLOSE";
                responder(exchange, 200, "{\"control\":" + jsonControl() + "}");
            } else {
                responder(exchange, 404, "{\"code\":\"PARTICIPANT_NOT_FOUND\",\"message\":\"Ruta desconocida: " + ruta + "\"}");
            }
        }

        private void iniciarRun(HttpExchange exchange) throws IOException {
            int numRun = validaciones.get() + 1;
            runId = "run-int-" + numRun;
            status = "ACTIVE";
            reasonCode = numRun == 1 ? "RESCUE_VALIDATION_REQUIRED" : "RESCUE_VALIDATION_REQUIRED";
            validado = false;
            indiceObjetivo = -1;
            posBuscador = new Posicion(0, 0);
            energia = 200;
            responder(exchange, 201, "{\"control\":" + jsonControl() + "}");
        }

        private void despacharAgente(HttpExchange exchange, String ruta, String cuerpo) throws IOException {
            String sufijo = ruta.substring(("/api/v1/runs/" + runId + "/agents/").length());

            if ("101/actions".equals(sufijo)) {
                manejarAccionSanta(exchange, cuerpo);
            } else if (!validado) {
                errorAntesDeValidar.set(true);
                status = "FAILED";
                reasonCode = "RESCUE_VALIDATION_REQUIRED";
                responder(exchange, 409, "{\"code\":\"RUN_NOT_ACTIVE\",\"message\":\"Validación requerida\"}");
            } else if (sufijo.startsWith("102/perceptions/")) {
                manejarPercepcionBuscador(exchange, sufijo.substring("102/perceptions/".length()));
            } else if ("102/actions".equals(sufijo)) {
                manejarMovimientoBuscador(exchange, cuerpo);
            } else if ("103/perceptions/grid.rescue.objective".equals(sufijo)) {
                manejarSensorRudolph(exchange);
            } else if ("103/actions".equals(sufijo)) {
                manejarAccionRudolph(exchange, cuerpo);
            } else {
                responder(exchange, 404, "{\"code\":\"PARTICIPANT_NOT_FOUND\",\"message\":\"Sufijo: " + sufijo + "\"}");
            }
        }

        private void manejarAccionSanta(HttpExchange exchange, String cuerpo) throws IOException {
            JsonObject json = JsonParser.parseString(cuerpo).getAsJsonObject();
            String code = json.get("actionCode").getAsString();
            long aid = contadorAcciones.incrementAndGet();

            if ("grid.rescue.validate".equals(code)) {
                int intento = validaciones.incrementAndGet();
                if (intento == 1) {
                    status = "FAILED";
                    reasonCode = "RESCUE_CANDIDATE_REJECTED";
                } else {
                    validado = true;
                    status = "ACTIVE";
                    reasonCode = null;
                }
                responder(exchange, 200, jsonAccion(aid, "APPLIED", reasonCode));
            } else if ("grid.rescue.deliver".equals(code)) {
                boolean enCabana = indiceObjetivo == RENOS.size() && posBuscador.equals(CABANA) && energia > 0;
                if (enCabana) {
                    entregado.set(true);
                    status = "SUCCEEDED";
                    reasonCode = "RESCUE_DELIVERED";
                } else {
                    status = "FAILED";
                    reasonCode = "RESCUE_DELIVERY_INVALID";
                }
                responder(exchange, 200, jsonAccion(aid, "APPLIED", reasonCode));
            } else {
                responder(exchange, 400, "{\"code\":\"MALFORMED_REQUEST\",\"message\":\"Acción Santa desconocida\"}");
            }
        }

        private void manejarSensorRudolph(HttpExchange exchange) throws IOException {
            String valor;
            if (indiceObjetivo < 0) {
                valor = "{\"kind\":\"NONE\"}";
            } else if (indiceObjetivo < RENOS.size()) {
                Posicion r = RENOS.get(indiceObjetivo);
                valor = "{\"kind\":\"REINDEER\",\"id\":" + (indiceObjetivo + 1)
                        + ",\"x\":" + r.x() + ",\"y\":" + r.y() + "}";
            } else {
                valor = "{\"kind\":\"CABIN\",\"id\":9,\"x\":" + CABANA.x() + ",\"y\":" + CABANA.y() + "}";
            }
            responder(exchange, 200, "{\"sensorId\":\"grid.rescue.objective\",\"value\":" + valor
                    + ",\"control\":" + jsonControl() + "}");
        }

        private void manejarAccionRudolph(HttpExchange exchange, String cuerpo) throws IOException {
            JsonObject json = JsonParser.parseString(cuerpo).getAsJsonObject();
            JsonObject req = json.getAsJsonObject("request");
            String kind = req.get("kind").getAsString();
            long aid = contadorAcciones.incrementAndGet();

            if ("FIRST".equals(kind) && indiceObjetivo == -1) {
                indiceObjetivo = 0;
                responder(exchange, 200, jsonAccion(aid, "APPLIED", null));
            } else if ("CONFIRM".equals(kind) && indiceObjetivo >= 0 && indiceObjetivo < RENOS.size()) {
                int idRecibido = req.get("objectiveId").getAsInt();
                Posicion esperado = RENOS.get(indiceObjetivo);
                if (idRecibido == (indiceObjetivo + 1) && posBuscador.equals(esperado)) {
                    renosConfirmados.incrementAndGet();
                    indiceObjetivo++;
                    responder(exchange, 200, jsonAccion(aid, "APPLIED", null));
                } else {
                    status = "FAILED";
                    reasonCode = "RESCUE_WRONG_POSITION";
                    responder(exchange, 200, jsonAccion(aid, "REJECTED", reasonCode));
                }
            } else {
                status = "FAILED";
                reasonCode = "RESCUE_OUT_OF_SEQUENCE";
                responder(exchange, 200, jsonAccion(aid, "REJECTED", reasonCode));
            }
        }

        private void manejarPercepcionBuscador(HttpExchange exchange, String sensorId) throws IOException {
            String valor;
            if ("grid.position".equals(sensorId)) {
                valor = "{\"x\":" + posBuscador.x() + ",\"y\":" + posBuscador.y() + "}";
            } else if ("grid.bumpers".equals(sensorId)) {
                valor = "{\"north\":" + bloqueada(DireccionGrid.NORTE.desde(posBuscador))
                        + ",\"east\":" + bloqueada(DireccionGrid.ESTE.desde(posBuscador))
                        + ",\"south\":" + bloqueada(DireccionGrid.SUR.desde(posBuscador))
                        + ",\"west\":" + bloqueada(DireccionGrid.OESTE.desde(posBuscador)) + "}";
            } else if ("grid.energy".equals(sensorId)) {
                valor = "{\"mode\":\"FINITE\",\"remaining\":" + energia + "}";
            } else {
                responder(exchange, 422, "{\"code\":\"SENSOR_NOT_AVAILABLE\",\"message\":\"" + sensorId + "\"}");
                valor = null;
            }

            if (valor != null) {
                responder(exchange, 200, "{\"sensorId\":\"" + sensorId + "\",\"value\":" + valor
                        + ",\"control\":" + jsonControl() + "}");
            }
        }

        private void manejarMovimientoBuscador(HttpExchange exchange, String cuerpo) throws IOException {
            JsonObject json = JsonParser.parseString(cuerpo).getAsJsonObject();
            String code = json.get("actionCode").getAsString();
            long aid = contadorAcciones.incrementAndGet();

            DireccionGrid dir = switch (code) {
                case "grid.move.north" -> DireccionGrid.NORTE;
                case "grid.move.east" -> DireccionGrid.ESTE;
                case "grid.move.south" -> DireccionGrid.SUR;
                case "grid.move.west" -> DireccionGrid.OESTE;
                default -> null;
            };

            if (dir == null) {
                responder(exchange, 400, "{\"code\":\"MALFORMED_REQUEST\",\"message\":\"Movimiento inválido\"}");
            } else {
                Posicion destino = dir.desde(posBuscador);
                if (bloqueada(destino)) {
                    responder(exchange, 200, jsonAccion(aid, "REJECTED", "COLLISION"));
                } else {
                    posBuscador = destino;
                    energia--;
                    if (energia <= 0) {
                        status = "FAILED";
                        reasonCode = "OUT_OF_ENERGY";
                    }
                    responder(exchange, 200, jsonAccion(aid, "APPLIED", reasonCode));
                }
            }
        }

        private static boolean bloqueada(Posicion p) {
            return p.x() < 0 || p.y() < 0 || p.x() >= ANCHO || p.y() >= ALTO || MUROS.contains(p);
        }

        private String jsonAccion(long actionId, String actionStatus, String reason) {
            String reasonJson = reason == null ? "null" : "\"" + reason + "\"";
            return "{\"actionId\":" + actionId + ",\"actionStatus\":\"" + actionStatus
                    + "\",\"reasonCode\":" + reasonJson + ",\"control\":" + jsonControl() + "}";
        }

        private String jsonControl() {
            String reasonJson = reasonCode == null ? "null" : "\"" + reasonCode + "\"";
            return "{\"runId\":\"" + runId + "\",\"runStatus\":\"" + status
                    + "\",\"reasonCode\":" + reasonJson + ",\"remainingObjectives\":"
                    + (entregado.get() ? 0 : 1) + "}";
        }

        private static String detalleReto77() {
            return """
                    {
                      "id": 77,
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
        }

        private static void responder(HttpExchange exchange, int codigo, String cuerpo) throws IOException {
            byte[] bytes = cuerpo.getBytes(StandardCharsets.UTF_8);
            exchange.getResponseHeaders().set("Content-Type", "application/json");
            exchange.sendResponseHeaders(codigo, bytes.length);
            try (OutputStream out = exchange.getResponseBody()) {
                out.write(bytes);
            }
        }
    }
}
