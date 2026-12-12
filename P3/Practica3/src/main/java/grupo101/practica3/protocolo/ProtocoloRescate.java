package grupo101.practica3.protocolo;

import java.util.Optional;

/**
 * Constantes, constructores de mensajes y parsers clave-valor del protocolo de rescate FIPA.
 */
public final class ProtocoloRescate {

    public static final String CONV_SANTA_PREFIJO = "santa-mision-";
    public static final String CONV_ELFO = "elfo-traduccion";
    public static final String CONV_RUDOLPH = "rudolph-objetivos";
    public static final int MAX_INTENTOS_VALIDACION = 5;

    public static final String CUERPO_BUSCO_VOLUNTARIO = "Need volunteer.";
    public static final String CUERPO_ME_OFREZCO = "I volunteer.";
    public static final String CUERPO_ENTREGA = "Delivered.";
    public static final String CUERPO_FIN = "FIN";

    public static final String PREFIJO_ACEPTADO = "Accepted";
    public static final String PREFIJO_RECHAZADO = "Rejected";
    public static final String PREFIJO_FALLO_ENTREGA = "DeliveryFailed";
    public static final String PREFIJO_INICIAR_RUDOLPH = "Start";
    public static final String PREFIJO_LLEGADA_RENO = "Arrived";

    private ProtocoloRescate() {
    }

    /** Construye el conversation-id de un intento concreto de reclutamiento/misión con Santa. */
    public static String conversacionSanta(int intento) {
        if (intento < 1) {
            throw new IllegalArgumentException("El número de intento debe ser >= 1");
        }
        return CONV_SANTA_PREFIJO + intento;
    }

    /** Indica si el conversation-id corresponde a una conversación con Santa. */
    public static boolean esConversacionSanta(String convId) {
        return convId != null && convId.startsWith(CONV_SANTA_PREFIJO);
    }

    /** Construye el cuerpo cuando Santa acepta al voluntario: "Accepted runId=<id>". */
    public static String cuerpoAceptado(String runId) {
        if (runId == null || runId.isBlank()) {
            throw new IllegalArgumentException("El runId no puede ser nulo ni vacío");
        }
        return PREFIJO_ACEPTADO + " runId=" + runId.trim();
    }

    /** Construye el cuerpo cuando Santa rechaza al voluntario en el sorteo. */
    public static String cuerpoRechazado(String motivo, boolean reintentar) {
        return PREFIJO_RECHAZADO + " reason=" + normalizarToken(motivo) + " retry=" + reintentar;
    }

    /** Construye el cuerpo cuando falla la verificación de entrega en la cabaña. */
    public static String cuerpoFalloEntrega(String motivo) {
        return PREFIJO_FALLO_ENTREGA + " reason=" + normalizarToken(motivo);
    }

    /** Construye el mensaje con el que el Buscador inicia la sesión de Rudolph. */
    public static String cuerpoIniciarRudolph(String runId) {
        if (runId == null || runId.isBlank()) {
            throw new IllegalArgumentException("El runId no puede ser nulo ni vacío");
        }
        return PREFIJO_INICIAR_RUDOLPH + " runId=" + runId.trim();
    }

    /** Construye el mensaje con el que el Buscador notifica a Rudolph la llegada a un reno. */
    public static String cuerpoLlegadaReno(int objectiveId) {
        return PREFIJO_LLEGADA_RENO + " objectiveId=" + objectiveId;
    }

    /** Indica si el cuerpo corresponde a la llamada de Santa buscando voluntario. */
    public static boolean esCuerpoBuscoVoluntario(String cuerpo) {
        return CUERPO_BUSCO_VOLUNTARIO.equals(limpiar(cuerpo));
    }

    /** Indica si el cuerpo corresponde a la propuesta del Buscador como voluntario. */
    public static boolean esCuerpoVoluntario(String cuerpo) {
        return CUERPO_ME_OFREZCO.equals(limpiar(cuerpo));
    }

    /** Indica si el cuerpo corresponde a la aceptación de Santa con runId. */
    public static boolean esCuerpoAceptado(String cuerpo) {
        return empiezaConPalabra(cuerpo, PREFIJO_ACEPTADO);
    }

    /** Indica si el cuerpo corresponde a un rechazo de Santa tras validación. */
    public static boolean esCuerpoRechazado(String cuerpo) {
        return empiezaConPalabra(cuerpo, PREFIJO_RECHAZADO);
    }

