package com.mycompany.practica2modular.grid;

import com.mycompany.practica2modular.core.AgenteBaseDBA;
import com.mycompany.practica2modular.core.EntornoDBA;

/**
 * Agente JADE encargado de resolver los retos Grid 2D.
 * No conoce ningún detalle ni comando de la API: interactúa exclusivamente
 * con EntornoGrid, EstrategiaGrid y MapaGrid.
 */
public class AgenteGrid extends AgenteBaseDBA {

    private final EntornoGrid entorno = new EntornoGrid();
    private final EstrategiaGrid estrategia = new EstrategiaGrid();
    private final MapaGrid mapa = new MapaGrid();

    private Posicion objetivo;

    @Override
    protected EntornoDBA getEntorno() {
        return entorno;
    }

    @Override
    protected boolean inicializarEntorno() {
        // TODO: leer objetivo con entorno.leerObjetivo()
        throw new UnsupportedOperationException("Pendiente de implementar");
    }

    @Override
    protected void ejecutarPasoControl() {
        // TODO: leer posición, obstáculos y energía desde 'entorno'; registrar paso en 'mapa';
        // pedir dirección a 'estrategia' y ejecutarla con entorno.mover(direccion)
        throw new UnsupportedOperationException("Pendiente de implementar");
    }
}
