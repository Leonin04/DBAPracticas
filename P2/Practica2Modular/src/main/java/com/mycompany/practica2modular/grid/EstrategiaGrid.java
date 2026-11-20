package com.mycompany.practica2modular.grid;

import java.util.Optional;

/** Decide un movimiento a partir de la percepción y del mapa de este run. */
public interface EstrategiaGrid {
    default String modoActual() {
        return "Navegación";
    }

    Optional<DireccionGrid> decidirMovimiento(Posicion actual, Posicion objetivo,
            ObstaculosAdyacentes adyacentes, MapaGrid mapa, int energiaRestante);
}
