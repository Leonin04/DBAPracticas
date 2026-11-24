package com.mycompany.practica2modular.grid;

import com.mycompany.practica2modular.core.AgenteBaseDBA;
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
    protected void ejecutarPasoControl() {
        var posicion = entorno.leerPosicion();
        if (posicion.isPresent()) {
            var adyacentes = entorno.leerObstaculos();
            if (adyacentes.isPresent()) {
                var energia = entorno.leerEnergia();
                if (energia.isPresent()) {
                    Posicion actual = posicion.get();
                    ObstaculosAdyacentes sensores = adyacentes.get();
                    Energia lectura = energia.get();
                    int restante = "FINITE".equalsIgnoreCase(lectura.mode()) ? lectura.remaining() : Integer.MAX_VALUE;
                    mapa.registrarPaso(actual, sensores);
                    ultimaPosicion = actual;
                    energiaVisual = restante == Integer.MAX_VALUE ? null : restante;

                    var decision = estrategia.decidirMovimiento(actual, objetivo, sensores, mapa, restante);
                    publicar(decision.orElse(null), "En curso");
                    if (decision.isEmpty()) {
                        System.out.println("Grid se detiene sin un movimiento viable con la información y energía disponibles.");
                        entorno.cerrar();
                    } else {
                        DireccionGrid direccion = decision.get();
                        if (sensores.bloquea(direccion)) {
                            throw new IllegalStateException("La estrategia eligió un movimiento bloqueado: " + direccion);
                        }
                        boolean activo = entorno.mover(direccion);
                        ControlRun control = entorno.ultimoControl();
                        if (activo || (control != null && control.isExito())) {
                            movimientos++;
                            ultimaPosicion = direccion.desde(actual);
                            if (energiaVisual != null) {
                                energiaVisual--;
                            }
                        }
                    }
                }
            }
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
        String estado = error != null ? "Error · " + error : "Agente detenido";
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

    private void publicar(DireccionGrid direccion, String estado) {
        Observador observador = observador();
        if (observador != null) {
            observador.accept(mapa.vista(ultimaPosicion, objetivo, movimientos, energiaVisual,
                    direccion, estrategia.modoActual(), estado));
        }
    }

    private Observador observador() {
        Object[] args = getArguments();
        return args != null && args.length > 1 && args[1] instanceof Observador observador
                ? observador : null;
    }
}
