package grupo101.practica3.grid;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;
import grupo101.practica3.api.AccionResultado;
import grupo101.practica3.api.DBALabClient;
import grupo101.practica3.api.DBALabParser;
import grupo101.practica3.api.RetoInfo;
import grupo101.practica3.grid.agente.EstrategiaHibridaGrid;
import grupo101.practica3.grid.agente.MapaGrid;
import grupo101.practica3.grid.entorno.EntornoGrid;
import grupo101.practica3.grid.modelo.DireccionGrid;
import grupo101.practica3.grid.modelo.Energia;
import grupo101.practica3.grid.modelo.ObstaculosAdyacentes;
import grupo101.practica3.grid.modelo.Posicion;
import java.io.IOException;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * Batería de pruebas locales para el Bloque 1: navegación multiobjetivo con MapaGrid persistente,
 * rodeo Bug0 + exploración por fronteras BFS, rendimiento con caché en mapas amplios y EntornoGrid
 * contra servidor HTTP embebido.
 */
public class EstrategiaRescateTest {

    private static final String TOKEN_PRUEBA = "token-grid-test";

    /** Ejecuta todas las pruebas del Bloque 1 y muestra el resumen por consola. */
    public static void main(String[] args) throws Exception {
        probarNavegacionMultiobjetivoConMapaPersistente();
        probarTrampaEnUConRodeoYExploracion();
        probarRendimientoMapaGrande();
        probarCruceSobrePisadasAnterioresSinRodeo();
        probarObstaculoCuadradoYTrampaUProfundaConEnergia();
        probarAtajoInicialBFSSinDesvios();
        probarReconstruccionBumpersDesdeMapa();
        probarDespegueDeMuroLargoConViaLibre();
        probarEleccionLadoCercanoSinFalsoPositivoDeRastro();
        probarCorteRodeoMuroAsimetricoGigante();
        probarMuroLInvertidaSinRellenarInterior();
        probarEntornoGridPorParticipanteYSinEnergia();
        System.out.println("[OK] Todas las pruebas de Bloque 1 (core/ + grid/) han pasado correctamente.");
    }

    private record ResultadoSimulacion(Posicion posicionFinal, int pasos) {
    }

    /** Verifica que EstrategiaHibridaGrid resuelve 3 objetivos seguidos conservando MapaGrid. */
    private static void probarNavegacionMultiobjetivoConMapaPersistente() {
        Set<Posicion> muros = Set.of(
                new Posicion(3, 1), new Posicion(3, 2), new Posicion(3, 3),
                new Posicion(5, 4), new Posicion(5, 5), new Posicion(5, 6)
        );
        MapaGrid mapa = new MapaGrid();
        EstrategiaHibridaGrid estrategia = new EstrategiaHibridaGrid();

        Posicion actual = new Posicion(0, 0);
        List<Posicion> destinos = List.of(
                new Posicion(6, 5),
                new Posicion(1, 2),
                new Posicion(8, 2)
        );

        for (Posicion destino : destinos) {
            estrategia.reiniciarParaNuevoObjetivo();
            actual = navegarSimulado(actual, destino, 15, 15, muros, mapa, estrategia, 200);
            asegurar(actual.equals(destino), "Debe alcanzar el destino " + destino);
        }

        // Al volver al primer destino ya conocido, debe usar ruta BFS conocida directa.
        estrategia.reiniciarParaNuevoObjetivo();
        ObstaculosAdyacentes sensores = leerSensoresSimulados(actual, 15, 15, muros);
        mapa.registrarPaso(actual, sensores);
        Optional<DireccionGrid> primerPaso = estrategia.decidirMovimiento(
                actual, destinos.get(0), sensores, mapa, Integer.MAX_VALUE);
        asegurar(primerPaso.isPresent() && "Ruta conocida · BFS".equals(estrategia.modoActual()),
                "Debe reutilizar el mapa conocido mediante 'Ruta conocida · BFS'");
    }

