package com.mycompany.practica2modular.termostato.entorno;

import com.mycompany.practica2modular.api.RetoInfo;
import com.mycompany.practica2modular.core.EntornoDBA;
import com.mycompany.practica2modular.termostato.modelo.LimitesTermostato;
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

    /** Comprueba si un reto ofrece el tipo, sensores y acciones necesarios para el termostato. */
    public boolean esCompatible(RetoInfo reto) {
        return getTipoEntorno().equalsIgnoreCase(reto.environmentType())
                && reto.sensorCodes().containsAll(getSensoresRequeridos())
                && reto.actionCodes().containsAll(getAccionesRequeridas());
    }

    /** Consulta el intervalo de temperatura seguro [lower, upper] del reto. */
    public Optional<LimitesTermostato> leerLimites() {
        Optional<LimitesTermostato> resultado = Optional.empty();
        Optional<String> lectura = leerSensorActivo(SENSOR_LIMITES);

        if (lectura.isPresent()) {
            resultado = Optional.of(parser.parsearLimites(lectura.get()));
        }

        return resultado;
    }

    /** Consulta la temperatura objetivo orientativa del reto. */
    public Optional<Double> leerTarget() {
        Optional<Double> resultado = Optional.empty();
        Optional<String> lectura = leerSensorActivo(SENSOR_TARGET);

        if (lectura.isPresent()) {
            resultado = Optional.of(parser.parsearTarget(lectura.get()));
        }

        return resultado;
    }

    /** Consulta la temperatura actual de la cámara en grados Celsius. */
    public Optional<Double> leerTemperatura() {
        Optional<Double> resultado = Optional.empty();
        Optional<String> lectura = leerSensorActivo(SENSOR_TEMPERATURA);

        if (lectura.isPresent()) {
            resultado = Optional.of(parser.parsearTemperatura(lectura.get()));
        }

        return resultado;
    }

    /** Envía la orden de encender la refrigeración. */
    public boolean encenderRefrigeracion() {
        return enviarAccion(ACCION_ENCENDER);
    }

    /** Envía la orden de apagar la refrigeración. */
    public boolean apagarRefrigeracion() {
        return enviarAccion(ACCION_APAGAR);
    }
}
