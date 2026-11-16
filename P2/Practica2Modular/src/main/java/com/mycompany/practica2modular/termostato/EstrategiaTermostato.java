package com.mycompany.practica2modular.termostato;

/**
 * Estrategia de decisión del termostato desacoplada del agente JADE y de las llamadas HTTP.
 */
public class EstrategiaTermostato {

    public static final String ACCION_ENCENDER = "thermostat.refrigeration.on";
    public static final String ACCION_APAGAR = "thermostat.refrigeration.off";

    private static final double FACTOR_MARGEN_SEGURIDAD = 0.2;

    /**
     * Decide si encender o apagar la refrigeración en función de la temperatura actual,
     * los límites de seguridad y la temperatura orientativa (target).
     */
    public String decidirAccion(double temperatura, LimitesTermostato limites, double target) {
        if (!Double.isFinite(temperatura)) {
            throw new IllegalArgumentException("Temperatura inválida: " + temperatura);
        }

        double margen = (limites.upper() - limites.lower()) * FACTOR_MARGEN_SEGURIDAD;
        boolean enfriar;

        if (temperatura >= limites.upper() - margen) {
            enfriar = true;
        } else if (temperatura <= limites.lower() + margen) {
            enfriar = false;
        } else {
            enfriar = temperatura > target;
        }

        String accion;
        if (enfriar) {
            accion = ACCION_ENCENDER;
        } else {
            accion = ACCION_APAGAR;
        }

        return accion;
    }
}