    /** Verifica la salida de una trampa en U combinando rodeo Bug0 y exploración por fronteras. */
    private static void probarTrampaEnUConRodeoYExploracion() {
        Set<Posicion> muros = new HashSet<>();
        for (int x = 3; x <= 7; x++) {
            muros.add(new Posicion(x, 2));
            muros.add(new Posicion(x, 6));
        }
        for (int y = 2; y <= 6; y++) {
            muros.add(new Posicion(7, y));
        }

        MapaGrid mapa = new MapaGrid();
        EstrategiaHibridaGrid estrategia = new EstrategiaHibridaGrid();
        Posicion inicio = new Posicion(4, 4);
        Posicion meta = new Posicion(10, 4);

        Posicion llegada = navegarSimulado(inicio, meta, 14, 10, muros, mapa, estrategia, 200);
        asegurar(llegada.equals(meta), "Debe rodear la trampa en U y alcanzar " + meta);
    }

    /** Verifica que recorrer un mapa amplio (400x400 con muro largo) ejecuta rápido gracias a la caché. */
    private static void probarRendimientoMapaGrande() {
        Set<Posicion> muros = new HashSet<>();
        for (int y = 100; y <= 300; y++) {
            muros.add(new Posicion(200, y));
        }

        MapaGrid mapa = new MapaGrid();
        EstrategiaHibridaGrid estrategia = new EstrategiaHibridaGrid();
        Posicion inicio = new Posicion(150, 200);
        Posicion meta = new Posicion(260, 200);

        long t0 = System.nanoTime();
        Posicion llegada = navegarSimulado(inicio, meta, 400, 400, muros, mapa, estrategia, 1500);
        long duracionMs = (System.nanoTime() - t0) / 1_000_000L;

        asegurar(llegada.equals(meta), "Debe llegar a la meta en el mapa 400x400");
        asegurar(duracionMs < 1500L, "La decisión con caché/BFS debe ser rápida (tardó " + duracionMs + " ms)");
    }

    /** Verifica que cruzar pisadas de un objetivo previo no provoca rodeos falsos ni pasos extra. */
    private static void probarCruceSobrePisadasAnterioresSinRodeo() {
        Set<Posicion> muros = Set.of();
        MapaGrid mapa = new MapaGrid();
        EstrategiaHibridaGrid estrategia = new EstrategiaHibridaGrid();

        ResultadoSimulacion ida = navegarSimuladoConConteo(
                new Posicion(0, 10), new Posicion(20, 10), 30, 30, muros, mapa, estrategia, 30);
        asegurar(ida.posicionFinal().equals(new Posicion(20, 10)) && ida.pasos() == 20,
                "La ida debe completarse en 20 pasos Manhattan");

        estrategia.reiniciarParaNuevoObjetivo();
        ResultadoSimulacion vuelta = navegarSimuladoConConteo(
                ida.posicionFinal(), new Posicion(10, 0), 30, 30, muros, mapa, estrategia, 25);
        asegurar(vuelta.posicionFinal().equals(new Posicion(10, 0)),
                "Debe llegar al segundo objetivo cruzando pisadas anteriores");
        asegurar(vuelta.pasos() == 20,
                "Debe tardar exactamente 20 pasos Manhattan sin rodeos extra (tardó " + vuelta.pasos() + ")");
    }

    /** Verifica que Bug2 inteligente rodea bloques cuadrados y trampas en U profundas ahorrando energía. */
    private static void probarObstaculoCuadradoYTrampaUProfundaConEnergia() {
        Set<Posicion> cuadrado = new HashSet<>();
        for (int x = 25; x <= 55; x++) {
            for (int y = 25; y <= 55; y++) {
                cuadrado.add(new Posicion(x, y));
            }
        }
        MapaGrid mapaCuadrado = new MapaGrid();
        EstrategiaHibridaGrid estCuadrado = new EstrategiaHibridaGrid();
        Posicion metaCuadrado = new Posicion(70, 40);
        ResultadoSimulacion resCuadrado = navegarSimuladoConConteo(
                new Posicion(10, 40), metaCuadrado, 100, 100, cuadrado, mapaCuadrado, estCuadrado, 140);
        asegurar(resCuadrado.posicionFinal().equals(metaCuadrado),
                "Debe rodear el bloque cuadrado 30x30 dentro del presupuesto (pasos=" + resCuadrado.pasos() + ")");

        Set<Posicion> trampaU = new HashSet<>();
        for (int x = 30; x <= 70; x++) {
            trampaU.add(new Posicion(x, 20));
            trampaU.add(new Posicion(x, 50));
        }
        for (int y = 20; y <= 50; y++) {
            trampaU.add(new Posicion(70, y));
        }
        MapaGrid mapaU = new MapaGrid();
        EstrategiaHibridaGrid estU = new EstrategiaHibridaGrid();
        Posicion metaU = new Posicion(85, 35);
        ResultadoSimulacion resU = navegarSimuladoConConteo(
                new Posicion(40, 35), metaU, 120, 80, trampaU, mapaU, estU, 180);
        asegurar(resU.posicionFinal().equals(metaU),
                "Debe escapar de la trampa en U profunda dentro del presupuesto (pasos=" + resU.pasos() + ")");
    }

