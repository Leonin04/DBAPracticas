package grupo101.practica3.protocolo;

import grupo101.practica3.grid.ui.ObservadorRescate;
import jade.core.Agent;
import jade.lang.acl.ACLMessage;
import jade.lang.acl.MessageTemplate;

/**
 * Fachada común para el envío, respuesta, recepción y validación de mensajes FIPA ACL
 * entre los cuatro agentes, notificando automáticamente a la interfaz gráfica si existe.
 */
public final class MensajeroACL {

    private final Agent agente;
    private final ObservadorRescate observador;

    /** Crea un mensajero asociado a un agente JADE y un observador UI opcional (puede ser null). */
    public MensajeroACL(Agent agente, ObservadorRescate observador) {
        if (agente == null) {
            throw new IllegalArgumentException("El agente asociado al mensajero no puede ser nulo");
        }
        this.agente = agente;
        this.observador = observador;
    }

    /** Envía un mensaje ACL nuevo a un agente local y registra el evento en la UI. */
    public void enviar(String receptorLocal, int performativa, String conversationId, String contenido) {
        ACLMessage mensaje = new ACLMessage(performativa);
        mensaje.addReceiver(NombresAgentes.aid(receptorLocal));
        if (conversationId != null && !conversationId.isBlank()) {
            mensaje.setConversationId(conversationId);
        }
        mensaje.setContent(contenido);
        agente.send(mensaje);
        notificarEnvio(receptorLocal, performativa, conversationId, contenido);
    }

    /** Responde en la misma conversación mediante createReply() y registra el evento en la UI. */
    public void responder(ACLMessage original, int performativa, String contenido) {
        if (original == null) {
            throw new IllegalArgumentException("El mensaje original no puede ser nulo al responder");
        }
        ACLMessage respuesta = original.createReply();
        respuesta.setPerformative(performativa);
        respuesta.setContent(contenido);
        agente.send(respuesta);

        String receptor = original.getSender() != null ? original.getSender().getLocalName() : "?";
        notificarEnvio(receptor, performativa, respuesta.getConversationId(), contenido);
    }

    /** Espera de forma bloqueante el siguiente mensaje perteneciente al conversation-id indicado. */
    public ACLMessage recibirDeConversacion(String conversationId) {
        if (conversationId == null || conversationId.isBlank()) {
            throw new IllegalArgumentException("El conversation-id no puede ser nulo ni vacío");
        }
        return agente.blockingReceive(MessageTemplate.MatchConversationId(conversationId));
    }

    /** Espera de forma bloqueante un mensaje que cumpla la plantilla JADE indicada. */
    public ACLMessage recibirConPlantilla(MessageTemplate plantilla) {
        if (plantilla == null) {
            throw new IllegalArgumentException("La plantilla de recepción no puede ser nula");
        }
        return agente.blockingReceive(plantilla);
    }

    /** Espera de forma bloqueante cualquier mensaje entrante en la cola del agente. */
    public ACLMessage recibirCualquiera() {
        return agente.blockingReceive();
    }

    /** Comprueba si el mensaje recibido pertenece al hilo esperado y usa la performativa esperada. */
    public static boolean coincide(ACLMessage mensaje, String conversationIdEsperado, int performativaEsperada) {
        boolean valido = false;
        if (mensaje != null
                && mensaje.getPerformative() == performativaEsperada
                && conversationIdEsperado != null
                && conversationIdEsperado.equals(mensaje.getConversationId())) {
            valido = true;
        }
        return valido;
    }

    /** Comprueba si el mensaje recibido utiliza exactamente la performativa indicada. */
    public static boolean tienePerformativa(ACLMessage mensaje, int performativaEsperada) {
        return mensaje != null && mensaje.getPerformative() == performativaEsperada;
    }

    /** Imprime la traza concisa FIPA por consola y la publica en el observador UI si existe. */
    private void notificarEnvio(String receptor, int performativa, String conversationId, String contenido) {
        String nombrePerformativa = ACLMessage.getPerformative(performativa);
        String conv = conversationId != null ? conversationId : "-";
        System.out.println("[FIPA] " + agente.getLocalName() + " -> " + receptor
                + " [" + nombrePerformativa + "] (" + conv + "): " + contenido);
        if (observador != null) {
            observador.registrarMensaje(EventoMensaje.ahora(
                    agente.getLocalName(),
                    receptor,
                    nombrePerformativa,
                    conversationId,
                    contenido
            ));
        }
    }
}
