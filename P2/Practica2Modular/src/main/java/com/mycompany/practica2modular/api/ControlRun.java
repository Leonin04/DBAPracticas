package com.mycompany.practica2modular.api;

/**
 * Representa el bloque común 'control' devuelto por DBA Lab en cada interacción.
 */
public record ControlRun(String runId, String status, String reasonCode) {

    public boolean isActivo() {
        return "ACTIVE".equalsIgnoreCase(status);
    }

    public boolean isExito() {
        return "SUCCEEDED".equalsIgnoreCase(status);
    }

    public boolean isTerminal() {
        return !isActivo();
    }
}
