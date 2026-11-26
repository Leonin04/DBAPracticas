package com.mycompany.practica2modular.grid.agente;

import com.mycompany.practica2modular.grid.modelo.DireccionGrid;
import com.mycompany.practica2modular.grid.modelo.Posicion;
import java.util.ArrayDeque;
import java.util.LinkedHashMap;
import java.util.Map;

/** Búsqueda en anchura por celdas libres confirmadas. */
final class BusquedaGrid {
    private BusquedaGrid() {}

    /** Calcula mediante BFS el camino mínimo y el primer paso hacia cada celda libre alcanzable. */
    static Map<Posicion, RutaGrid> calcularRutasBFS(Posicion origen, MapaGrid mapa) {
        Map<Posicion, RutaGrid> rutas = new LinkedHashMap<>();
        var pendientes = new ArrayDeque<Posicion>();
        rutas.put(origen, new RutaGrid(0, null));
        pendientes.add(origen);

        while (!pendientes.isEmpty()) {
            Posicion actual = pendientes.remove();
            RutaGrid ruta = rutas.get(actual);
            for (DireccionGrid direccion : DireccionGrid.values()) {
                Posicion vecina = direccion.desde(actual);
                if (mapa.esLibre(vecina) && !rutas.containsKey(vecina)) {
                    DireccionGrid primerPaso;
                    if (ruta.pasos() == 0) {
                        primerPaso = direccion;
                    } else {
                        primerPaso = ruta.primerPaso();
                    }
                    rutas.put(vecina, new RutaGrid(ruta.pasos() + 1, primerPaso));
                    pendientes.add(vecina);
                }
            }
        }
        return rutas;
    }
}
