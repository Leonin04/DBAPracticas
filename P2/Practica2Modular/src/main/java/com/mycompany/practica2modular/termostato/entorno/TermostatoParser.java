package com.mycompany.practica2modular.termostato.entorno;

import com.google.gson.JsonObject;
import com.mycompany.practica2modular.api.DBALabParser;
import com.mycompany.practica2modular.termostato.modelo.LimitesTermostato;

/**
 * Parser específico para las percepciones del entorno THERMOSTAT.
 */
public class TermostatoParser {

    /**
     * Extrae la temperatura actual en grados Celsius de 'thermostat.temperature'.
     */
    public double parsearTemperatura(String json) {
        return DBALabParser.extraerObjetoValue(json).get("celsius").getAsDouble();
    }

    /**
     * Extrae los límites permitidos [lower, upper] de 'thermostat.limits'.
     */
    public LimitesTermostato parsearLimites(String json) {
        JsonObject valor = DBALabParser.extraerObjetoValue(json);
        return new LimitesTermostato(
                valor.get("lower").getAsDouble(),
                valor.get("upper").getAsDouble()
        );
    }

    /**
     * Extrae la temperatura orientativa (target) de 'thermostat.target'.
     */
    public double parsearTarget(String json) {
        return parsearTemperatura(json);
    }
}