    /** Indica si el cuerpo corresponde a la notificación de entrega en la cabaña. */
    public static boolean esCuerpoEntrega(String cuerpo) {
        return CUERPO_ENTREGA.equals(limpiar(cuerpo));
    }

    /** Indica si el cuerpo corresponde a un fallo en la verificación de entrega. */
    public static boolean esCuerpoFalloEntrega(String cuerpo) {
        return empiezaConPalabra(cuerpo, PREFIJO_FALLO_ENTREGA);
    }

    /** Indica si el cuerpo corresponde al inicio de coordinación con Rudolph. */
    public static boolean esCuerpoIniciarRudolph(String cuerpo) {
        return empiezaConPalabra(cuerpo, PREFIJO_INICIAR_RUDOLPH);
    }

    /** Indica si el cuerpo corresponde al aviso de llegada a un reno hacia Rudolph. */
    public static boolean esCuerpoLlegadaReno(String cuerpo) {
        return empiezaConPalabra(cuerpo, PREFIJO_LLEGADA_RENO);
    }

    /** Indica si el cuerpo corresponde a la señal de cierre ordenado. */
    public static boolean esCuerpoFin(String cuerpo) {
        return CUERPO_FIN.equals(limpiar(cuerpo));
    }

    /**
     * Extrae el valor textual asociado a "clave=valor" dentro de un cuerpo separado por espacios,
     * limpiando un posible punto final (p. ej. "runId=123." -> "123").
     */
    public static Optional<String> extraerParametro(String texto, String clave) {
        Optional<String> resultado = Optional.empty();

        if (texto != null && clave != null && !clave.isBlank()) {
            String[] tokens = texto.trim().split("\\s+");
            String prefijo = clave + "=";
            int i = 0;

            while (i < tokens.length && resultado.isEmpty()) {
                String token = tokens[i];
                if (token.startsWith(prefijo) && token.length() > prefijo.length()) {
                    String valor = token.substring(prefijo.length());
                    if (valor.endsWith(".")) {
                        valor = valor.substring(0, valor.length() - 1);
                    }
                    if (!valor.isBlank()) {
                        resultado = Optional.of(valor);
                    }
                }
                i++;
            }
        }

        return resultado;
    }

    /** Extrae un parámetro numérico entero asociado a "clave=valor". */
    public static Optional<Integer> extraerEntero(String texto, String clave) {
        Optional<Integer> resultado = Optional.empty();
        Optional<String> valor = extraerParametro(texto, clave);

        if (valor.isPresent()) {
            try {
                resultado = Optional.of(Integer.valueOf(valor.get()));
            } catch (NumberFormatException ignored) {
                // Se devuelve vacío si el token no es un entero válido.
            }
        }

        return resultado;
    }

    /** Extrae un parámetro booleano estricto ("true" / "false") asociado a "clave=valor". */
    public static Optional<Boolean> extraerBooleano(String texto, String clave) {
        Optional<Boolean> resultado = Optional.empty();
        Optional<String> valor = extraerParametro(texto, clave);

        if (valor.isPresent()) {
            if ("true".equalsIgnoreCase(valor.get())) {
                resultado = Optional.of(Boolean.TRUE);
            } else if ("false".equalsIgnoreCase(valor.get())) {
                resultado = Optional.of(Boolean.FALSE);
            }
        }

        return resultado;
    }

    /** Normaliza un motivo para que no contenga espacios internos que rompan el tokenizado. */
    private static String normalizarToken(String motivo) {
        String resultado = "UNKNOWN";
        if (motivo != null && !motivo.isBlank()) {
            resultado = motivo.trim().replaceAll("\\s+", "_");
        }
        return resultado;
    }

    /** Devuelve la cadena recortada o null si era nula. */
    private static String limpiar(String texto) {
        return texto == null ? null : texto.trim();
    }

    /** Comprueba si el texto coincide exactamente con la palabra o comienza por ella seguida de espacio. */
    private static boolean empiezaConPalabra(String texto, String palabra) {
        boolean coincide = false;
        if (texto != null) {
            String limpio = texto.trim();
            coincide = limpio.equals(palabra) || limpio.startsWith(palabra + " ");
        }
        return coincide;
    }
}
