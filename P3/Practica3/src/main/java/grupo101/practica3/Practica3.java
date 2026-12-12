package grupo101.practica3;

import grupo101.practica3.api.DBALabClient;
import grupo101.practica3.api.DBALabParser;
import grupo101.practica3.api.ParticipanteInfo;
import grupo101.practica3.api.RetoInfo;
import grupo101.practica3.core.ConfiguracionAgente;
import grupo101.practica3.grid.agente.AgenteGrid;
import grupo101.practica3.grid.entorno.EntornoGrid;
import grupo101.practica3.grid.modelo.VistaGrid;
import grupo101.practica3.grid.ui.ObservadorRescate;
import grupo101.practica3.grid.ui.SesionVisorGrid;
import grupo101.practica3.protocolo.EventoMensaje;
import grupo101.practica3.protocolo.NombresAgentes;
import jade.core.Profile;
import jade.core.ProfileImpl;
import jade.core.Runtime;
import jade.wrapper.AgentContainer;
import jade.wrapper.ControllerException;
import jade.wrapper.StaleProxyException;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Scanner;
import java.util.concurrent.CountDownLatch;

/**
 * Punto de entrada para lanzar el sistema multiagente de rescate de la Práctica 3.
 * Permite ejecutar un solo reto (en consola o GUI), la secuencia completa 20 -> 21 -> 22
 * (en consola o GUI) o listar los retos de rescate compatibles.
 */
public class Practica3 {

    public static final List<Long> RETOS_SECUENCIA = List.of(20L, 21L, 22L);

    private static final String CLASE_ELFO = "grupo101.practica3.elfo.AgenteElfo";
    private static final String CLASE_RUDOLPH = "grupo101.practica3.rudolph.AgenteRudolph";
    private static final String CLASE_BUSCADOR = AgenteGrid.class.getName();
    private static final String CLASE_SANTA = "grupo101.practica3.santa.AgenteSanta";

    private static final int MAX_ESPERAS_DESREGISTRO = 25;
    private static final long PAUSA_DESREGISTRO_MS = 120L;

    /** Arranca el modo elegido por argumentos o mediante menú interactivo por consola. */
    public static void main(String[] args) throws Exception {
        String modo;
        Long challengeId = null;

        if (args.length > 0) {
            modo = normalizarModo(args[0]);
            if (args.length > 1 && !args[1].isBlank()) {
                challengeId = Long.valueOf(args[1].trim());
            }
        } else {
            Scanner scanner = new Scanner(System.in);
            modo = seleccionarModoInteractivo(scanner);
            if ("consola".equals(modo) || "gui".equals(modo)) {
                challengeId = pedirIdRetoInteractivo(scanner);
            }
        }

        DBALabClient cliente = new DBALabClient();
        DBALabParser parser = new DBALabParser();

        if ("listar".equals(modo)) {
            listarRetosRescate(cliente, parser);
        } else if ("secuencia".equals(modo)) {
            List<RetoInfo> retos = obtenerRetosPorIds(cliente, parser, RETOS_SECUENCIA);
            lanzarSecuenciaConsola(cliente, retos);
        } else if ("secuencia-gui".equals(modo)) {
            lanzarListaGui(cliente, parser, RETOS_SECUENCIA);
        } else if ("gui".equals(modo)) {
            List<Long> ids = resolverIdsUnReto(cliente, parser, challengeId);
            lanzarListaGui(cliente, parser, ids);
        } else if ("consola".equals(modo)) {
            List<Long> ids = resolverIdsUnReto(cliente, parser, challengeId);
            List<RetoInfo> retos = obtenerRetosPorIds(cliente, parser, ids);
            lanzarSecuenciaConsola(cliente, retos);
        } else {
            throw new IllegalArgumentException(
                    "Modo no reconocido: '" + modo
                            + "'. Usa 'consola <id>', 'gui <id>', 'secuencia', 'secuencia-gui' o 'listar'.");
        }
    }