    /** Verifica que al cambiar de objetivo aprovecha pasillos conocidos sin desvío mediante Atajo conocido · BFS. */
    private static void probarAtajoInicialBFSSinDesvios() {
        Set<Posicion> muros = Set.of(new Posicion(5, 1), new Posicion(5, 2));
        MapaGrid mapa = new MapaGrid();
        for (int x = 0; x <= 10; x++) {
            Posicion p = new Posicion(x, 0);
            mapa.registrarPaso(p, leerSensoresSimulados(p, 30, 30, muros));
        }
        for (int y = 1; y <= 10; y++) {
            Posicion p = new Posicion(10, y);
            mapa.registrarPaso(p, leerSensoresSimulados(p, 30, 30, muros));
        }

        EstrategiaHibridaGrid estrategia = new EstrategiaHibridaGrid();
        estrategia.reiniciarParaNuevoObjetivo();
        Posicion origen = new Posicion(0, 0);
        Posicion destino = new Posicion(15, 10);
        ObstaculosAdyacentes sensores = leerSensoresSimulados(origen, 30, 30, muros);
        Optional<DireccionGrid> paso = estrategia.decidirMovimiento(origen, destino, sensores, mapa, 100);

        asegurar(paso.isPresent(), "Debe encontrar un movimiento hacia el atajo BFS");
        asegurar("Atajo conocido · BFS".equals(estrategia.modoActual()),
                "Al cambiar de objetivo con corredor sin desvío debe usar 'Atajo conocido · BFS', pero usó: "
                        + estrategia.modoActual());
    }

    /** Verifica la reconstrucción local de bumpers desde MapaGrid solo cuando las 4 vecinas son conocidas. */
    private static void probarReconstruccionBumpersDesdeMapa() {
        MapaGrid mapa = new MapaGrid();
        Posicion centro = new Posicion(5, 5);
        asegurar(mapa.leerObstaculosConocidos(centro).isEmpty(),
                "En mapa vacío no debe reconstruir bumpers");

        ObstaculosAdyacentes esperado = new ObstaculosAdyacentes(true, false, true, false);
        mapa.registrarPaso(centro, esperado);

        Optional<ObstaculosAdyacentes> reconstruido = mapa.leerObstaculosConocidos(centro);
        asegurar(reconstruido.isPresent() && reconstruido.get().equals(esperado),
                "Debe reconstruir los bumpers exactos cuando las 4 vecinas ya están confirmadas");
        asegurar(mapa.leerObstaculosConocidos(new Posicion(6, 5)).isEmpty(),
                "No debe reconstruir bumpers si alguna celda vecina sigue siendo desconocida");
    }

    /** Verifica que en rodeo Bug2 se despega del muro en cuanto tiene vía libre más cerca de la meta. */
    private static void probarDespegueDeMuroLargoConViaLibre() {
        Set<Posicion> muros = new HashSet<>();
        for (int x = 18; x <= 220; x++) {
            muros.add(new Posicion(x, 40));
        }
        for (int x = 18; x <= 28; x++) {
            muros.add(new Posicion(x, 38));
        }
        for (int y = 38; y <= 40; y++) {
            muros.add(new Posicion(28, y));
        }

        MapaGrid mapa = new MapaGrid();
        EstrategiaHibridaGrid estrategia = new EstrategiaHibridaGrid();
        Posicion inicio = new Posicion(25, 39);
        Posicion meta = new Posicion(80, 75);

        ResultadoSimulacion resultado = navegarSimuladoConConteo(
                inicio, meta, 250, 120, muros, mapa, estrategia, 160);
        asegurar(resultado.posicionFinal().equals(meta),
                "Debe despegarse tras rodear la esquina izquierda sin recorrer los 220 de muro (pasos="
                        + resultado.pasos() + ")");
    }

