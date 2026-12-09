package grupo101.practica3.api;

/**
 * Excepción estructurada para errores HTTP devueltos por la API REST de DBA Lab.
 * Conserva el código HTTP, el código lógico de error, el mensaje y el cuerpo original.
 */
public class DBALabException extends RuntimeException {

    public static final String CODIGO_PETICION_INVALIDA = "MALFORMED_REQUEST";
    public static final String CODIGO_PARTICIPANTE_NO_ENCONTRADO = "PARTICIPANT_NOT_FOUND";
    public static final String CODIGO_RUN_NO_ACTIVO = "RUN_NOT_ACTIVE";
    public static final String CODIGO_RUN_OCUPADO = "RUN_BUSY";
    public static final String CODIGO_SENSOR_NO_DISPONIBLE = "SENSOR_NOT_AVAILABLE";
    public static final String CODIGO_RESULTADO_SIN_CONFIRMAR = "RESULT_UNCONFIRMED";

    private final int statusCode;
    private final String errorCode;
    private final String errorMessage;
    private final String rawBody;

    /** Crea una excepción HTTP estructurada con el contexto de la operación fallida. */
    public DBALabException(
            String contexto,
            int statusCode,
            String errorCode,
            String errorMessage,
            String rawBody) {
        super(construirMensaje(contexto, statusCode, errorCode, errorMessage, rawBody));
        this.statusCode = statusCode;
        this.errorCode = errorCode;
        this.errorMessage = errorMessage;
        this.rawBody = rawBody;
    }

    /** Devuelve el código de estado HTTP devuelto por el servidor. */
    public int getStatusCode() {
        return statusCode;
    }

    /** Devuelve el código lógico de error del JSON (campo 'code'), o null si no venía informado. */
    public String getErrorCode() {
        return errorCode;
    }

    /** Devuelve el mensaje descriptivo del JSON (campo 'message'), o null si no venía informado. */
    public String getErrorMessage() {
        return errorMessage;
    }

    /** Devuelve el cuerpo textual completo de la respuesta HTTP. */
    public String getRawBody() {
        return rawBody;
    }

    /** Indica si el código lógico de error coincide con el esperado. */
    public boolean tieneCodigo(String codigo) {
        return codigo != null && codigo.equalsIgnoreCase(errorCode);
    }

    /** Indica si la acción pudo quedar registrada sin resultado final confirmado (503 RESULT_UNCONFIRMED). */
    public boolean esResultadoSinConfirmar() {
        return statusCode == 503 || tieneCodigo(CODIGO_RESULTADO_SIN_CONFIRMAR);
    }

    /** Indica si el servidor rechazó la petición por otra operación en curso (409 RUN_BUSY). */
    public boolean esRunOcupado() {
        return statusCode == 409 && tieneCodigo(CODIGO_RUN_OCUPADO);
    }

    /** Indica si el run ya no está activo o aún no ha sido validado (409 RUN_NOT_ACTIVE). */
    public boolean esRunNoActivo() {
        return statusCode == 409 && tieneCodigo(CODIGO_RUN_NO_ACTIVO);
    }

    /** Indica si el sensor solicitado no está disponible para este participante (422 SENSOR_NOT_AVAILABLE). */
    public boolean esSensorNoDisponible() {
        return statusCode == 422 || tieneCodigo(CODIGO_SENSOR_NO_DISPONIBLE);
    }

    /** Indica si el identificador de participante no corresponde al run (404 PARTICIPANT_NOT_FOUND). */
    public boolean esParticipanteNoEncontrado() {
        return statusCode == 404 || tieneCodigo(CODIGO_PARTICIPANTE_NO_ENCONTRADO);
    }

    /** Compone un mensaje legible combinando el contexto, estado HTTP y detalles del error. */
    private static String construirMensaje(
            String contexto,
            int statusCode,
            String errorCode,
            String errorMessage,
            String rawBody) {
        StringBuilder sb = new StringBuilder();
        if (contexto != null && !contexto.isBlank()) {
            sb.append(contexto);
        } else {
            sb.append("Error en DBA Lab");
        }
        sb.append(" (HTTP ").append(statusCode);
        if (errorCode != null && !errorCode.isBlank()) {
            sb.append(" ").append(errorCode);
        }
        sb.append(")");

        if (errorMessage != null && !errorMessage.isBlank()) {
            sb.append(": ").append(errorMessage);
        } else if (rawBody != null && !rawBody.isBlank()) {
            sb.append(": ").append(rawBody);
        }

        return sb.toString();
    }
}
