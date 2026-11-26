package com.mycompany.practica2modular.termostato.modelo;

/**
 * Intervalo de temperatura [lower, upper] permitido en la cámara refrigerada.
 */
public record LimitesTermostato(double lower, double upper) {

    /** Indica si una temperatura se mantiene dentro del rango seguro [lower, upper]. */
    public boolean esSegura(double temperatura) {
        return temperatura >= lower && temperatura <= upper;
    }

    /** Comprueba que ambos extremos sean números finitos y estén bien ordenados. */
    public boolean esValido() {
        return Double.isFinite(lower) && Double.isFinite(upper) && lower < upper;
    }
}
