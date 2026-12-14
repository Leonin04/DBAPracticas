package grupo101.practica3.grid.agente;

import grupo101.practica3.grid.modelo.DireccionGrid;
import grupo101.practica3.grid.modelo.Posicion;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;

/** Búsqueda en anchura por celdas libres confirmadas, con reconstrucción de caminos. */
final class BusquedaGrid {

    /** Resultado completo de un BFS: distancias/primer paso y mapa de predecesores. */
    record ResultadoBFS(Map<Posicion, RutaGrid> rutas, Map<Posicion, Posicion> padres) {
    }

    private BusquedaGrid() {
    }

    /** Ejecuta BFS completo desde {@code origen} guardando rutas y predecesores para reconstrucción. */
    static ResultadoBFS explorarBFS(Posicion origen, MapaGrid mapa) {
        return explorarBFS(origen, mapa, Integer.MAX_VALUE);
    }

    /**
     * Ejecuta BFS desde {@code origen} acotado a {@code maxPasos}, guardando rutas y
     * predecesores para reconstrucción.
     */
    static ResultadoBFS explorarBFS(Posicion origen, MapaGrid mapa, int maxPasos) {
        Map<Posicion, RutaGrid> rutas = new HashMap<>();
        Map<Posicion, Posicion> padres = new HashMap<>();
        var pendientes = new ArrayDeque<Posicion>();
        rutas.put(origen, new RutaGrid(0, null));
        padres.put(origen, null);
        pendientes.add(origen);

        while (!pendientes.isEmpty()) {
            Posicion actual = pendientes.remove();
            RutaGrid ruta = rutas.get(actual);
            if (ruta.pasos() < maxPasos) {
                for (DireccionGrid direccion : DireccionGrid.values()) {
                    Posicion vecina = direccion.desde(actual);
                    if (mapa.esLibre(vecina) && !rutas.containsKey(vecina)) {
                        DireccionGrid primerPaso = ruta.pasos() == 0 ? direccion : ruta.primerPaso();
                        rutas.put(vecina, new RutaGrid(ruta.pasos() + 1, primerPaso));
                        padres.put(vecina, actual);
                        pendientes.add(vecina);
                    }
                }
            }
        }

        return new ResultadoBFS(rutas, padres);
    }

    /** Calcula mediante BFS el camino mínimo y el primer paso hacia cada celda libre alcanzable. */
    static Map<Posicion, RutaGrid> calcularRutasBFS(Posicion origen, MapaGrid mapa) {
        return explorarBFS(origen, mapa).rutas();
    }

    /**
     * Calcula mediante BFS con parada temprana la secuencia completa de pasos desde
     * {@code origen} hasta {@code destino} usando únicamente celdas libres confirmadas.
     */
    static Optional<Deque<DireccionGrid>> calcularCaminoBFS(Posicion origen, Posicion destino, MapaGrid mapa) {
        Optional<Deque<DireccionGrid>> resultado = Optional.empty();

        if (origen != null && destino != null) {
            if (origen.equals(destino)) {
                resultado = Optional.of(new ArrayDeque<>());
            } else if (mapa.esLibre(origen) && mapa.esLibre(destino)) {
                Map<Posicion, Posicion> padres = new HashMap<>();
                var pendientes = new ArrayDeque<Posicion>();
                boolean encontrado = false;
                padres.put(origen, null);
                pendientes.add(origen);

                while (!pendientes.isEmpty() && !encontrado) {
                    Posicion actual = pendientes.remove();
                    DireccionGrid[] direcciones = DireccionGrid.values();
                    int i = 0;
                    while (i < direcciones.length && !encontrado) {
                        Posicion vecina = direcciones[i].desde(actual);
                        if (mapa.esLibre(vecina) && !padres.containsKey(vecina)) {
                            padres.put(vecina, actual);
                            if (vecina.equals(destino)) {
                                encontrado = true;
                            } else {
                                pendientes.add(vecina);
                            }
                        }
                        i++;
                    }
                }

                if (encontrado) {
                    resultado = Optional.of(reconstruirCamino(origen, destino, padres));
                }
            }
        }

        return resultado;
    }

    /** Reconstruye la cola ordenada de pasos desde {@code origen} hasta {@code destino}. */
    static Deque<DireccionGrid> reconstruirCamino(Posicion origen, Posicion destino, Map<Posicion, Posicion> padres) {
        Deque<DireccionGrid> camino = new ArrayDeque<>();
        Posicion actual = destino;

        while (actual != null && !actual.equals(origen)) {
            Posicion padre = padres.get(actual);
            if (padre == null) {
                throw new IllegalStateException("No existe predecesor en BFS para " + actual);
            }
            camino.addFirst(direccionEntre(padre, actual));
            actual = padre;
        }

        return camino;
    }

    /** Devuelve la dirección cardinal unitaria entre dos celdas adyacentes. */
    private static DireccionGrid direccionEntre(Posicion desde, Posicion hasta) {
        DireccionGrid resultado = null;
        DireccionGrid[] direcciones = DireccionGrid.values();
        int i = 0;

        while (i < direcciones.length && resultado == null) {
            if (direcciones[i].desde(desde).equals(hasta)) {
                resultado = direcciones[i];
            }
            i++;
        }

        if (resultado == null) {
            throw new IllegalStateException("Las posiciones no son adyacentes: " + desde + " -> " + hasta);
        }

        return resultado;
    }
}
