package grupo101.practica3.protocolo;

import java.util.Optional;

/**
 * Reglas exactas de envoltorio y traducción entre el habla de la generación Z (Buscador)
 * y el finlandés de Santa Claus, conservando íntegro el cuerpo del mensaje.
 */
public final class LenguajeSanta {

    public static final String PREFIJO_GEN_Z = "Bro ";
    public static final String SUFIJO_GEN_Z = " En Plan";

    public static final String PREFIJO_PARA_SANTA = "Rakas Joulupukki ";
    public static final String SUFIJO_PARA_SANTA = " Kiitos";

    public static final String PREFIJO_DE_SANTA = "Hyvää joulua ";
    public static final String SUFIJO_DE_SANTA = " Nähdään pian";

    public static final String DESPEDIDA_SANTA = "HoHoHo!";

    private LenguajeSanta() {
    }

    /** Envuelve un cuerpo en el formato de la generación Z: "Bro <cuerpo> En Plan". */
    public static String envolverGenZ(String cuerpo) {
        validarCuerpo(cuerpo);
        return PREFIJO_GEN_Z + cuerpo + SUFIJO_GEN_Z;
    }

    /** Envuelve un cuerpo para enviarlo a Santa: "Rakas Joulupukki <cuerpo> Kiitos". */
    public static String envolverParaSanta(String cuerpo) {
        validarCuerpo(cuerpo);
        return PREFIJO_PARA_SANTA + cuerpo + SUFIJO_PARA_SANTA;
    }

    /** Envuelve un cuerpo emitido por Santa: "Hyvää joulua <cuerpo> Nähdään pian". */
    public static String envolverDeSanta(String cuerpo) {
        validarCuerpo(cuerpo);
        return PREFIJO_DE_SANTA + cuerpo + SUFIJO_DE_SANTA;
    }

    /** Comprueba si el mensaje cumple exactamente el formato de la generación Z. */
    public static boolean esMensajeGenZ(String texto) {
        return extraerCuerpoGenZ(texto).isPresent();
    }

    /** Comprueba si el mensaje cumple exactamente el formato dirigido a Santa. */
    public static boolean esMensajeParaSanta(String texto) {
        return extraerCuerpoParaSanta(texto).isPresent();
    }

    /** Comprueba si el mensaje cumple exactamente el formato emitido por Santa. */
    public static boolean esMensajeDeSanta(String texto) {
        return extraerCuerpoDeSanta(texto).isPresent();
    }

    /** Comprueba si el texto corresponde a la despedida directa final de Santa ("HoHoHo!"). */
    public static boolean esDespedidaSanta(String texto) {
        return DESPEDIDA_SANTA.equals(texto);
    }

    /** Extrae el cuerpo de un mensaje en formato generación Z, o vacío si no cumple las reglas. */
    public static Optional<String> extraerCuerpoGenZ(String texto) {
        return extraerCuerpo(texto, PREFIJO_GEN_Z, SUFIJO_GEN_Z);
    }

    /** Extrae el cuerpo de un mensaje dirigido a Santa, o vacío si no cumple las reglas. */
    public static Optional<String> extraerCuerpoParaSanta(String texto) {
        return extraerCuerpo(texto, PREFIJO_PARA_SANTA, SUFIJO_PARA_SANTA);
    }

    /** Extrae el cuerpo de un mensaje emitido por Santa, o vacío si no cumple las reglas. */
    public static Optional<String> extraerCuerpoDeSanta(String texto) {
        return extraerCuerpo(texto, PREFIJO_DE_SANTA, SUFIJO_DE_SANTA);
    }

    /**
     * Traduce en ambos sentidos sustituyendo únicamente las expresiones de inicio y fin:
     * - "Bro <cuerpo> En Plan" -> "Rakas Joulupukki <cuerpo> Kiitos"
     * - "Hyvää joulua <cuerpo> Nähdään pian" -> "Bro <cuerpo> En Plan"
     */
    public static Optional<String> traducir(String mensaje) {
        Optional<String> traduccion = Optional.empty();
        Optional<String> cuerpoGenZ = extraerCuerpoGenZ(mensaje);

        if (cuerpoGenZ.isPresent()) {
            traduccion = Optional.of(envolverParaSanta(cuerpoGenZ.get()));
        } else {
            Optional<String> cuerpoDeSanta = extraerCuerpoDeSanta(mensaje);
            if (cuerpoDeSanta.isPresent()) {
                traduccion = Optional.of(envolverGenZ(cuerpoDeSanta.get()));
            }
        }

        return traduccion;
    }

    /** Valida que el cuerpo a envolver no sea nulo ni esté vacío. */
    private static void validarCuerpo(String cuerpo) {
        if (cuerpo == null || cuerpo.isBlank()) {
            throw new IllegalArgumentException("El cuerpo del mensaje no puede ser nulo ni vacío");
        }
    }

    /** Extrae el cuerpo contenido entre un prefijo y un sufijo exactos. */
    private static Optional<String> extraerCuerpo(String texto, String prefijo, String sufijo) {
        Optional<String> resultado = Optional.empty();
        int longitudMinima = prefijo.length() + sufijo.length();

        if (texto != null
                && texto.length() > longitudMinima
                && texto.startsWith(prefijo)
                && texto.endsWith(sufijo)) {
            String cuerpo = texto.substring(prefijo.length(), texto.length() - sufijo.length());
            if (!cuerpo.isBlank()) {
                resultado = Optional.of(cuerpo);
            }
        }

        return resultado;
    }
}
