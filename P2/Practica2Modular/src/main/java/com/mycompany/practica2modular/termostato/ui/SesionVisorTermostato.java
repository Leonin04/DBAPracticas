package com.mycompany.practica2modular.termostato.ui;

import com.mycompany.practica2modular.api.DBALabClient;
import com.mycompany.practica2modular.api.DBALabParser;
import com.mycompany.practica2modular.api.RetoInfo;
import com.mycompany.practica2modular.termostato.agente.AgenteTermostato;
import com.mycompany.practica2modular.termostato.entorno.EntornoTermostato;
import com.mycompany.practica2modular.termostato.modelo.VistaTermostato;
import jade.core.Profile;
import jade.core.ProfileImpl;
import jade.core.Runtime;
import jade.wrapper.AgentContainer;
import jade.wrapper.StaleProxyException;
import java.util.Comparator;
import java.util.List;
import javax.swing.SwingUtilities;
import javax.swing.Timer;

/** Reutiliza el contenedor JADE y crea un agente nuevo para cada reto del visor. */
public final class SesionVisorTermostato implements AgenteTermostato.Observador {
    private static final int RETRASO_CIERRE_MS = 15_000;

    private final List<Long> retos;
    private final AgentContainer contenedor;
    private final VisorTermostato visor;
    private int indice;
    private boolean ejecutando;
    private boolean cerrado;
    private Timer temporizadorCierre;

    private SesionVisorTermostato(List<Long> retos, int indice, AgentContainer contenedor) {
        this.retos = retos;
        this.indice = indice;
        this.contenedor = contenedor;
        this.visor = new VisorTermostato(this::siguiente, this::cerrar);
    }

    /** Descubre los retos compatibles de Termostato, inicia JADE y abre la ventana del visor. */
    public static void abrir(Long id) throws Exception {
        EntornoTermostato entorno = new EntornoTermostato();
        var retos = new DBALabParser().parsearRetos(new DBALabClient().descubrirRetos()).stream()
                .filter(entorno::esCompatible)
                .map(RetoInfo::id)
                .sorted(Comparator.naturalOrder())
                .toList();
        int indice;
        if (id == null) {
            indice = 0;
        } else {
            indice = retos.indexOf(id);
        }
        if (retos.isEmpty() || indice < 0) {
            throw new IllegalArgumentException(
                    "No se encontró el reto Termostato solicitado entre los retos compatibles.");
        }

        Runtime runtime = Runtime.instance();
        runtime.setCloseVM(true);
        Profile perfil = new ProfileImpl();
        perfil.setParameter(Profile.GUI, "false");
        var contenedor = runtime.createMainContainer(perfil);
        try {
            SwingUtilities.invokeAndWait(() -> {
                var sesion = new SesionVisorTermostato(retos, indice, contenedor);
                sesion.visor.mostrar();
                sesion.iniciar();
            });
        } catch (Exception e) {
            contenedor.kill();
            throw e;
        }
    }

    /** Crea y arranca un nuevo AgenteTermostato para el reto actual de la lista. */
    private void iniciar() {
        cancelarCierreAutomatico();
        long id = retos.get(indice);
        visor.iniciarReto(id, indice + 1, retos.size());
        ejecutando = true;
        try {
            contenedor.createNewAgent("termostato-" + id, AgenteTermostato.class.getName(),
                    new Object[]{id, this}).start();
        } catch (StaleProxyException e) {
            visor.mostrarError(e.getMessage());
            finalizarReto();
        }
    }

    @Override
    public void accept(VistaTermostato vista) {
        visor.actualizar(vista);
    }

    @Override
    public void terminado() {
        SwingUtilities.invokeLater(this::finalizarReto);
    }

    /** Marca el reto como terminado y habilita el avance al siguiente o programa el cierre. */
    private void finalizarReto() {
        ejecutando = false;
        if (cerrado) {
            cerrarContenedor();
        } else {
            boolean hayMasRetos = indice + 1 < retos.size();
            visor.habilitarSiguiente(hayMasRetos);
            if (!hayMasRetos) {
                programarCierreAutomatico();
            }
        }
    }

    /** Pasa al siguiente reto compatible cuando el actual ya ha finalizado. */
    private void siguiente() {
        if (!cerrado && !ejecutando && indice + 1 < retos.size()) {
            indice++;
            iniciar();
        }
    }

    /** Gestiona el cierre de la ventana apagando JADE si no hay ningún agente activo. */
    private void cerrar() {
        cerrado = true;
        cancelarCierreAutomatico();
        if (!ejecutando) {
            cerrarContenedor();
        }
    }

    /** Programa el cierre automático de la ventana tras completar el último reto. */
    private void programarCierreAutomatico() {
        cancelarCierreAutomatico();
        temporizadorCierre = new Timer(RETRASO_CIERRE_MS, evento -> {
            if (!cerrado && !ejecutando) {
                visor.cerrarVentana();
            }
        });
        temporizadorCierre.setRepeats(false);
        temporizadorCierre.start();
    }

    private void cancelarCierreAutomatico() {
        if (temporizadorCierre != null) {
            temporizadorCierre.stop();
            temporizadorCierre = null;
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
