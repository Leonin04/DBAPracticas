package com.mycompany.practica2modular.grid;

import com.mycompany.practica2modular.core.AgenteBaseDBA;
import jade.core.behaviours.Behaviour;
import java.util.Objects;
import java.util.function.Consumer;
import com.mycompany.practica2modular.api.ControlRun;

/** Coordina el ciclo de percepción, decisión y acción de Grid. */
public class AgenteGrid extends AgenteBaseDBA {
    private final EntornoGrid entorno;
    private final EstrategiaGrid estrategia;
    private final MapaGrid mapa = new MapaGrid();
    private Posicion objetivo;
    private Posicion ultimaPosicion;
    private Integer energiaVisual;
    private int movimientos;
    private String error;

    /** Observador local que puede pasarse como segundo argumento JADE. */
    public interface Observador extends Consumer<VistaGrid> {
        void terminado();
    }

    public AgenteGrid() {
        this(new EntornoGrid(), new EstrategiaHibridaGrid());
    }

    AgenteGrid(EntornoGrid entorno, EstrategiaGrid estrategia) {
        this.entorno = Objects.requireNonNull(entorno);
        this.estrategia = Objects.requireNonNull(estrategia);
    }

    @Override
    protected EntornoGrid getEntorno() {
        return entorno;
    }

    @Override
    protected boolean inicializarEntorno() {
        objetivo = entorno.leerObjetivo().orElse(null);
        publicar(null, "Leyendo sensores");
        return objetivo != null;
    }

    @Override
    protected Behaviour crearComportamientoControl() {
        return new NavegacionGridBehaviour(this, entorno, estrategia, mapa, objetivo);
    }

    void actualizarPercepcionVisual(Posicion actual, Integer energia) {
        ultimaPosicion = actual;
        energiaVisual = energia;
    }

    void registrarMovimientoVisual(Posicion nuevaPosicion) {
        movimientos++;
        ultimaPosicion = nuevaPosicion;
        if (energiaVisual != null) {
            energiaVisual--;
        }
    }

    @Override
    public void detenerPorError(RuntimeException fallo) {
        error = fallo.getMessage();
        super.detenerPorError(fallo);
    }

    @Override
    protected void takeDown() {
        ControlRun control = entorno.ultimoControl();
        String estado;
        if (error != null) {
            estado = "Error · " + error;
        } else {
            estado = "Agente detenido";
        }
        if (control != null && control.isTerminal()) {
            estado = control.status() + " · " + control.reasonCode() + " · Run " + control.runId();
        }
        publicar(null, estado);
        Observador observador = observador();
        if (observador == null) {
            super.takeDown();
        } else {
            observador.terminado();
        }
    }

    void publicar(DireccionGrid direccion, String estado) {
        Observador observador = observador();
        if (observador != null) {
            observador.accept(mapa.vista(ultimaPosicion, objetivo, movimientos, energiaVisual,
                    direccion, estrategia.modoActual(), estado));
        }
    }

    private Observador observador() {
        Observador resultado = null;
        Object[] args = getArguments();
        if (args != null && args.length > 1 && args[1] instanceof Observador observador) {
            resultado = observador;
        }
        return resultado;
    }
}
