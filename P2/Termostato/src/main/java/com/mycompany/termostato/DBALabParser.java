package com.mycompany.termostato;

import java.util.List;

public class DBALabParser {
    
    // LOS RECORD SON CLASES INMUTABLES PARA GUARDAR DATOS QUE YA DAN FUNCIONES POR DEFECTO COMO TOSTRING.

    public record LimitesTermostato(double lower, double upper) {
        public boolean esSegura(double temperatura) {
            return temperatura >= lower && temperatura <= upper;
        }
    }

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

    public record RetoInfo(long id, String environmentType, List<String> sensorCodes, List<String> actionCodes) {}

    public record AccionResultado(String actionStatus, String reasonCode, ControlRun control) {
        public boolean isAplicada() {
            return "APPLIED".equalsIgnoreCase(actionStatus);
        }
    }

    /**
     * Parsea la lista de retos disponibles devuelta por GET /challenges
     */
    public List<RetoInfo> parsearRetos(String json) {
        // TODO: Integrante 2 - Parsear el array de retos devuelto por /challenges
        throw new UnsupportedOperationException("Pendiente de implementar por Integrante 2");
    }

    /**
     * Busca y devuelve el ID del primer reto disponible que coincida con el tipo indicado (ej. "THERMOSTAT" o "GRID_2D").
     */
    public long buscarIdRetoPorTipo(String json, String tipoEntorno) {
        // TODO: Integrante 2 - Buscar el reto cuyo environmentType coincida y devolver su id
        throw new UnsupportedOperationException("Pendiente de implementar por Integrante 2");
    }

    /**
     * Extrae el objeto común 'control' presente en casi todas las respuestas del servidor.
     */
    public ControlRun parsearControl(String json) {
        // TODO: Integrante 2 - Extraer los campos control.runId, control.runStatus y control.reasonCode
        throw new UnsupportedOperationException("Pendiente de implementar por Integrante 2");
    }

    /**
     * Extrae la temperatura actual en grados Celsius de la percepción 'thermostat.temperature'.
     * JSON de ejemplo: {"sensorId":"thermostat.temperature","value":{"celsius":21.4},"control":{...}}
     */
    public double parsearTemperatura(String json) {
        // TODO: Integrante 2 - Extraer value.celsius
        throw new UnsupportedOperationException("Pendiente de implementar por Integrante 2");
    }

    /**
     * Extrae los límites permitidos [lower, upper] de la percepción 'thermostat.limits'.
     * JSON de ejemplo: {"sensorId":"thermostat.limits","value":{"lower":15.0,"upper":25.0},"control":{...}}
     */
    public LimitesTermostato parsearLimites(String json) {
        // TODO: Integrante 2 - Extraer value.lower y value.upper
        throw new UnsupportedOperationException("Pendiente de implementar por Integrante 2");
    }

    /**
     * Extrae la temperatura orientativa (target) de la percepción 'thermostat.target'.
     * JSON de ejemplo: {"sensorId":"thermostat.target","value":{"celsius":20.0},"control":{...}}
     */
    public double parsearTarget(String json) {
        // TODO: Integrante 2 - Extraer value.celsius
        throw new UnsupportedOperationException("Pendiente de implementar por Integrante 2");
    }

    /**
     * Extrae el resultado de la acción enviada mediante POST /runs/{runId}/actions.
     * JSON de ejemplo: {"actionStatus":"APPLIED","reasonCode":"NONE","control":{...}}
     */
    public AccionResultado parsearResultadoAccion(String json) {
        // TODO: Integrante 2 - Extraer actionStatus, reasonCode y el objeto control
        throw new UnsupportedOperationException("Pendiente de implementar por Integrante 2");
    }
}