    /** Resuelve la lista unitaria con el challengeId pedido o el primer reto compatible. */
    private static List<Long> resolverIdsUnReto(
            DBALabClient cliente,
            DBALabParser parser,
            Long challengeId) {

        List<Long> resultado;
        if (challengeId != null) {
            resultado = List.of(challengeId);
        } else {
            Map<Long, RetoInfo> retos = descubrirRetosRescate(cliente, parser);
            if (retos.isEmpty()) {
                throw new IllegalStateException("No se encontró ningún reto RESCUE en GRID_2D compatible.");
            }
            resultado = List.of(retos.keySet().iterator().next());
        }
        return resultado;
    }

    /** Obtiene y valida el detalle completo de todos los retos indicados conservando el orden. */
    private static List<RetoInfo> obtenerRetosPorIds(
            DBALabClient cliente,
            DBALabParser parser,
            List<Long> ids) {

        List<RetoInfo> retos = new ArrayList<>();
        for (Long id : ids) {
            retos.add(obtenerRetoPorId(cliente, parser, id));
        }
        return List.copyOf(retos);
    }

    /** Abre el visor gráfico ejecutando únicamente la lista de retos indicada en secuencia. */
    private static void lanzarListaGui(
            DBALabClient cliente,
            DBALabParser parser,
            List<Long> ids) throws Exception {

        Map<Long, RetoInfo> mapaRetos = new LinkedHashMap<>();
        for (RetoInfo reto : obtenerRetosPorIds(cliente, parser, ids)) {
            mapaRetos.put(reto.id(), reto);
        }

        SesionVisorGrid.abrirConLanzador(ids, ids.get(0), (contenedor, idReto, observador) -> {
            RetoInfo reto = mapaRetos.get(idReto);
            if (reto == null) {
                throw new IllegalStateException("No se encontró el detalle del reto " + idReto);
            }
            esperarDesregistroAgentes(contenedor);
            lanzarEquipoRescate(contenedor, reto, cliente, observador, true);
        });
    }

    /** Ejecuta en consola uno o varios retos seguidos reutilizando un único contenedor JADE. */
    private static void lanzarSecuenciaConsola(DBALabClient cliente, List<RetoInfo> retos) throws Exception {
        Runtime runtime = Runtime.instance();
        runtime.setCloseVM(false);
        Profile perfil = new ProfileImpl();
        perfil.setParameter(Profile.GUI, "false");
        AgentContainer contenedor = runtime.createMainContainer(perfil);

        try {
            int total = retos.size();
            for (int i = 0; i < total; i++) {
                RetoInfo reto = retos.get(i);
                System.out.println();
                System.out.println("=== Iniciando reto " + reto.id() + " (" + (i + 1) + " de " + total + ") ===");

                CountDownLatch finReto = new CountDownLatch(1);
                ObservadorRescate observadorConsola = crearObservadorFinConsola(finReto);
                lanzarEquipoRescate(contenedor, reto, cliente, observadorConsola, true);

                finReto.await();
                esperarDesregistroAgentes(contenedor);
                System.out.println("=== Reto " + reto.id() + " finalizado ===");
            }
        } finally {
            try {
                contenedor.kill();
            } catch (Exception ignored) {
                // El contenedor ya pudo cerrarse durante la parada.
            }
            runtime.shutDown();
        }
        System.exit(0);
    }

    /** Crea un observador mínimo de consola para detectar el fin de cada reto en secuencia. */
    private static ObservadorRescate crearObservadorFinConsola(CountDownLatch finReto) {
        return new ObservadorRescate() {
            @Override
            public void registrarMensaje(EventoMensaje evento) {
            }

            @Override
            public void actualizarProgreso(String runId, String fase, int renosRecogidos,
                    boolean cabanaHabilitada, String estado) {
            }

            @Override
            public void terminado() {
                finReto.countDown();
            }

            @Override
            public void accept(VistaGrid vista) {
            }
        };
    }

    /** Espera brevemente hasta que los cuatro agentes previos queden desregistrados de JADE. */
    private static void esperarDesregistroAgentes(AgentContainer contenedor) {
        List<String> nombres = List.of(
                NombresAgentes.ELFO,
                NombresAgentes.RUDOLPH,
                NombresAgentes.BUSCADOR,
                NombresAgentes.SANTA
        );
        int intento = 0;
        boolean todosFuera = false;

        while (!todosFuera && intento < MAX_ESPERAS_DESREGISTRO) {
            todosFuera = true;
            for (String nombre : nombres) {
                if (agentePresente(contenedor, nombre)) {
                    todosFuera = false;
                }
            }
            if (!todosFuera) {
                intento++;
                try {
                    Thread.sleep(PAUSA_DESREGISTRO_MS);
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                    intento = MAX_ESPERAS_DESREGISTRO;
                }
            }
        }
    }

