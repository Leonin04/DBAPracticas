package com.mycompany.termostato;

import java.util.List;
import java.util.ArrayList;
import com.google.gson.*;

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
        JsonElement raiz = JsonParser.parseString(json);
        JsonArray retos = raiz.isJsonArray() ? raiz.getAsJsonArray() //La libreria esta trabaja con dos tipos de raiz, en el primer caso, la raiz ya es la lista en forma de array,
                : raiz.getAsJsonObject().getAsJsonArray("challenges"); //en el segundo caso, devuelve un map, del que vamos a obtener challenges, que es lo interesante 
        List<RetoInfo> resultado = new ArrayList<>();
        for (JsonElement elemento : retos) {
            JsonObject reto = elemento.getAsJsonObject();
            resultado.add(new RetoInfo(reto.get("id").getAsLong(),
                    reto.get("environmentType").getAsString(),
                    codigos(reto.getAsJsonArray("sensorCodes")),
                    codigos(reto.getAsJsonArray("actionCodes"))));
        }
        return List.copyOf(resultado);
    }

    /**
     * Busca y devuelve el ID del primer reto disponible que coincida con el
     * tipo indicado (ej. "THERMOSTAT" o "GRID_2D").
     */
    public long buscarIdRetoPorTipo(String json, String tipoEntorno) {
        List<RetoInfo> retos = parsearRetos(json);

        for (RetoInfo reto : retos) {
            if (tipoEntorno.equalsIgnoreCase(reto.environmentType())) {
                return reto.id();
            }
        }
        throw new IllegalArgumentException("No hay retos disponibles de tipo " + tipoEntorno);
    }

    /**
     * Extrae el objeto común 'control' presente en casi todas las respuestas
     * del servidor.
     */
    public ControlRun parsearControl(String json) {
        JsonObject control = objeto(json).getAsJsonObject("control");
        return new ControlRun(control.get("runId").getAsString(),
                control.get("runStatus").getAsString(), textoOpcional(control, "reasonCode"));
    }

    /**
     * Extrae la temperatura actual en grados Celsius de la percepción
     * 'thermostat.temperature'. JSON de ejemplo:
     * {"sensorId":"thermostat.temperature","value":{"celsius":21.4},"control":{...}}
     */
    public double parsearTemperatura(String json) {
        return objeto(json).getAsJsonObject("value").get("celsius").getAsDouble();
    }

    /**
     * Extrae los límites permitidos [lower, upper] de la percepción
     * 'thermostat.limits'. JSON de ejemplo:
     * {"sensorId":"thermostat.limits","value":{"lower":15.0,"upper":25.0},"control":{...}}
     */
    public LimitesTermostato parsearLimites(String json) {
        JsonObject valor = objeto(json).getAsJsonObject("value");
        return new LimitesTermostato(valor.get("lower").getAsDouble(),
                valor.get("upper").getAsDouble());
    }

    /**
     * Extrae la temperatura orientativa (target) de la percepción
     * 'thermostat.target'. JSON de ejemplo:
     * {"sensorId":"thermostat.target","value":{"celsius":20.0},"control":{...}}
     */
    public double parsearTarget(String json) {
        return parsearTemperatura(json);
    }

    /**
     * Extrae el resultado de la acción enviada mediante POST
     * /runs/{runId}/actions. JSON de ejemplo:
     * {"actionStatus":"APPLIED","reasonCode":"NONE","control":{...}}
     */
    public AccionResultado parsearResultadoAccion(String json) {
        JsonObject resultado = objeto(json);
        return new AccionResultado(resultado.get("actionStatus").getAsString(),
                textoOpcional(resultado, "reasonCode"), parsearControl(json));
    }

    private static JsonObject objeto(String json) {
        return JsonParser.parseString(json).getAsJsonObject();
    }

    private static String textoOpcional(JsonObject objeto, String clave) {
        JsonElement valor = objeto.get(clave);
        return valor == null || valor.isJsonNull() ? null : valor.getAsString();
    }

    private static List<String> codigos(JsonArray valores) {
        List<String> resultado = new ArrayList<>();
        for (JsonElement valor : valores) {
            resultado.add(valor.getAsString());
        }
        return List.copyOf(resultado);
    }
}