    /** Verifica que al chocar tras venir del Oeste no confunde su propio rastro con una apertura. */
    private static void probarEleccionLadoCercanoSinFalsoPositivoDeRastro() {
        Set<Posicion> muros = new HashSet<>();
        for (int x = 18; x <= 40; x++) {
            muros.add(new Posicion(x, 40));
        }

        MapaGrid mapa = new MapaGrid();
        for (int x = 10; x <= 20; x++) {
            Posicion p = new Posicion(x, 39);
            mapa.registrarPaso(p, leerSensoresSimulados(p, 60, 80, muros));
        }

        EstrategiaHibridaGrid estrategia = new EstrategiaHibridaGrid();
        Posicion choque = new Posicion(20, 39);
        Posicion meta = new Posicion(30, 60);
        for (int x = 10; x < 20; x++) {
            Posicion p = new Posicion(x, 39);
            estrategia.decidirMovimiento(p, meta, leerSensoresSimulados(p, 60, 80, muros), mapa, 200);
        }

        Optional<DireccionGrid> giro = estrategia.decidirMovimiento(
                choque, meta, leerSensoresSimulados(choque, 60, 80, muros), mapa, 200);
        asegurar(giro.isPresent() && giro.get() == DireccionGrid.ESTE,
                "Debe rodear hacia ESTE (más cercano al reno) en vez de volver al OESTE por su rastro: " + giro);
    }

    /** Verifica que ante un muro gigante asimétrico el corte progresivo cambia al extremo corto vía BFS. */
    private static void probarCorteRodeoMuroAsimetricoGigante() {
        Set<Posicion> muros = new HashSet<>();
        for (int x = 85; x <= 260; x++) {
            muros.add(new Posicion(x, 110));
        }
        for (int y = 5; y <= 110; y++) {
            muros.add(new Posicion(260, y));
        }

        MapaGrid mapa = new MapaGrid();
        EstrategiaHibridaGrid estrategia = new EstrategiaHibridaGrid();
        Posicion inicio = new Posicion(100, 100);
        Posicion meta = new Posicion(100, 180);

        ResultadoSimulacion resultado = navegarSimuladoConConteo(
                inicio, meta, 300, 220, muros, mapa, estrategia, 320);
        asegurar(resultado.posicionFinal().equals(meta),
                "Debe cortar el rodeo largo y rodear por el extremo corto usando BFS (pasos="
                        + resultado.pasos() + ")");
    }

    /** Verifica que en un muro en L invertida salta al otro extremo sin rellenar el espacio vacío interior. */
    private static void probarMuroLInvertidaSinRellenarInterior() {
        Set<Posicion> muros = new HashSet<>();
        for (int x = 40; x <= 120; x++) {
            muros.add(new Posicion(x, 100));
        }
        for (int y = 100; y <= 260; y++) {
            muros.add(new Posicion(40, y));
        }

        MapaGrid mapa = new MapaGrid();
        EstrategiaHibridaGrid estrategia = new EstrategiaHibridaGrid();
        Posicion inicio = new Posicion(90, 140);
        Posicion meta = new Posicion(90, 60);

        ResultadoSimulacion resultado = navegarSimuladoConConteo(
                inicio, meta, 200, 300, muros, mapa, estrategia, 360);
        asegurar(resultado.posicionFinal().equals(meta),
                "Debe rodear la L invertida llegando a la meta (pasos=" + resultado.pasos() + ")");
        asegurar(resultado.pasos() <= 320 && mapa.celdasConocidas() < 700,
                "No debe gastar energía rellenando el interior vacío de la L (pasos="
                        + resultado.pasos() + ", celdas=" + mapa.celdasConocidas() + ")");
    }

