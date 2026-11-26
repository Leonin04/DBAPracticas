package com.mycompany.practica2modular.termostato.agente;

import com.mycompany.practica2modular.api.ControlRun;
import com.mycompany.practica2modular.termostato.entorno.EntornoTermostato;
import com.mycompany.practica2modular.termostato.modelo.LimitesTermostato;
import jade.core.behaviours.CyclicBehaviour;
import java.util.Optional;

/**
 * Comportamiento cíclico de JADE que ejecuta directamente el ciclo
 * Percepción-Decisión-Acción del agente del Termostato.
 */
public class ControlTermostatoBehaviour extends CyclicBehaviour {

    private final AgenteTermostato agente;
    private final EntornoTermostato entorno;
    private final EstrategiaTermostato estrategia;
    private final LimitesTermostato limites;
    private final double target;

    public ControlTermostatoBehaviour(
            AgenteTermostato agente,
            EntornoTermostato entorno,
            EstrategiaTermostato estrategia,
            LimitesTermostato limites,
            double target) {
        super(agente);
        this.agente = agente;
        this.entorno = entorno;
        this.estrategia = estrategia;
        this.limites = limites;
        this.target = target;
    }

    /** Ejecuta un turno del ciclo: lee temperatura, decide refrigeración y envía la acción. */
    @Override
    public void action() {
        try {
            // 1. Comprobar si sigo vivo (run activo)
            if (!entorno.isActivo()) {
                agente.doDelete();
            } else {
                // 2. Percepción
                Optional<Double> lecturaTemp = entorno.leerTemperatura();

                if (lecturaTemp.isPresent()) {
                    // 3. Decisión
                    double temperatura = lecturaTemp.get();
                    boolean enfriar = estrategia.debeEnfriar(temperatura, limites, target);
                    agente.registrarDecisionVisual(temperatura, enfriar);

                    // 4. Acción
                    boolean activo;
                    if (enfriar) {
                        System.out.println("Temperatura: " + temperatura + " °C; acción: encender refrigeración");
                        activo = entorno.encenderRefrigeracion();
                    } else {
                        System.out.println("Temperatura: " + temperatura + " °C; acción: apagar refrigeración");
                        activo = entorno.apagarRefrigeracion();
                    }
                    ControlRun control = entorno.ultimoControl();
                    if (activo || (control != null && control.isExito())) {
                        agente.registrarPasoVisual();
                    }
                }
            }
        } catch (RuntimeException e) {
            agente.detenerPorError(e);
        }
    }
}
