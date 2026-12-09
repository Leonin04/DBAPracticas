package grupo101.practica3.grid.ui;

import grupo101.practica3.api.DBALabClient;
import grupo101.practica3.api.DBALabParser;
import grupo101.practica3.api.RetoInfo;
import grupo101.practica3.grid.agente.AgenteGrid;
import grupo101.practica3.grid.entorno.EntornoGrid;
import grupo101.practica3.grid.modelo.VistaGrid;
import grupo101.practica3.protocolo.EventoMensaje;
import jade.core.Profile;
import jade.core.ProfileImpl;
import jade.core.Runtime;
import jade.wrapper.AgentContainer;
import jade.wrapper.StaleProxyException;
import java.util.Comparator;
import java.util.List;
import javax.swing.SwingUtilities;
import javax.swing.Timer;

/** Gestiona la ventana de observación y la sesión JADE del rescate en Grid. */
public final class SesionVisorGrid implements ObservadorRescate, AgenteGrid.Observador {

    private static final int RETRASO_SIGUIENTE_MS = 8_000;
    private static final int RETRASO_CIERRE_MS = 15_000;

    private final List<Long> retos;
    private final AgentContainer contenedor;
    private final VisorGrid visor;
    private final LanzadorReto lanzador;
    private int indice;
    private boolean ejecutando;
    private boolean cerrado;
    private Timer temporizador;

    /** Estrategia para arrancar los agentes JADE correspondientes a un challengeId. */
    @FunctionalInterface
    public interface LanzadorReto {
        void lanzar(AgentContainer contenedor, long challengeId, ObservadorRescate observador) throws StaleProxyException;
    }

    private SesionVisorGrid(List<Long> retos, int indice, AgentContainer contenedor, LanzadorReto lanzador) {
        this.retos = retos;
        this.indice = indice;
        this.contenedor = contenedor;
        this.lanzador = lanzador;
        this.visor = new VisorGrid(this::siguiente, this::cerrar);
    }

    /** Descubre retos disponibles, inicia JADE y abre el visor usando el lanzador por defecto. */
    public static void abrir(Long id) throws Exception {
        EntornoGrid entorno = new EntornoGrid();
        var retos = new DBALabParser().parsearRetos(new DBALabClient().descubrirRetos()).stream()
                .filter(entorno::esCompatible)
                .map(RetoInfo::id)
                .sorted(Comparator.naturalOrder())
                .toList();
        abrirConLanzador(retos, id, (contenedor, challengeId, observador) ->
                contenedor.createNewAgent("grid-" + challengeId, AgenteGrid.class.getName(),
                        new Object[]{challengeId, observador}).start());
    }

    /** Abre el visor para una lista concreta de retos y un lanzador de agentes (p. ej. los 4 agentes de P3). */
    public static void abrirConLanzador(List<Long> retos, Long id, LanzadorReto lanzador) throws Exception {
        int indice = id == null ? 0 : retos.indexOf(id);
        if (retos.isEmpty() || indice < 0) {
            throw new IllegalArgumentException("No se encontró el reto solicitado entre los retos compatibles.");
        }

        Runtime runtime = Runtime.instance();
        runtime.setCloseVM(true);
        Profile perfil = new ProfileImpl();
        perfil.setParameter(Profile.GUI, "false");
        var contenedor = runtime.createMainContainer(perfil);
        try {
            SwingUtilities.invokeAndWait(() -> {
                var sesion = new SesionVisorGrid(retos, indice, contenedor, lanzador);
                sesion.visor.mostrar();
                sesion.iniciar();
            });
        } catch (Exception e) {
            contenedor.kill();
            throw e;
        }
    }

    private void iniciar() {
        cancelarTemporizador();
        long id = retos.get(indice);
        visor.iniciarReto(id, indice + 1, retos.size());
        ejecutando = true;
        try {
            lanzador.lanzar(contenedor, id, this);
        } catch (StaleProxyException e) {
            visor.mostrarError(e.getMessage());
            finalizarReto();
        }
    }

    @Override
    public void accept(VistaGrid vista) {
        visor.actualizar(vista);
    }

    @Override
    public void registrarMensaje(EventoMensaje evento) {
        visor.registrarMensaje(evento);
    }

    @Override
    public void actualizarProgreso(String runId, String fase, int renosRecogidos,
            boolean cabanaHabilitada, String estado) {
        visor.actualizarProgreso(runId, fase, renosRecogidos, cabanaHabilitada, estado);
    }

    @Override
    public void terminado() {
        SwingUtilities.invokeLater(this::finalizarReto);
    }

    private void finalizarReto() {
        ejecutando = false;
        if (cerrado) {
            cerrarContenedor();
        } else {
            boolean hayMasRetos = indice + 1 < retos.size();
            visor.habilitarSiguiente(hayMasRetos);
            if (hayMasRetos) {
                programarTemporizador(RETRASO_SIGUIENTE_MS, this::siguiente);
            } else {
                programarTemporizador(RETRASO_CIERRE_MS, visor::cerrarVentana);
            }
        }
    }

    private void siguiente() {
        if (!cerrado && !ejecutando && indice + 1 < retos.size()) {
            cancelarTemporizador();
            indice++;
            iniciar();
        }
    }

    private void cerrar() {
        cerrado = true;
        cancelarTemporizador();
        if (!ejecutando) {
            cerrarContenedor();
        }
    }

    private void programarTemporizador(int retrasoMs, Runnable accion) {
        cancelarTemporizador();
        temporizador = new Timer(retrasoMs, evento -> {
            if (!cerrado && !ejecutando) {
                accion.run();
            }
        });
        temporizador.setRepeats(false);
        temporizador.start();
    }

    private void cancelarTemporizador() {
        if (temporizador != null) {
            temporizador.stop();
            temporizador = null;
        }
    }

    private void cerrarContenedor() {
        Thread.ofPlatform().start(() -> {
            try {
                contenedor.kill();
            } catch (StaleProxyException e) {
                System.err.println("No se pudo cerrar JADE: " + e.getMessage());
            }
        });
    }
}
