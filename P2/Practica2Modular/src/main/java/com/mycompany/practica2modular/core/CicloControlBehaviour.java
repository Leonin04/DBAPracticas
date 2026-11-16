package com.mycompany.practica2modular.core;

import jade.core.behaviours.CyclicBehaviour;

/**
 * Comportamiento cíclico reutilizable que ejecuta un turno de Percepción-Decisión-Acción
 * delegando en AgenteBaseDBA y gestionando de forma centralizada cualquier excepción.
 */
public class CicloControlBehaviour extends CyclicBehaviour {

    private final AgenteBaseDBA agente;

    public CicloControlBehaviour(AgenteBaseDBA agente) {
        super(agente);
        this.agente = agente;
    }

    @Override
    public void action() {
        try {
            agente.ejecutarPasoControl();
        } catch (RuntimeException e) {
            agente.detenerPorError(e);
        }
    }
}
