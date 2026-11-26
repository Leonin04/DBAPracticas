package com.mycompany.practica2modular.termostato.modelo;

import java.util.List;

/** Instantánea del turno del termostato, apta para su lectura desde otro hilo. */
public record VistaTermostato(
        Double temperatura,
        Double objetivo,
        LimitesTermostato limites,
        Boolean enfriando,
        int pasos,
        List<Muestra> historial,
        String estado) {

    /** Lectura de temperatura y decisión tomada en un paso del reto. */
    public record Muestra(double temperatura, boolean enfriando) {
    }

    public VistaTermostato {
        historial = List.copyOf(historial);
    }
}
