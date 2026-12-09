package grupo101.practica3.api;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParseException;
import com.google.gson.JsonParser;
import java.util.ArrayList;
import java.util.List;

/**
 * Parser común del protocolo de DBA Lab.
 * Interpreta las estructuras compartidas por cualquier entorno (descubrimiento de retos,
 * detalle de participantes por rol, bloque de control del run, resultado de acciones y errores).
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
        if (retos != null) {
            for (JsonElement elemento : retos) {
                resultado.add(parsearRetoObjeto(elemento.getAsJsonObject()));
            }
        }
        return List.copyOf(resultado);
    }

    /**
     * Parsea el detalle completo de un reto devuelto por GET /challenges/{challengeId},
     * incluyendo missionType y el listado de participantes (agents).
     */
    public RetoInfo parsearDetalleReto(String json) {
        JsonObject raiz = objetoRaiz(json);
        JsonObject reto;
        if (raiz.has("challenge") && raiz.get("challenge").isJsonObject()) {
            reto = raiz.getAsJsonObject("challenge");
        } else {
            reto = raiz;
        }
        return parsearRetoObjeto(reto);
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
        if (raiz.has("control") && raiz.get("control").isJsonObject()) {
            control = raiz.getAsJsonObject("control");
        } else {
            control = raiz;
        }
        return new ControlRun(
                control.get("runId").getAsString(),
                control.get("runStatus").getAsString(),
                textoOpcional(control, "reasonCode"),
                enteroOpcional(control, "remainingObjectives")
        );
    }

    /**
     * Extrae el resultado de una acción devuelto por POST /actions, GET /actions/{actionId}
     * o GET /actions/last.
     */
    public AccionResultado parsearResultadoAccion(String json) {
        JsonObject resultado = objetoRaiz(json);
        return new AccionResultado(
                largoOpcional(resultado, "actionId"),
                resultado.get("actionStatus").getAsString(),
                textoOpcional(resultado, "reasonCode"),
                parsearControl(json),
                objetoOpcional(resultado, "input")
        );
    }

    /**
     * Construye una DBALabException estructurada a partir de una respuesta HTTP de error,
     * extrayendo 'code' y 'message' cuando el cuerpo es un objeto JSON válido.
     */
    public DBALabException parsearError(String contexto, int statusCode, String rawBody) {
        String codigo = null;
        String mensaje = null;

        if (rawBody != null && !rawBody.isBlank()) {
            try {
                JsonElement elemento = JsonParser.parseString(rawBody);
                if (elemento.isJsonObject()) {
                    JsonObject errorJson = elemento.getAsJsonObject();
                    codigo = textoOpcional(errorJson, "code");
                    mensaje = textoOpcional(errorJson, "message");
                }
            } catch (JsonParseException ignored) {
                // Si el cuerpo no es JSON (p. ej. error de proxy), se conserva rawBody sin fallar.
            }
        }

        return new DBALabException(contexto, statusCode, codigo, mensaje, rawBody);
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

    /** Devuelve el entero de una clave del JSON, o null si no existe o es nula. */
    public static Integer enteroOpcional(JsonObject objeto, String clave) {
        Integer numero = null;
        JsonElement valor = objeto.get(clave);
        if (valor != null && !valor.isJsonNull()) {
            numero = valor.getAsInt();
        }
        return numero;
    }

    /** Devuelve el entero largo de una clave del JSON, o null si no existe o es nula. */
    public static Long largoOpcional(JsonObject objeto, String clave) {
        Long numero = null;
        JsonElement valor = objeto.get(clave);
        if (valor != null && !valor.isJsonNull()) {
            numero = valor.getAsLong();
        }
        return numero;
    }

    /** Devuelve el valor booleano de una clave del JSON, o el valor por defecto si falta. */
    public static boolean booleanoOpcional(JsonObject objeto, String clave, boolean valorPorDefecto) {
        boolean resultado = valorPorDefecto;
        JsonElement valor = objeto.get(clave);
        if (valor != null && !valor.isJsonNull()) {
            resultado = valor.getAsBoolean();
        }
        return resultado;
    }

    /** Devuelve una copia del objeto JSON asociado a una clave, o null si no existe o no es objeto. */
    public static JsonObject objetoOpcional(JsonObject objeto, String clave) {
        JsonObject resultado = null;
        JsonElement valor = objeto.get(clave);
        if (valor != null && valor.isJsonObject()) {
            resultado = valor.getAsJsonObject().deepCopy();
        }
        return resultado;
    }

    /** Construye un RetoInfo a partir de un objeto JSON de reto (listado o detalle). */
    private RetoInfo parsearRetoObjeto(JsonObject reto) {
        return new RetoInfo(
                reto.get("id").getAsLong(),
                textoOpcional(reto, "environmentType"),
                textoOpcional(reto, "missionType"),
                codigosOpcionales(reto, "sensorCodes"),
                codigosOpcionales(reto, "actionCodes"),
                parsearParticipantesOpcionales(reto)
        );
    }

    /** Parsea el array opcional 'agents' de un reto en una lista inmutable de ParticipanteInfo. */
    private List<ParticipanteInfo> parsearParticipantesOpcionales(JsonObject reto) {
        List<ParticipanteInfo> participantes = new ArrayList<>();
        JsonElement elemento = reto.get("agents");
        if (elemento != null && elemento.isJsonArray()) {
            for (JsonElement item : elemento.getAsJsonArray()) {
                if (item.isJsonObject()) {
                    participantes.add(parsearParticipante(item.getAsJsonObject()));
                }
            }
        }
        return List.copyOf(participantes);
    }

    /** Construye un ParticipanteInfo a partir de una entrada del array 'agents'. */
    private ParticipanteInfo parsearParticipante(JsonObject agente) {
        return new ParticipanteInfo(
                textoOpcional(agente, "roleCode"),
                textoOpcional(agente, "agentTypeId"),
                textoOpcional(agente, "agentTypeCode"),
                booleanoOpcional(agente, "isDefault", false),
                codigosOpcionales(agente, "sensorCodes"),
                codigosOpcionales(agente, "actionCodes")
        );
    }

    /** Convierte un array JSON opcional de cadenas en una lista inmutable de Java. */
    private static List<String> codigosOpcionales(JsonObject objeto, String clave) {
        List<String> resultado = new ArrayList<>();
        JsonElement elemento = objeto.get(clave);
        if (elemento != null && elemento.isJsonArray()) {
            JsonArray valores = elemento.getAsJsonArray();
            for (JsonElement valor : valores) {
                resultado.add(valor.getAsString());
            }
        }
        return List.copyOf(resultado);
    }
}
