package com.mycompany.practica2modular.termostato.agente;

import com.mycompany.practica2modular.termostato.modelo.LimitesTermostato;

/**
 * Estrategia de decisión del termostato desacoplada del agente JADE y de los comandos del entorno.
 */
public class EstrategiaTermostato {

    private static final double FACTOR_MARGEN_SEGURIDAD = 0.2;

    /**
     * Calcula el margen de seguridad (20 % de la amplitud del intervalo permitido).
     */
    public static double calcularMargen(LimitesTermostato limites) {
        return (limites.upper() - limites.lower()) * FACTOR_MARGEN_SEGURIDAD;
    }

    /**
     * Decide si debe encenderse la refrigeración en función de la temperatura actual,
     * los límites de seguridad y la temperatura orientativa (target).
     */
    public boolean debeEnfriar(double temperatura, LimitesTermostato limites, double target) {
        if (!Double.isFinite(temperatura)) {
            throw new IllegalArgumentException("Temperatura inválida: " + temperatura);
        }

        double margen = calcularMargen(limites);
        boolean enfriar;

        if (temperatura >= limites.upper() - margen) {
            enfriar = true;
        } else if (temperatura <= limites.lower() + margen) {
            enfriar = false;
        } else {
            enfriar = temperatura > target;
        }

        return enfriar;
    }
}
