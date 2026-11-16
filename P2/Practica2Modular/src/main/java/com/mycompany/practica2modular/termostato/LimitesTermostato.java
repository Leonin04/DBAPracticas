package com.mycompany.practica2modular.termostato;

/**
 * Intervalo de temperatura [lower, upper] permitido en la cámara refrigerada.
 */
public record LimitesTermostato(double lower, double upper) {

    public boolean esSegura(double temperatura) {
        return temperatura >= lower && temperatura <= upper;
    }

    public boolean esValido() {
        return Double.isFinite(lower) && Double.isFinite(upper) && lower < upper;
    }
}
