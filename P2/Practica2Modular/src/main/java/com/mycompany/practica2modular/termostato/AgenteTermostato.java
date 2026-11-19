package com.mycompany.practica2modular.termostato;

import com.mycompany.practica2modular.core.AgenteBaseDBA;
import com.mycompany.practica2modular.core.EntornoDBA;
import java.util.Optional;

/**
 * Agente JADE encargado de resolver el reto del Termostato.
 * No conoce ningún detalle ni comando de la API: interactúa exclusivamente
 * con EntornoTermostato y EstrategiaTermostato.
 */
public class AgenteTermostato extends AgenteBaseDBA {

    private final EntornoTermostato entorno = new EntornoTermostato();
    private final EstrategiaTermostato estrategia = new EstrategiaTermostato();

    private LimitesTermostato limites;
    private double target;

    @Override
    protected EntornoDBA getEntorno() {
        return entorno;
    }

    @Override
    protected boolean inicializarEntorno() {
        boolean inicializado = false;
        Optional<LimitesTermostato> lecturaLimites = entorno.leerLimites();

        if (lecturaLimites.isPresent()) {
            limites = lecturaLimites.get();
            System.out.println("Límites del termostato: " + limites);

            Optional<Double> lecturaTarget = entorno.leerTarget();
            if (lecturaTarget.isPresent()) {
                target = lecturaTarget.get();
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
        Optional<Double> lecturaTemp = entorno.leerTemperatura();

        if (lecturaTemp.isPresent()) {
            double temperatura = lecturaTemp.get();
            boolean enfriar = estrategia.debeEnfriar(temperatura, limites, target);

            if (enfriar) {
                System.out.println("Temperatura: " + temperatura + " °C; acción: encender refrigeración");
                entorno.encenderRefrigeracion();
            } else {
                System.out.println("Temperatura: " + temperatura + " °C; acción: apagar refrigeración");
                entorno.apagarRefrigeracion();
            }
        }
    }
}
