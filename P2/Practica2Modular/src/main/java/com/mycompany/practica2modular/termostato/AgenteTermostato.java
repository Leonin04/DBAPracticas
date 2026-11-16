package com.mycompany.practica2modular.termostato;

import com.mycompany.practica2modular.core.AgenteBaseDBA;
import java.util.List;
import java.util.Optional;

/**
 * Agente JADE encargado de resolver el reto del Termostato.
 * Hereda el ciclo de vida y la comunicación de AgenteBaseDBA y delega
 * el parseo y la toma de decisiones en TermostatoParser y EstrategiaTermostato.
 */
public class AgenteTermostato extends AgenteBaseDBA {

    public static final String TIPO_ENTORNO = "THERMOSTAT";
    public static final String SENSOR_TEMPERATURA = "thermostat.temperature";
    public static final String SENSOR_LIMITES = "thermostat.limits";
    public static final String SENSOR_TARGET = "thermostat.target";

    private final TermostatoParser parser = new TermostatoParser();
    private final EstrategiaTermostato estrategia = new EstrategiaTermostato();

    private LimitesTermostato limites;
    private double target;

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
        return List.of(EstrategiaTermostato.ACCION_ENCENDER, EstrategiaTermostato.ACCION_APAGAR);
    }

    @Override
    protected boolean inicializarEntorno() {
        boolean inicializado = false;
        Optional<String> lecturaLimites = leerSensorActivo(SENSOR_LIMITES);

        if (lecturaLimites.isPresent()) {
            limites = parser.parsearLimites(lecturaLimites.get());
            System.out.println("Límites del termostato: " + limites);

            Optional<String> lecturaTarget = leerSensorActivo(SENSOR_TARGET);
            if (lecturaTarget.isPresent()) {
                target = parser.parsearTarget(lecturaTarget.get());
                System.out.println("Target: " + target);

                if (!limites.esValido() || !Double.isFinite(target)) {
                    throw new IllegalArgumentException("Límites o temperatura orientativa inválidos");
                }
                inicializado = true;
            }
        }

        return inicializado;
    }

    @Override
    protected void ejecutarPasoControl() {
        Optional<String> lecturaTemp = leerSensorActivo(SENSOR_TEMPERATURA);

        if (lecturaTemp.isPresent()) {
            double temperatura = parser.parsearTemperatura(lecturaTemp.get());
            String accion = estrategia.decidirAccion(temperatura, limites, target);

            System.out.println("Temperatura: " + temperatura + " °C; acción: " + accion);
            enviarAccion(accion);
        }
    }
}
