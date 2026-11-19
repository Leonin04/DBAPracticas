package com.mycompany.practica2modular.grid;

/**
 * Estrategia de navegación del agente Grid 2D desacoplada de JADE y de los comandos de la API.
 */
public class EstrategiaGrid {

    public DireccionGrid decidirMovimiento(
            Posicion actual,
            Posicion objetivo,
            ObstaculosAdyacentes adyacente,
            MapaGrid mapa) {
        // TODO: implementar evaluación de direcciones libres por (visitas, distancia Manhattan)
        throw new UnsupportedOperationException("Pendiente de implementar");
    }

    private boolean esMejorCandidato(int visitasCand, int distCand, int mejoresVisitas, int mejorDist) {
        // TODO: comparar primero visitas y, en empate, distancia
        throw new UnsupportedOperationException("Pendiente de implementar");
    }
}
