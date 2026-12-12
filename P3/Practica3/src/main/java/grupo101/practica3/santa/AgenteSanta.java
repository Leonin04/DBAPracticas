package grupo101.practica3.santa;

import grupo101.practica3.core.AgenteBaseDBA;
import grupo101.practica3.core.EntornoDBA;

/**
 * Agente Santa Claus. Recluta al Buscador mediante FIPA Contract Net, crea y valida
 * el run en DBA Lab, y verifica la entrega final en la cabaña respondiendo «HoHoHo!».
 */
public class AgenteSanta extends AgenteBaseDBA {

    private final EntornoSanta entorno = new EntornoSanta();

    @Override
    protected EntornoDBA getEntorno() {
        return entorno;
    }

    /** Registra la máquina de estados de coordinación de la misión de Santa Claus. */
    @Override
    protected void iniciarAgente() {
        addBehaviour(new MisionSantaBehaviour(this, entorno, getMensajero()));
    }
}