    /** Indica si un agente con el nombre local dado sigue activo en el contenedor JADE. */
    private static boolean agentePresente(AgentContainer contenedor, String nombreLocal) {
        boolean presente = true;
        try {
            contenedor.getAgent(nombreLocal);
        } catch (ControllerException e) {
            presente = false;
        }
        return presente;
    }

    /** Imprime por consola todos los retos RESCUE compatibles y sus participantes por rol. */
    private static void listarRetosRescate(DBALabClient cliente, DBALabParser parser) {
        Map<Long, RetoInfo> retos = descubrirRetosRescate(cliente, parser);
        if (retos.isEmpty()) {
            System.out.println("No hay retos RESCUE en GRID_2D compatibles disponibles.");
        } else {
            System.out.println("Retos RESCUE compatibles disponibles:");
            for (RetoInfo reto : retos.values()) {
                System.out.println("  - challengeId=" + reto.id() + " (" + reto.environmentType() + ")");
                for (ParticipanteInfo participante : reto.agents()) {
                    System.out.println("      * " + participante.roleCode()
                            + " -> agentTypeId=" + participante.agentTypeId());
                }
            }
        }
    }

    /**
     * Descubre todos los retos compatibles consultando el listado y el detalle de cada candidato
     * ordenado de menor a mayor challengeId.
     */
    public static Map<Long, RetoInfo> descubrirRetosRescate(DBALabClient cliente, DBALabParser parser) {
        EntornoGrid validador = new EntornoGrid();
        List<RetoInfo> candidatos = parser.parsearRetos(cliente.descubrirRetos()).stream()
                .filter(candidato -> RetoInfo.ENTORNO_GRID_2D.equalsIgnoreCase(candidato.environmentType()))
                .filter(candidato -> candidato.missionType() == null
                        || RetoInfo.MISION_RESCATE.equalsIgnoreCase(candidato.missionType()))
                .sorted(Comparator.comparingLong(RetoInfo::id))
                .toList();

        Map<Long, RetoInfo> compatibles = new LinkedHashMap<>();
        for (RetoInfo candidato : candidatos) {
            RetoInfo detalle = parser.parsearDetalleReto(cliente.obtenerDetalleReto(candidato.id()));
            if (validador.esCompatible(detalle)) {
                compatibles.put(detalle.id(), detalle);
            }
        }

        return Map.copyOf(compatibles);
    }

    /** Obtiene y valida el detalle completo de un reto específico por su identificador. */
    public static RetoInfo obtenerRetoPorId(DBALabClient cliente, DBALabParser parser, long challengeId) {
        RetoInfo detalle = parser.parsearDetalleReto(cliente.obtenerDetalleReto(challengeId));
        EntornoGrid validador = new EntornoGrid();
        if (!validador.esCompatible(detalle)) {
            throw new IllegalStateException(
                    "El reto " + challengeId + " no es un reto RESCUE en GRID_2D compatible.");
        }
        return detalle;
    }

    /**
     * Crea y arranca en el contenedor JADE los cuatro agentes de la Práctica 3 en orden seguro
     * (Elfo, Rudolph y Buscador antes que Santa) para evitar que el CFP inicial se pierda.
     */
    public static void lanzarEquipoRescate(
            AgentContainer contenedor,
            RetoInfo reto,
            DBALabClient cliente,
            ObservadorRescate observador,
            boolean cerrarContenedorDesdeBuscador) throws StaleProxyException {

        ConfiguracionAgente cfgElfo = ConfiguracionAgente.paraAgente(null, null, observador);
        ConfiguracionAgente cfgSecundario = ConfiguracionAgente.paraAgente(reto, cliente, observador);
        ConfiguracionAgente cfgBuscador = ConfiguracionAgente.paraCoordinador(
                reto, cliente, observador, cerrarContenedorDesdeBuscador);

        contenedor.createNewAgent(NombresAgentes.ELFO, CLASE_ELFO, new Object[]{cfgElfo}).start();
        contenedor.createNewAgent(NombresAgentes.RUDOLPH, CLASE_RUDOLPH, new Object[]{cfgSecundario}).start();
        contenedor.createNewAgent(NombresAgentes.BUSCADOR, CLASE_BUSCADOR, new Object[]{cfgBuscador}).start();
        contenedor.createNewAgent(NombresAgentes.SANTA, CLASE_SANTA, new Object[]{cfgSecundario}).start();
    }