    /** Verifica EntornoGrid: compatibilidad, rutas /agents/102, energía opcional y retorno AccionResultado. */
    private static void probarEntornoGridPorParticipanteYSinEnergia() throws Exception {
        AtomicInteger llamadasEnergia = new AtomicInteger(0);
        HttpServer servidor = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        servidor.createContext("/api/v1", exchange -> atenderPeticionMock(exchange, llamadasEnergia));
        servidor.start();

        try {
            String baseUrl = "http://127.0.0.1:" + servidor.getAddress().getPort();
            DBALabClient cliente = new DBALabClient(baseUrl, TOKEN_PRUEBA);
            DBALabParser parser = new DBALabParser();

            RetoInfo retoSinEnergia = parser.parsearDetalleReto("""
                    {
                      "id": 25,
                      "environmentType": "GRID_2D",
                      "missionType": "RESCUE",
                      "agents": [
                        {"roleCode": "SANTA", "agentTypeId": 101, "actionCodes": ["grid.rescue.validate", "grid.rescue.deliver"], "sensorCodes": []},
                        {"roleCode": "PRINCIPAL", "agentTypeId": 102, "actionCodes": ["grid.move.north", "grid.move.east", "grid.move.south", "grid.move.west"], "sensorCodes": ["grid.position", "grid.bumpers"]},
                        {"roleCode": "RUDOLPH", "agentTypeId": 103, "actionCodes": ["grid.rescue.next-objective"], "sensorCodes": ["grid.rescue.objective"]}
                      ]
                    }
                    """);

            EntornoGrid entorno = new EntornoGrid();
            asegurar(entorno.esCompatible(retoSinEnergia), "Debe considerar compatible el reto RESCUE sin grid.energy");

            entorno.configurar(retoSinEnergia, cliente);
            entorno.vincularRun("run-77");
            asegurar("102".equals(entorno.getAgentTypeId()), "Debe resolver agentTypeId=102 para PRINCIPAL");

            Optional<Posicion> pos = entorno.leerPosicion();
            asegurar(pos.isPresent() && new Posicion(2, 3).equals(pos.get()),
                    "Debe leer la posición desde /agents/102/perceptions/grid.position");

            Optional<ObstaculosAdyacentes> bumpers = entorno.leerObstaculos();
            asegurar(bumpers.isPresent() && bumpers.get().bloquea(DireccionGrid.NORTE)
                    && !bumpers.get().bloquea(DireccionGrid.ESTE),
                    "Debe leer bumpers desde /agents/102/perceptions/grid.bumpers");

            Optional<Energia> energia = entorno.leerEnergia();
            asegurar(energia.isPresent() && !entorno.esEnergiaFinita(energia.get()),
                    "Sin grid.energy declarado debe devolver energía UNLIMITED");
            asegurar(llamadasEnergia.get() == 0,
                    "No debe llamar a perceptions/grid.energy cuando el reto no lo declara");

            AccionResultado res = entorno.mover(DireccionGrid.ESTE);
            asegurar(res.isAplicada() && Long.valueOf(88L).equals(res.actionId()),
                    "mover() debe devolver AccionResultado completo con actionId=88");
            asegurar(entorno.isActivo(), "El run debe seguir activo tras el movimiento");
        } finally {
            servidor.stop(0);
        }
    }

    /** Simula paso a paso la navegación local de EstrategiaHibridaGrid sobre un tablero cerrado. */
    private static Posicion navegarSimulado(
            Posicion inicio,
            Posicion destino,
            int ancho,
            int alto,
            Set<Posicion> muros,
            MapaGrid mapa,
            EstrategiaHibridaGrid estrategia,
            int maxPasos) {
        return navegarSimuladoConConteo(inicio, destino, ancho, alto, muros, mapa, estrategia, maxPasos)
                .posicionFinal();
    }

