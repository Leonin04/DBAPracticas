package grupo101.practica3.elfo;

import grupo101.practica3.core.AgenteBaseDBA;

/**
 * Agente Elfo traductor. Opera exclusivamente mediante mensajes JADE sin conectarse a DBA Lab,
 * traduciendo entre el habla de la generación Z (Buscador) y el finlandés de Santa Claus.
 */
public class AgenteElfo extends AgenteBaseDBA {

    /** Registra el comportamiento de traducción bidireccional en el hilo del Elfo. */
    @Override
    protected void iniciarAgente() {
        addBehaviour(new TraduccionElfoBehaviour(this, getMensajero()));
    }
}
