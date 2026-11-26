package com.mycompany.practica2modular.grid.agente;

import com.mycompany.practica2modular.api.ControlRun;
import com.mycompany.practica2modular.core.AgenteBaseDBA;
import com.mycompany.practica2modular.grid.entorno.EntornoGrid;
import com.mycompany.practica2modular.grid.modelo.DireccionGrid;
import com.mycompany.practica2modular.grid.modelo.Posicion;
import com.mycompany.practica2modular.grid.modelo.VistaGrid;
import jade.core.behaviours.Behaviour;
import java.util.Objects;
import java.util.function.Consumer;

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

    /** Lee la posición objetivo una sola vez al iniciar el run. */
    @Override
    protected boolean inicializarEntorno() {
        objetivo = entorno.leerObjetivo().orElse(null);
        publicar(null, "Leyendo sensores");
        return objetivo != null;
    }

    /** Crea el comportamiento cíclico que navega por el tablero hasta la meta. */
    @Override
    protected Behaviour crearComportamientoControl() {
        return new NavegacionGridBehaviour(this, entorno, estrategia, mapa, objetivo);
    }

    /** Actualiza la última posición y energía leídas para reflejarlas en el visor. */
    void actualizarPercepcionVisual(Posicion actual, Integer energia) {
        ultimaPosicion = actual;
        energiaVisual = energia;
    }

    /** Incrementa los pasos y actualiza posición y energía estimada tras aplicar un movimiento. */
    void registrarMovimientoVisual(Posicion nuevaPosicion) {
        movimientos++;
        ultimaPosicion = nuevaPosicion;
        if (energiaVisual != null) {
            energiaVisual--;
        }
    }

    /** Guarda el mensaje de error antes de delegar la parada segura en la clase base. */
    @Override
    public void detenerPorError(RuntimeException fallo) {
        error = fallo.getMessage();
        super.detenerPorError(fallo);
    }

    /** Publica el estado final del run y avisa al observador o cierra el contenedor JADE. */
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

    /** Envía una instantánea inmutable del mapa y estado actual al visor si está conectado. */
    void publicar(DireccionGrid direccion, String estado) {
        Observador observador = observador();
        if (observador != null) {
            observador.accept(mapa.vista(ultimaPosicion, objetivo, movimientos, energiaVisual,
                    direccion, estrategia.modoActual(), estado));
        }
    }

    /** Recupera el observador gráfico pasado opcionalmente como segundo argumento JADE. */
    private Observador observador() {
        Observador resultado = null;
        Object[] args = getArguments();
        if (args != null && args.length > 1 && args[1] instanceof Observador observador) {
            resultado = observador;
        }
        return resultado;
    }
}
