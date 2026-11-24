package com.mycompany.practica2modular.grid;

import java.util.ArrayDeque;
import java.util.LinkedHashMap;
import java.util.Map;

/** Búsqueda en anchura por celdas libres confirmadas. */
final class BusquedaGrid {
    private BusquedaGrid() {}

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
