package com.mycompany.practica2modular.termostato;

import com.mycompany.practica2modular.api.RetoInfo;
import com.mycompany.practica2modular.core.EntornoDBA;
import java.util.List;
import java.util.Optional;

/**
 * Representa el entorno del Termostato frente a DBA Lab.
 * Encapsula todos los identificadores de sensores, acciones y el parseo de respuestas
 * para que AgenteTermostato desconozca por completo los comandos de la API.
 */
public class EntornoTermostato extends EntornoDBA {

    private static final String TIPO_ENTORNO = "THERMOSTAT";
    private static final String SENSOR_TEMPERATURA = "thermostat.temperature";
    private static final String SENSOR_LIMITES = "thermostat.limits";
    private static final String SENSOR_TARGET = "thermostat.target";
    private static final String ACCION_ENCENDER = "thermostat.refrigeration.on";
    private static final String ACCION_APAGAR = "thermostat.refrigeration.off";

    private final TermostatoParser parser = new TermostatoParser();

    @Override
    protected String getTipoEntorno() {
        return TIPO_ENTORNO;
    }

    @Override
    protected List<String> getSensoresRequeridos() {
        return List.of(SENSOR_TEMPERATURA, SENSOR_LIMITES, SENSOR_TARGET);
    }

    @Override
    protected List<String> getAccionesRequeridas() {
        return List.of(ACCION_ENCENDER, ACCION_APAGAR);
    }

    public boolean esCompatible(RetoInfo reto) {
        return getTipoEntorno().equalsIgnoreCase(reto.environmentType())
                && reto.sensorCodes().containsAll(getSensoresRequeridos())
                && reto.actionCodes().containsAll(getAccionesRequeridas());
    }

    public Optional<LimitesTermostato> leerLimites() {
        Optional<LimitesTermostato> resultado = Optional.empty();
        Optional<String> lectura = leerSensorActivo(SENSOR_LIMITES);

        if (lectura.isPresent()) {
            resultado = Optional.of(parser.parsearLimites(lectura.get()));
        }

        return resultado;
    }

    public Optional<Double> leerTarget() {
        Optional<Double> resultado = Optional.empty();
        Optional<String> lectura = leerSensorActivo(SENSOR_TARGET);

        if (lectura.isPresent()) {
            resultado = Optional.of(parser.parsearTarget(lectura.get()));
        }

        return resultado;
    }

    public Optional<Double> leerTemperatura() {
        Optional<Double> resultado = Optional.empty();
        Optional<String> lectura = leerSensorActivo(SENSOR_TEMPERATURA);

        if (lectura.isPresent()) {
            resultado = Optional.of(parser.parsearTemperatura(lectura.get()));
        }

        return resultado;
    }

    public boolean encenderRefrigeracion() {
        return enviarAccion(ACCION_ENCENDER);
    }

    public boolean apagarRefrigeracion() {
        return enviarAccion(ACCION_APAGAR);
    }
}
