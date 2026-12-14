package grupo101.practica3.grid.agente;

import grupo101.practica3.grid.modelo.DireccionGrid;
import grupo101.practica3.grid.modelo.ObstaculosAdyacentes;
import grupo101.practica3.grid.modelo.Posicion;
import grupo101.practica3.grid.modelo.TipoObjetivo;
import grupo101.practica3.grid.modelo.VistaGrid;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

/** Memoria de las celdas confirmadas por las percepciones de un run. */
public class MapaGrid {

    private final Map<Posicion, Integer> visitas = new HashMap<>();
    private final Set<Posicion> libres = new HashSet<>();
    private final Set<Posicion> obstaculos = new HashSet<>();

    /** Registra una visita en la celda actual y marca sus 4 vecinas como libres u obstáculos. */
    public void registrarPaso(Posicion actual, ObstaculosAdyacentes adyacentes) {
        visitas.merge(actual, 1, Integer::sum);
        libres.add(actual);
        for (DireccionGrid direccion : DireccionGrid.values()) {
            Posicion vecina = direccion.desde(actual);
            if (adyacentes.bloquea(direccion)) {
                obstaculos.add(vecina);
            } else {
                libres.add(vecina);
            }
        }
    }

    /** Devuelve cuántas veces ha pasado el agente por la posición indicada. */
    public int getVisitas(Posicion posicion) {
        return visitas.getOrDefault(posicion, 0);
    }

    /** Indica si la posición está confirmada como obstáculo. */
    public boolean esObstaculo(Posicion posicion) {
        return obstaculos.contains(posicion);
    }

    /** Indica si la posición está confirmada como transitable. */
    public boolean esLibre(Posicion posicion) {
        return libres.contains(posicion);
    }

    /** Indica si una celda libre linda con al menos una celda aún desconocida. */
    public boolean esFrontera(Posicion posicion) {
        boolean frontera = false;
        if (esLibre(posicion)) {
            DireccionGrid[] direcciones = DireccionGrid.values();
            int i = 0;
            while (i < direcciones.length && !frontera) {
                Posicion vecina = direcciones[i].desde(posicion);
                if (!esLibre(vecina) && !esObstaculo(vecina)) {
                    frontera = true;
                }
                i++;
            }
        }
        return frontera;
    }

    /**
     * Reconstruye los obstáculos adyacentes desde el mapa si las cuatro celdas vecinas
     * ya están confirmadas como libres u obstáculos (evita consultar bumpers repetidamente).
     */
    public Optional<ObstaculosAdyacentes> leerObstaculosConocidos(Posicion posicion) {
        Optional<ObstaculosAdyacentes> resultado = Optional.empty();
        if (posicion != null) {
            boolean todasConocidas = true;
            DireccionGrid[] direcciones = DireccionGrid.values();
            int i = 0;
            while (i < direcciones.length && todasConocidas) {
                Posicion vecina = direcciones[i].desde(posicion);
                todasConocidas = esLibre(vecina) || esObstaculo(vecina);
                i++;
            }
            if (todasConocidas) {
                resultado = Optional.of(new ObstaculosAdyacentes(
                        esObstaculo(DireccionGrid.NORTE.desde(posicion)),
                        esObstaculo(DireccionGrid.ESTE.desde(posicion)),
                        esObstaculo(DireccionGrid.SUR.desde(posicion)),
                        esObstaculo(DireccionGrid.OESTE.desde(posicion))
                ));
            }
        }
        return resultado;
    }

    /** Construye una instantánea simple del mapa para compatibilidad con vistas básicas. */
    public VistaGrid vista(Posicion actual, Posicion objetivo, int movimientos, Integer energia,
            DireccionGrid siguiente, String modo, String estado) {
        return new VistaGrid(actual, objetivo, libres, obstaculos, visitas.keySet(),
                movimientos, energia, siguiente, modo, estado);
    }

    /** Construye una instantánea completa del mapa y progreso de rescate para la UI de P3. */
    public VistaGrid vista(Posicion actual, Posicion objetivo, TipoObjetivo tipoObjetivo,
            Integer idObjetivo, List<Posicion> renosRecogidos, int movimientos, Integer energia,
            DireccionGrid siguiente, String modo, String fase, String runId, String estado) {
        return new VistaGrid(actual, objetivo, tipoObjetivo, idObjetivo, renosRecogidos,
                libres, obstaculos, visitas.keySet(), movimientos, energia, siguiente, modo,
                fase, runId, estado);
    }

    /** Devuelve el número total de celdas descubiertas (libres más obstáculos). */
    public int celdasConocidas() {
        return libres.size() + obstaculos.size();
    }
}
