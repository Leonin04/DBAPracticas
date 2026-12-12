package grupo101.practica3.rudolph;

import grupo101.practica3.core.AgenteBaseDBA;
import grupo101.practica3.core.EntornoDBA;

/**
 * Agente Rudolph. Gestiona en DBA Lab la secuencia oficial de los ocho renos
 * y la cabaña final, comunicando las coordenadas al Buscador por FIPA.
 */
public class AgenteRudolph extends AgenteBaseDBA {

    private final EntornoRudolph entorno = new EntornoRudolph();

    @Override
    protected EntornoDBA getEntorno() {
        return entorno;
    }

    /** Registra el comportamiento guía de Rudolph sobre la conversación {@code rudolph-objetivos}. */
    @Override
    protected void iniciarAgente() {
        addBehaviour(new GuiaRudolphBehaviour(this, entorno, getMensajero()));
    }
}
