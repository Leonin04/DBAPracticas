package grupo101.practica3.api;

/**
 * Representa el bloque común 'control' devuelto por DBA Lab en cada interacción.
 */
public record ControlRun(String runId, String status, String reasonCode, Integer remainingObjectives) {

    /** Constructor de compatibilidad cuando no se informa remainingObjectives. */
    public ControlRun(String runId, String status, String reasonCode) {
        this(runId, status, reasonCode, null);
    }

    /** Indica si el run sigue en ejecución. */
    public boolean isActivo() {
        return "ACTIVE".equalsIgnoreCase(status);
    }

    /** Indica si el run terminó con éxito. */
    public boolean isExito() {
        return "SUCCEEDED".equalsIgnoreCase(status);
    }

    /** Indica si el run terminó con fallo. */
    public boolean isFallido() {
        return "FAILED".equalsIgnoreCase(status);
    }

    /** Indica si el run ya ha llegado a un estado final. */
    public boolean isTerminal() {
        return !isActivo();
    }

    /** Comprueba si el motivo de control coincide con el código indicado. */
    public boolean tieneMotivo(String codigo) {
        return codigo != null && codigo.equalsIgnoreCase(reasonCode);
    }
}
