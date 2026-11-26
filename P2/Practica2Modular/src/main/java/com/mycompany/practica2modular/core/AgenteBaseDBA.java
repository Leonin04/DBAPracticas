package com.mycompany.practica2modular.core;

import jade.core.Agent;
import jade.core.behaviours.Behaviour;

/**
 * Clase base abstracta para cualquier agente JADE de la Práctica 2.
 * Gestiona únicamente el ciclo de vida JADE y delega toda la interacción
 * con DBA Lab en su EntornoDBA asociado.
 */
public abstract class AgenteBaseDBA extends Agent {

    /** Inicia el entorno y, si queda activo, registra el comportamiento cíclico de control. */
    @Override
    protected final void setup() {
        try {
            EntornoDBA entorno = getEntorno();
            Long challengeIdPreferido = extraerChallengeIdArgumento();

            if (entorno.iniciar(challengeIdPreferido) && inicializarEntorno() && entorno.isActivo()) {
                addBehaviour(crearComportamientoControl());
            } else {
                doDelete();
            }
        } catch (RuntimeException e) {
            detenerPorError(e);
        }
    }

    /** Cierra el contenedor JADE al finalizar la ejecución del agente. */
    @Override
    protected void takeDown() {
        try {
            getContainerController().kill();
        } catch (jade.wrapper.StaleProxyException e) {
            System.err.println("No se pudo cerrar el contenedor JADE: " + e.getMessage());
        }
    }

    /** Registra el error, consulta el diagnóstico del run en DBA Lab y detiene el agente. */
    public void detenerPorError(RuntimeException error) {
        System.err.println("[" + getLocalName() + "] Agente detenido por error: " + error.getMessage());
        error.printStackTrace(System.err);
        EntornoDBA entorno = getEntorno();
        if (entorno != null) {
            entorno.registrarDiagnosticoError();
        }
        doDelete();
    }

    /** Extrae el ID de reto opcional pasado como primer argumento al lanzar el agente. */
    private Long extraerChallengeIdArgumento() {
        Long challengeId = null;
        Object[] args = getArguments();

        if (args != null && args.length > 0 && args[0] != null) {
            String valor = args[0].toString().trim();
            if (!valor.isEmpty()) {
                challengeId = Long.parseLong(valor);
            }
        }

        return challengeId;
    }

    /** Devuelve el entorno específico asociado al agente. */
    protected abstract EntornoDBA getEntorno();

    /** Realiza las lecturas iniciales necesarias antes de arrancar el bucle de control. */
    protected abstract boolean inicializarEntorno();

    /** Crea el comportamiento JADE que ejecutará el ciclo Percepción-Decisión-Acción. */
    protected abstract Behaviour crearComportamientoControl();
}
