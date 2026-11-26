package com.mycompany.practica2modular.api;

/**
 * Representa el bloque común 'control' devuelto por DBA Lab en cada interacción.
 */
public record ControlRun(String runId, String status, String reasonCode) {

    /** Indica si el run sigue en ejecución. */
    public boolean isActivo() {
        return "ACTIVE".equalsIgnoreCase(status);
    }

    /** Indica si el run terminó con éxito. */
    public boolean isExito() {
        return "SUCCEEDED".equalsIgnoreCase(status);
    }

    /** Indica si el run ya ha llegado a un estado final. */
    public boolean isTerminal() {
        return !isActivo();
    }
}