    /** Normaliza los alias aceptados para los distintos modos de ejecución. */
    private static String normalizarModo(String crudo) {
        String limpio = crudo == null ? "" : crudo.trim().toLowerCase();
        String modo;

        if ("secuencia-gui".equals(limpio) || "todos-gui".equals(limpio) || "serie-gui".equals(limpio)) {
            modo = "secuencia-gui";
        } else if ("secuencia".equals(limpio) || "todos".equals(limpio)
                || "serie".equals(limpio) || "secuencia-consola".equals(limpio)) {
            modo = "secuencia";
        } else if ("gui".equals(limpio) || "reto-gui".equals(limpio)
                || "rescate-gui".equals(limpio) || "visor".equals(limpio)) {
            modo = "gui";
        } else if ("consola".equals(limpio) || "reto".equals(limpio)
                || "rescate".equals(limpio) || "sin-gui".equals(limpio)) {
            modo = "consola";
        } else if ("listar".equals(limpio) || "retos".equals(limpio)) {
            modo = "listar";
        } else {
            modo = limpio;
        }

        return modo;
    }

    /** Solicita al usuario el modo de ejecución mediante menú por consola. */
    private static String seleccionarModoInteractivo(Scanner scanner) {
        System.out.println("Práctica 3 · Rescate en Grid");
        System.out.println("  1. Ejecutar un solo reto (indicar ID)");
        System.out.println("  2. Ejecutar secuencia completa (20 -> 21 -> 22)");
        System.out.println("  3. Listar retos RESCUE disponibles");
        System.out.print("Opción: ");
        String opcion = scanner.nextLine().trim().toLowerCase();

        String modo;
        if ("1".equals(opcion) || "reto".equals(opcion) || "consola".equals(opcion)) {
            modo = pedirFormatoVisualizacion(scanner, "consola", "gui");
        } else if ("2".equals(opcion) || "secuencia".equals(opcion) || "todos".equals(opcion)) {
            modo = pedirFormatoVisualizacion(scanner, "secuencia", "secuencia-gui");
        } else if ("3".equals(opcion) || "listar".equals(opcion) || "retos".equals(opcion)) {
            modo = "listar";
        } else {
            throw new IllegalArgumentException("Opción no válida: " + opcion);
        }

        return modo;
    }

    /** Pregunta si la ejecución seleccionada se lanzará en consola o con visor gráfico. */
    private static String pedirFormatoVisualizacion(Scanner scanner, String modoConsola, String modoGui) {
        System.out.println("Selecciona el formato:");
        System.out.println("  1. Consola (sin GUI)");
        System.out.println("  2. Con GUI (visor + chat FIPA)");
        System.out.print("Opción: ");
        String opcion = scanner.nextLine().trim().toLowerCase();

        String resultado;
        if ("1".equals(opcion) || "consola".equals(opcion) || "sin-gui".equals(opcion)) {
            resultado = modoConsola;
        } else if ("2".equals(opcion) || "gui".equals(opcion) || "visor".equals(opcion)) {
            resultado = modoGui;
        } else {
            throw new IllegalArgumentException("Opción no válida: " + opcion);
        }
        return resultado;
    }

    /** Pide el challengeId concreto por consola (o null para usar el primero compatible). */
    private static Long pedirIdRetoInteractivo(Scanner scanner) {
        Long challengeId = null;
        System.out.print("ID del reto (20, 21, 22... o Enter para el primero compatible): ");
        String entrada = scanner.nextLine().trim();
        if (!entrada.isEmpty()) {
            challengeId = Long.valueOf(entrada);
        }
        return challengeId;
    }
}
