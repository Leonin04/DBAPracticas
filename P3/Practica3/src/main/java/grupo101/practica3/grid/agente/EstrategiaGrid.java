package grupo101.practica3.grid.agente;

import grupo101.practica3.grid.modelo.DireccionGrid;
import grupo101.practica3.grid.modelo.ObstaculosAdyacentes;
import grupo101.practica3.grid.modelo.Posicion;
import java.util.Optional;

/** Decide un movimiento a partir de la percepción y del mapa de este run. */
public interface EstrategiaGrid {

    /** Devuelve una descripción breve del modo de navegación activo (p. ej. avance, rodeo o BFS). */
    default String modoActual() {
        return "Navegación";
    }

    /** Reinicia el estado interno de rodeo/frontera/caché al cambiar hacia un nuevo objetivo. */
    default void reiniciarParaNuevoObjetivo() {
    }

    /** Elige el siguiente movimiento cardinal, o vacío si no existe ningún paso viable. */
    Optional<DireccionGrid> decidirMovimiento(Posicion actual, Posicion objetivo,
            ObstaculosAdyacentes adyacentes, MapaGrid mapa, int energiaRestante);
}
