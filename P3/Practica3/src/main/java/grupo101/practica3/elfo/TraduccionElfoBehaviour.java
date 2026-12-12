package grupo101.practica3.elfo;

import grupo101.practica3.core.AgenteBaseDBA;
import grupo101.practica3.protocolo.LenguajeSanta;
import grupo101.practica3.protocolo.MensajeroACL;
import grupo101.practica3.protocolo.ProtocoloRescate;
import jade.core.behaviours.Behaviour;
import jade.lang.acl.ACLMessage;
import java.util.Optional;

/**
 * Comportamiento del Elfo traductor. Atiende peticiones en {@code elfo-traduccion}
 * mediante FIPA Request (REQUEST -> AGREE -> INFORM, o NOT_UNDERSTOOD si el formato falla)
 * hasta recibir la señal de cierre ordenado (CANCEL FIN).
 */
public class TraduccionElfoBehaviour extends Behaviour {

    private final AgenteBaseDBA agente;
    private final MensajeroACL mensajero;
    private boolean terminado;

    /** Crea el comportamiento de traducción asociado al agente Elfo. */
    public TraduccionElfoBehaviour(AgenteBaseDBA agente, MensajeroACL mensajero) {
        super(agente);
        this.agente = agente;
        this.mensajero = mensajero;
    }

    /** Espera peticiones de traducción o cierre en la conversación {@code elfo-traduccion}. */
    @Override
    public void action() {
        try {
            ACLMessage mensaje = mensajero.recibirDeConversacion(ProtocoloRescate.CONV_ELFO);
            if (mensaje != null) {
                procesarMensaje(mensaje);
            }
        } catch (RuntimeException e) {
            terminado = true;
            agente.detenerPorError(e);
        }
    }

    /** Indica si el Elfo recibió la señal de cierre ordenado o se detuvo por error. */
    @Override
    public boolean done() {
        return terminado;
    }

    /** Despacha un mensaje entrante según su performativa FIPA. */
    private void procesarMensaje(ACLMessage mensaje) {
        int performativa = mensaje.getPerformative();

        if (performativa == ACLMessage.CANCEL) {
            if (ProtocoloRescate.esCuerpoFin(mensaje.getContent())) {
                terminado = true;
                agente.doDelete();
            } else {
                mensajero.responder(mensaje, ACLMessage.NOT_UNDERSTOOD, "Señal de cancelación no reconocida");
            }
        } else if (performativa == ACLMessage.REQUEST) {
            atenderTraduccion(mensaje);
        } else {
            mensajero.responder(mensaje, ACLMessage.NOT_UNDERSTOOD, "Performativa inesperada");
        }
    }

    /** Valida el formato del mensaje y responde AGREE + INFORM, o NOT_UNDERSTOOD si incumple reglas. */
    private void atenderTraduccion(ACLMessage mensaje) {
        Optional<String> traduccion = LenguajeSanta.traducir(mensaje.getContent());
        if (traduccion.isPresent()) {
            mensajero.responder(mensaje, ACLMessage.AGREE, "OK");
            mensajero.responder(mensaje, ACLMessage.INFORM, traduccion.get());
        } else {
            mensajero.responder(mensaje, ACLMessage.NOT_UNDERSTOOD, "Formato no reconocido");
        }
    }
}
