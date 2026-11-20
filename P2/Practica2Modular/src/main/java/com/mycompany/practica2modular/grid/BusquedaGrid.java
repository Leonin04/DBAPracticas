package com.mycompany.practica2modular.grid;

import java.util.ArrayDeque;
import java.util.LinkedHashMap;
import java.util.Map;

/** Búsqueda en anchura por celdas libres confirmadas. */
final class BusquedaGrid {
    record Ruta(int pasos, DireccionGrid primerPaso) {}

    private BusquedaGrid() {}

    static Map<Posicion, Ruta> desde(Posicion origen, MapaGrid mapa) {
        Map<Posicion, Ruta> rutas = new LinkedHashMap<>();
        var pendientes = new ArrayDeque<Posicion>();
        rutas.put(origen, new Ruta(0, null));
        pendientes.add(origen);

        while (!pendientes.isEmpty()) {
            Posicion actual = pendientes.remove();
            Ruta ruta = rutas.get(actual);
            for (DireccionGrid direccion : DireccionGrid.values()) {
                Posicion vecina = direccion.desde(actual);
                if (mapa.esLibre(vecina) && !rutas.containsKey(vecina)) {
                    DireccionGrid primerPaso = ruta.pasos() == 0 ? direccion : ruta.primerPaso();
                    rutas.put(vecina, new Ruta(ruta.pasos() + 1, primerPaso));
                    pendientes.add(vecina);
                }
            }
        }
        return rutas;
    }
}
