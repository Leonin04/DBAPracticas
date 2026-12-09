package grupo101.practica3.api;

import java.util.List;

/**
 * Información descriptiva de un participante (rol) dentro de un reto de DBA Lab.
 */
public record ParticipanteInfo(
        String roleCode,
        String agentTypeId,
        String agentTypeCode,
        boolean isDefault,
        List<String> sensorCodes,
        List<String> actionCodes) {

    public ParticipanteInfo {
        if (sensorCodes == null) {
            sensorCodes = List.of();
        } else {
            sensorCodes = List.copyOf(sensorCodes);
        }

        if (actionCodes == null) {
            actionCodes = List.of();
        } else {
            actionCodes = List.copyOf(actionCodes);
        }
    }

    /** Indica si este participante corresponde al código de rol indicado. */
    public boolean tieneRol(String rol) {
        return rol != null && rol.equalsIgnoreCase(roleCode);
    }

    /** Indica si el participante dispone del código de sensor indicado. */
    public boolean tieneSensor(String sensorCode) {
        return sensorCode != null && sensorCodes.contains(sensorCode);
    }

    /** Indica si el participante dispone del código de acción indicado. */
    public boolean tieneAccion(String actionCode) {
        return actionCode != null && actionCodes.contains(actionCode);
    }
}
