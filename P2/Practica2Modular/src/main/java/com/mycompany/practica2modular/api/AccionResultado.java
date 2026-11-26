package com.mycompany.practica2modular.api;

/**
 * Resultado devuelto por DBA Lab tras solicitar la ejecución de una acción.
 */
public record AccionResultado(String actionStatus, String reasonCode, ControlRun control) {

    /** Indica si el servidor aceptó y aplicó la acción enviada. */
    public boolean isAplicada() {
        return "APPLIED".equalsIgnoreCase(actionStatus);
    }
}
