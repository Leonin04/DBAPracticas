package com.mycompany.practica2modular.grid.agente;

import com.mycompany.practica2modular.grid.modelo.DireccionGrid;
import com.mycompany.practica2modular.grid.modelo.ObstaculosAdyacentes;
import com.mycompany.practica2modular.grid.modelo.Posicion;
import java.util.Optional;

/** Decide un movimiento a partir de la percepción y del mapa de este run. */
public interface EstrategiaGrid {
    /** Devuelve una descripción breve del modo de navegación activo (p. ej. avance, rodeo o BFS). */
    default String modoActual() {
        return "Navegación";
    }

    /** Elige el siguiente movimiento cardinal, o vacío si no existe ningún paso viable. */
    Optional<DireccionGrid> decidirMovimiento(Posicion actual, Posicion objetivo,
            ObstaculosAdyacentes adyacentes, MapaGrid mapa, int energiaRestante);
}
