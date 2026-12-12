package grupo101.practica3.protocolo;

import jade.core.AID;

/**
 * Identificadores locales de los cuatro agentes JADE que participan en la Práctica 3.
 */
public final class NombresAgentes {

    public static final String SANTA = "santa";
    public static final String BUSCADOR = "buscador";
    public static final String RUDOLPH = "rudolph";
    public static final String ELFO = "elfo";

    private NombresAgentes() {
    }

    /** Construye el AID local JADE correspondiente al nombre indicado. */
    public static AID aid(String nombreLocal) {
        if (nombreLocal == null || nombreLocal.isBlank()) {
            throw new IllegalArgumentException("El nombre local del agente no puede ser nulo ni vacío");
        }
        return new AID(nombreLocal, AID.ISLOCALNAME);
    }
}