    /** Simula la navegación local devolviendo tanto la posición final como el total de pasos dados. */
    private static ResultadoSimulacion navegarSimuladoConConteo(
            Posicion inicio,
            Posicion destino,
            int ancho,
            int alto,
            Set<Posicion> muros,
            MapaGrid mapa,
            EstrategiaHibridaGrid estrategia,
            int maxPasos) {

        Posicion actual = inicio;
        int pasos = 0;

        while (!actual.equals(destino) && pasos < maxPasos) {
            ObstaculosAdyacentes sensores = leerSensoresSimulados(actual, ancho, alto, muros);
            mapa.registrarPaso(actual, sensores);
            Optional<DireccionGrid> decision = estrategia.decidirMovimiento(
                    actual, destino, sensores, mapa, maxPasos - pasos);
            asegurar(decision.isPresent(), "La estrategia se bloqueó antes de llegar a " + destino + " en " + actual);
            DireccionGrid dir = decision.get();
            asegurar(!sensores.bloquea(dir), "La estrategia eligió un paso bloqueado: " + dir);
            actual = dir.desde(actual);
            pasos++;
        }

        return new ResultadoSimulacion(actual, pasos);
    }

    /** Calcula los bumpers simulados considerando límites [0..ancho-1, 0..alto-1] y muros. */
    private static ObstaculosAdyacentes leerSensoresSimulados(
            Posicion actual,
            int ancho,
            int alto,
            Set<Posicion> muros) {

        return new ObstaculosAdyacentes(
                estaBloqueada(DireccionGrid.NORTE.desde(actual), ancho, alto, muros),
                estaBloqueada(DireccionGrid.ESTE.desde(actual), ancho, alto, muros),
                estaBloqueada(DireccionGrid.SUR.desde(actual), ancho, alto, muros),
                estaBloqueada(DireccionGrid.OESTE.desde(actual), ancho, alto, muros)
        );
    }

    /** Indica si una celda cae fuera del tablero simulado o contiene un muro. */
    private static boolean estaBloqueada(Posicion p, int ancho, int alto, Set<Posicion> muros) {
        return p.x() < 0 || p.y() < 0 || p.x() >= ancho || p.y() >= alto || muros.contains(p);
    }

    /** Router mínimo para probar EntornoGrid contra rutas de participante. */
    private static void atenderPeticionMock(HttpExchange exchange, AtomicInteger llamadasEnergia) throws IOException {
        String metodo = exchange.getRequestMethod();
        String ruta = exchange.getRequestURI().getPath();

        if ("POST".equals(metodo) && "/api/v1/runs/run-77/agents/102/perceptions/grid.position".equals(ruta)) {
            responder(exchange, 200, """
                    {"sensorId":"grid.position","value":{"x":2,"y":3},
                     "control":{"runId":"run-77","runStatus":"ACTIVE","reasonCode":null}}
                    """);
        } else if ("POST".equals(metodo) && "/api/v1/runs/run-77/agents/102/perceptions/grid.bumpers".equals(ruta)) {
            responder(exchange, 200, """
                    {"sensorId":"grid.bumpers","value":{"north":true,"east":false,"south":false,"west":false},
                     "control":{"runId":"run-77","runStatus":"ACTIVE","reasonCode":null}}
                    """);
        } else if ("POST".equals(metodo) && "/api/v1/runs/run-77/agents/102/perceptions/grid.energy".equals(ruta)) {
            llamadasEnergia.incrementAndGet();
            responder(exchange, 422, "{\"code\":\"SENSOR_NOT_AVAILABLE\",\"message\":\"Sin energía\"}");
        } else if ("POST".equals(metodo) && "/api/v1/runs/run-77/agents/102/actions".equals(ruta)) {
            responder(exchange, 200, """
                    {"actionId":88,"actionStatus":"APPLIED","reasonCode":null,
                     "input":{"actionCode":"grid.move.east"},
                     "control":{"runId":"run-77","runStatus":"ACTIVE","reasonCode":null}}
                    """);
        } else {
            responder(exchange, 404, "{\"code\":\"NOT_FOUND\",\"message\":\"Ruta inesperada: " + ruta + "\"}");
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

    /** Comprueba una aserción lanzando AssertionError si no se cumple. */
    private static void asegurar(boolean condicion, String mensaje) {
        if (!condicion) {
            throw new AssertionError("Fallo de prueba: " + mensaje);
        }
    }
}
