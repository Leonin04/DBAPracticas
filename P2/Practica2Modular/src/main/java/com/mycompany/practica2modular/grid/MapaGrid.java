/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package com.mycompany.practica2modular.grid;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;


/**
 *
 * @author david
 */
public class MapaGrid {
    private final Map<Posicion, Integer> visitas = new HashMap<>();
    private final Set<Posicion> obstaculos = new HashSet<>();

    public void registrarPaso(Posicion actual, ObstaculosAdyacentes adyacentes) {
        visitas.put(actual, getVisitas(actual) + 1);

        if (adyacentes.north()) {
            obstaculos.add(new Posicion(actual.x(), actual.y() - 1));
        }
        if (adyacentes.east()) {
            obstaculos.add(new Posicion(actual.x() + 1, actual.y()));
        }
        if (adyacentes.south()) {
            obstaculos.add(new Posicion(actual.x(), actual.y() + 1));
        }
        if (adyacentes.west()) {
            obstaculos.add(new Posicion(actual.x() - 1, actual.y()));
        }
    }

    public int getVisitas(Posicion posicion) {
        return visitas.getOrDefault(posicion, 0);
    }

    public boolean esObstaculo(Posicion posicion) {
        return obstaculos.contains(posicion);
    }
}
