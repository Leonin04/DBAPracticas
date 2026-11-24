package com.mycompany.practica2modular.grid;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

/** Memoria de las celdas confirmadas por las percepciones de un run. */
public class MapaGrid {
    private final Map<Posicion, Integer> visitas = new HashMap<>();
    private final Set<Posicion> libres = new HashSet<>();
    private final Set<Posicion> obstaculos = new HashSet<>();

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

    public int getVisitas(Posicion posicion) {
        return visitas.getOrDefault(posicion, 0);
    }

    public boolean esObstaculo(Posicion posicion) {
        return obstaculos.contains(posicion);
    }

    public boolean esLibre(Posicion posicion) {
        return libres.contains(posicion);
    }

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

    VistaGrid vista(Posicion actual, Posicion objetivo, int movimientos, Integer energia,
            DireccionGrid siguiente, String modo, String estado) {
        return new VistaGrid(actual, objetivo, libres, obstaculos, visitas.keySet(),
                movimientos, energia, siguiente, modo, estado);
    }

    int celdasConocidas() {
        return libres.size() + obstaculos.size();
    }
}
