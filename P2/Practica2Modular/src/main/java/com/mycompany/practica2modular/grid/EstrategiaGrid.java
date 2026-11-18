package com.mycompany.practica2modular.grid;

/**
 * Estrategia de navegación del agente Grid 2D desacoplada de JADE y de HTTP.
 */
public class EstrategiaGrid {

    public static final String ACCION_NORTE = "grid.move.north";
    public static final String ACCION_ESTE = "grid.move.east";
    public static final String ACCION_SUR = "grid.move.south";
    public static final String ACCION_OESTE = "grid.move.west";

    public String decidirAccion(Posicion actual, Posicion objetivo, ObstaculosAdyacentes adyacente, MapaGrid mapa) {
        // TODO: implementar evaluación de direcciones libres por (visitas, distancia Manhattan)
        throw new UnsupportedOperationException("Pendiente de implementar");
    }

    private boolean esMejorCandidato(int visitasCand, int distCand, int mejoresVisitas, int mejorDist) {
        // TODO: comparar primero visitas y, en empate, distancia
        throw new UnsupportedOperationException("Pendiente de implementar");
    }
}
