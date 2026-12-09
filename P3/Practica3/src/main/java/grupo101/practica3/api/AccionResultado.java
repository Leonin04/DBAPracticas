package grupo101.practica3.api;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;

/**
 * Resultado devuelto por DBA Lab tras solicitar o consultar el registro de una acción.
 */
public record AccionResultado(
        Long actionId,
        String actionStatus,
        String reasonCode,
        ControlRun control,
        JsonObject input) {

    public AccionResultado {
        if (input != null) {
            input = input.deepCopy();
        }
    }

    /** Constructor de compatibilidad cuando solo se dispone de estado, motivo y control. */
    public AccionResultado(String actionStatus, String reasonCode, ControlRun control) {
        this(null, actionStatus, reasonCode, control, null);
    }

    /** Indica si el servidor aceptó y aplicó la acción enviada. */
    public boolean isAplicada() {
        return "APPLIED".equalsIgnoreCase(actionStatus);
    }

    /** Indica si el servidor rechazó la acción enviada. */
    public boolean isRechazada() {
        return "REJECTED".equalsIgnoreCase(actionStatus);
    }

    /** Indica si la acción sigue en curso (STARTED) y debe volver a consultarse. */
    public boolean isEnCurso() {
        return "STARTED".equalsIgnoreCase(actionStatus);
    }

    /** Comprueba si el motivo de la acción coincide con el código indicado. */
    public boolean tieneMotivo(String codigo) {
        return codigo != null && codigo.equalsIgnoreCase(reasonCode);
    }

    /**
     * Comprueba si el campo 'input' registrado por el servidor corresponde al actionCode
     * y al objeto request (opcional) enviados originalmente.
     */
    public boolean coincideEntrada(String actionCodeEsperado, JsonObject requestEsperado) {
        boolean coincide = false;

        if (input != null && actionCodeEsperado != null) {
            JsonElement codigoElemento = input.get("actionCode");
            boolean coincideCodigo = codigoElemento != null
                    && !codigoElemento.isJsonNull()
                    && actionCodeEsperado.equals(codigoElemento.getAsString());

            if (coincideCodigo) {
                JsonElement requestRegistrado = input.get("request");
                if (requestEsperado == null) {
                    coincide = requestRegistrado == null
                            || requestRegistrado.isJsonNull()
                            || (requestRegistrado.isJsonObject() && requestRegistrado.getAsJsonObject().isEmpty());
                } else {
                    coincide = requestRegistrado != null && requestRegistrado.equals(requestEsperado);
                }
            }
        }

        return coincide;
    }
}
