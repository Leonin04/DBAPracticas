package com.mycompany.practica2modular.core;

import jade.core.Agent;

/**
 * Clase base abstracta para cualquier agente JADE de la Práctica 2.
 * Gestiona únicamente el ciclo de vida JADE y delega toda la interacción
 * con DBA Lab en su EntornoDBA asociado.
 */
public abstract class AgenteBaseDBA extends Agent {

    @Override
    protected final void setup() {
        try {
            EntornoDBA entorno = getEntorno();
            Long challengeIdPreferido = extraerChallengeIdArgumento();

            if (entorno.iniciar(challengeIdPreferido) && inicializarEntorno() && entorno.isActivo()) {
                addBehaviour(new CicloControlBehaviour(this));
            } else {
                doDelete();
            }
        } catch (RuntimeException e) {
            detenerPorError(e);
        }
    }

    @Override
    protected void takeDown() {
        try {
            getContainerController().kill();
        } catch (jade.wrapper.StaleProxyException e) {
            System.err.println("No se pudo cerrar el contenedor JADE: " + e.getMessage());
        }
    }

    public void ejecutarTurno() {
        ejecutarPasoControl();
        if (!getEntorno().isActivo()) {
            doDelete();
        }
    }

    public void detenerPorError(RuntimeException error) {
        System.err.println("[" + getLocalName() + "] Agente detenido por error: " + error.getMessage());
        error.printStackTrace(System.err);
        EntornoDBA entorno = getEntorno();
        if (entorno != null) {
            entorno.registrarDiagnosticoError();
        }
        doDelete();
    }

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

    protected abstract EntornoDBA getEntorno();

    protected abstract boolean inicializarEntorno();

    protected abstract void ejecutarPasoControl();
}
