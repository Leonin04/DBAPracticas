package com.mycompany.practica2modular.grid.ui;

import com.mycompany.practica2modular.api.DBALabClient;
import com.mycompany.practica2modular.api.DBALabParser;
import com.mycompany.practica2modular.api.RetoInfo;
import com.mycompany.practica2modular.grid.AgenteGrid;
import com.mycompany.practica2modular.grid.EntornoGrid;
import com.mycompany.practica2modular.grid.VistaGrid;
import jade.core.Profile;
import jade.core.ProfileImpl;
import jade.core.Runtime;
import jade.wrapper.AgentContainer;
import jade.wrapper.StaleProxyException;
import java.util.Comparator;
import java.util.List;
import javax.swing.SwingUtilities;

/** Reutiliza el contenedor JADE y crea un agente nuevo para cada reto del visor. */
public final class SesionVisorGrid implements AgenteGrid.Observador {
    private final List<Long> retos;
    private final AgentContainer contenedor;
    private final VisorGrid visor;
    private int indice;
    private boolean ejecutando;
    private boolean cerrado;

    private SesionVisorGrid(List<Long> retos, int indice, AgentContainer contenedor) {
        this.retos = retos;
        this.indice = indice;
        this.contenedor = contenedor;
        visor = new VisorGrid(this::siguiente, this::cerrar);
    }

    public static void abrir(Long id) throws Exception {
        EntornoGrid entorno = new EntornoGrid();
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
            throw new IllegalArgumentException("No se encontró el reto Grid solicitado entre los retos compatibles.");
        }

        Runtime runtime = Runtime.instance();
        runtime.setCloseVM(true);
        Profile perfil = new ProfileImpl();
        perfil.setParameter(Profile.GUI, "false");
        var contenedor = runtime.createMainContainer(perfil);
        try {
            SwingUtilities.invokeAndWait(() -> {
                var sesion = new SesionVisorGrid(retos, indice, contenedor);
                sesion.visor.mostrar();
                sesion.iniciar();
            });
        } catch (Exception e) {
            contenedor.kill();
            throw e;
        }
    }

    private void iniciar() {
        long id = retos.get(indice);
        visor.iniciarReto(id, indice + 1, retos.size());
        ejecutando = true;
        try {
            contenedor.createNewAgent("grid-" + id, AgenteGrid.class.getName(), new Object[]{id, this}).start();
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
    public void terminado() {
        SwingUtilities.invokeLater(this::finalizarReto);
    }

    private void finalizarReto() {
        ejecutando = false;
        if (cerrado) {
            cerrarContenedor();
        } else {
            visor.habilitarSiguiente(indice + 1 < retos.size());
        }
    }

    private void siguiente() {
        if (!cerrado && !ejecutando && indice + 1 < retos.size()) {
            indice++;
            iniciar();
        }
    }

    private void cerrar() {
        cerrado = true;
        if (!ejecutando) {
            cerrarContenedor();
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
