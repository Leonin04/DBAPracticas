package com.mycompany.practica2modular.api;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.util.ArrayList;
import java.util.List;

/**
 * Parser común del protocolo de DBA Lab.
 * Interpreta las estructuras compartidas por cualquier entorno (descubrimiento de retos,
 * bloque de control del run y resultado de acciones).
 */
public class DBALabParser {

    /**
     * Parsea la lista de retos disponibles devuelta por GET /challenges.
     */
    public List<RetoInfo> parsearRetos(String json) {
        JsonElement raiz = JsonParser.parseString(json);
        JsonArray retos;
        if (raiz.isJsonArray()) {
            retos = raiz.getAsJsonArray();
        } else {
            retos = raiz.getAsJsonObject().getAsJsonArray("challenges");
        }

        List<RetoInfo> resultado = new ArrayList<>();
        for (JsonElement elemento : retos) {
            JsonObject reto = elemento.getAsJsonObject();
            resultado.add(new RetoInfo(
                    reto.get("id").getAsLong(),
                    reto.get("environmentType").getAsString(),
                    codigos(reto.getAsJsonArray("sensorCodes")),
                    codigos(reto.getAsJsonArray("actionCodes"))
            ));
        }
        return List.copyOf(resultado);
    }

    /**
     * Busca un reto compatible con el tipo de entorno, sensores y acciones requeridos
     * mediante búsqueda secuencial estructurada.
     */
    public RetoInfo buscarRetoCompatible(
            String jsonRetos,
            String tipoEntorno,
            List<String> sensoresRequeridos,
            List<String> accionesRequeridas,
            Long challengeIdPreferido) {

        List<RetoInfo> retos = parsearRetos(jsonRetos);
        RetoInfo retoSeleccionado = null;
        int i = 0;

        while (i < retos.size() && retoSeleccionado == null) {
            RetoInfo candidato = retos.get(i);
            boolean coincideTipo = tipoEntorno.equalsIgnoreCase(candidato.environmentType());
            boolean coincideId = (challengeIdPreferido == null || candidato.id() == challengeIdPreferido);
            boolean tieneSensores = candidato.sensorCodes().containsAll(sensoresRequeridos);
            boolean tieneAcciones = candidato.actionCodes().containsAll(accionesRequeridas);

            if (coincideTipo && coincideId && tieneSensores && tieneAcciones) {
                retoSeleccionado = candidato;
            }
            i++;
        }

        if (retoSeleccionado == null) {
            throw new IllegalStateException(
                    "No se encontró un reto " + tipoEntorno + " compatible con las capacidades requeridas");
        }

        return retoSeleccionado;
    }

    /**
     * Extrae el objeto común 'control' presente en las respuestas del servidor.
     */
    public ControlRun parsearControl(String json) {
        JsonObject raiz = objetoRaiz(json);
        JsonObject control;
        if (raiz.has("control")) {
            control = raiz.getAsJsonObject("control");
        } else {
            control = raiz;
        }
        return new ControlRun(
                control.get("runId").getAsString(),
                control.get("runStatus").getAsString(),
                textoOpcional(control, "reasonCode")
        );
    }

    /**
     * Extrae el resultado de una acción enviada mediante POST /runs/{runId}/actions.
     */
    public AccionResultado parsearResultadoAccion(String json) {
        JsonObject resultado = objetoRaiz(json);
        return new AccionResultado(
                resultado.get("actionStatus").getAsString(),
                textoOpcional(resultado, "reasonCode"),
                parsearControl(json)
        );
    }

    /**
     * Extrae el nodo 'value' de una respuesta de percepción para que el parser
     * específico de cada entorno interprete sus campos.
     */
    public static JsonObject extraerObjetoValue(String json) {
        return objetoRaiz(json).getAsJsonObject("value");
    }

    /** Parsea una cadena JSON y devuelve su objeto raíz. */
    public static JsonObject objetoRaiz(String json) {
        return JsonParser.parseString(json).getAsJsonObject();
    }

    /** Devuelve el texto de una clave del JSON, o null si no existe o es nula. */
    public static String textoOpcional(JsonObject objeto, String clave) {
        String texto = null;
        JsonElement valor = objeto.get(clave);
        if (valor != null && !valor.isJsonNull()) {
            texto = valor.getAsString();
        }
        return texto;
    }

    /** Convierte un array JSON de cadenas en una lista inmutable de Java. */
    private static List<String> codigos(JsonArray valores) {
        List<String> resultado = new ArrayList<>();
        for (JsonElement valor : valores) {
            resultado.add(valor.getAsString());
        }
        return List.copyOf(resultado);
    }
}
