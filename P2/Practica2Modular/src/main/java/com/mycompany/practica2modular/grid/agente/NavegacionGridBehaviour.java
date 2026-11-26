package com.mycompany.practica2modular.grid.agente;

import com.mycompany.practica2modular.api.ControlRun;
import com.mycompany.practica2modular.grid.entorno.EntornoGrid;
import com.mycompany.practica2modular.grid.modelo.DireccionGrid;
import com.mycompany.practica2modular.grid.modelo.Energia;
import com.mycompany.practica2modular.grid.modelo.ObstaculosAdyacentes;
import com.mycompany.practica2modular.grid.modelo.Posicion;
import jade.core.behaviours.CyclicBehaviour;

/**
 * Comportamiento cíclico de JADE que ejecuta directamente el ciclo
 * Percepción-Decisión-Acción del agente Grid 2D.
 */
public class NavegacionGridBehaviour extends CyclicBehaviour {

    private final AgenteGrid agente;
    private final EntornoGrid entorno;
    private final EstrategiaGrid estrategia;
    private final MapaGrid mapa;
    private final Posicion objetivo;

    public NavegacionGridBehaviour(
            AgenteGrid agente,
            EntornoGrid entorno,
            EstrategiaGrid estrategia,
            MapaGrid mapa,
            Posicion objetivo) {
        super(agente);
        this.agente = agente;
        this.entorno = entorno;
        this.estrategia = estrategia;
        this.mapa = mapa;
        this.objetivo = objetivo;
    }

    /** Ejecuta un turno del ciclo: lee sensores, actualiza el mapa, decide dirección y se mueve. */
    @Override
    public void action() {
        try {
            // 1. Comprobar si sigo vivo (run activo)
            if (!entorno.isActivo()) {
                agente.doDelete();
            } else {
                // 2. Percepción
                var posicion = entorno.leerPosicion();
                if (posicion.isPresent()) {
                    var adyacentes = entorno.leerObstaculos();
                    if (adyacentes.isPresent()) {
                        var energia = entorno.leerEnergia();
                        if (energia.isPresent()) {
                            Posicion actual = posicion.get();
                            ObstaculosAdyacentes sensores = adyacentes.get();
                            Energia lectura = energia.get();
                            int restante;
                            Integer energiaVisual;
                            if (entorno.esEnergiaFinita(lectura)) {
                                restante = lectura.remaining();
                                energiaVisual = restante;
                            } else {
                                restante = Integer.MAX_VALUE;
                                energiaVisual = null;
                            }
                            mapa.registrarPaso(actual, sensores);
                            agente.actualizarPercepcionVisual(actual, energiaVisual);

                            // 3. Decisión
                            var decision = estrategia.decidirMovimiento(actual, objetivo, sensores, mapa, restante);
                            agente.publicar(decision.orElse(null), "En curso");

                            // 4. Acción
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
                                    agente.registrarMovimientoVisual(direccion.desde(actual));
                                }
                            }
                        }
                    }
                }
            }
        } catch (RuntimeException e) {
            agente.detenerPorError(e);
        }
    }
}
