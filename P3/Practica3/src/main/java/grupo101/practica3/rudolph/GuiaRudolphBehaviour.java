package grupo101.practica3.rudolph;

import grupo101.practica3.api.AccionResultado;
import grupo101.practica3.core.AgenteBaseDBA;
import grupo101.practica3.protocolo.MensajeroACL;
import grupo101.practica3.protocolo.NombresAgentes;
import grupo101.practica3.protocolo.ObjetivoMensaje;
import grupo101.practica3.protocolo.ProtocoloRescate;
import jade.core.behaviours.Behaviour;
import jade.lang.acl.ACLMessage;
import java.util.Optional;

/**
 * Máquina de estados de Rudolph sobre {@code rudolph-objetivos}:
 * 1) Recibe Start runId=... -> responde AGREE -> activa FIRST y envía el primer reno.
 * 2) Recibe Arrived objectiveId=... -> responde AGREE -> confirma CONFIRM y envía el siguiente
 *    reno o la cabaña.
 * 3) Espera el cierre ordenado (CANCEL FIN) tras habilitar la cabaña o ante un fallo.
 */
public class GuiaRudolphBehaviour extends Behaviour {

    private enum Estado {
        ESPERAR_INICIO,
        ATENDER_RECOGIDAS,
        ESPERAR_CIERRE,
        TERMINADO
    }

    private final AgenteBaseDBA agente;
    private final EntornoRudolph entorno;
    private final MensajeroACL mensajero;
    private Estado estado = Estado.ESPERAR_INICIO;

    /** Crea el comportamiento guía de Rudolph. */
    public GuiaRudolphBehaviour(AgenteBaseDBA agente, EntornoRudolph entorno, MensajeroACL mensajero) {
        super(agente);
        this.agente = agente;
        this.entorno = entorno;
        this.mensajero = mensajero;
    }

    /** Ejecuta una transición de la máquina de estados de Rudolph. */
    @Override
    public void action() {
        try {
            switch (estado) {
                case ESPERAR_INICIO -> atenderInicio();
                case ATENDER_RECOGIDAS -> atenderRecogida();
                case ESPERAR_CIERRE -> esperarCierre();
                case TERMINADO -> { }
            }
        } catch (RuntimeException e) {
            notificarErrorSiProcede();
            estado = Estado.TERMINADO;
            agente.detenerPorError(e);
        }
    }

    /** Indica si Rudolph terminó su ejecución. */
    @Override
    public boolean done() {
        return estado == Estado.TERMINADO;
    }

    /** Atiende el mensaje inicial Start runId=... (o CANCEL si la misión se abortó antes). */
    private void atenderInicio() {
        ACLMessage mensaje = mensajero.recibirDeConversacion(ProtocoloRescate.CONV_RUDOLPH);
        int performativa = mensaje.getPerformative();

        if (performativa == ACLMessage.CANCEL) {
            finalizarPorCancel(mensaje);
        } else if (performativa == ACLMessage.REQUEST) {
            String contenido = mensaje.getContent();
            Optional<String> runId = ProtocoloRescate.esCuerpoIniciarRudolph(contenido)
                    ? ProtocoloRescate.extraerParametro(contenido, "runId")
                    : Optional.empty();

            if (runId.isPresent()) {
                mensajero.responder(mensaje, ACLMessage.AGREE, "OK");
                entorno.vincularRun(runId.get());
                AccionResultado activacion = entorno.activarPrimerObjetivo();
                enviarObjetivoOError(mensaje, activacion);
            } else {
                mensajero.responder(mensaje, ACLMessage.NOT_UNDERSTOOD, "Se esperaba Start runId=...");
            }
        } else {
            mensajero.responder(mensaje, ACLMessage.NOT_UNDERSTOOD, "Performativa inesperada");
        }
    }

    /** Atiende avisos de llegada a un reno (Arrived objectiveId=...) hasta habilitar la cabaña. */
    private void atenderRecogida() {
        ACLMessage mensaje = mensajero.recibirDeConversacion(ProtocoloRescate.CONV_RUDOLPH);
        int performativa = mensaje.getPerformative();

        if (performativa == ACLMessage.CANCEL) {
            finalizarPorCancel(mensaje);
        } else if (performativa == ACLMessage.REQUEST) {
            String contenido = mensaje.getContent();
            Optional<Integer> objectiveId = ProtocoloRescate.esCuerpoLlegadaReno(contenido)
                    ? ProtocoloRescate.extraerEntero(contenido, "objectiveId")
                    : Optional.empty();

            if (objectiveId.isPresent()) {
                mensajero.responder(mensaje, ACLMessage.AGREE, "OK");
                AccionResultado confirmacion = entorno.confirmarRecogida(objectiveId.get());
                enviarObjetivoOError(mensaje, confirmacion);
            } else {
                mensajero.responder(mensaje, ACLMessage.NOT_UNDERSTOOD, "Se esperaba Arrived objectiveId=...");
            }
        } else {
            mensajero.responder(mensaje, ACLMessage.NOT_UNDERSTOOD, "Performativa inesperada");
        }
    }

    /** Espera la señal de cierre ordenado una vez habilitada la cabaña o tras un fallo. */
    private void esperarCierre() {
        ACLMessage mensaje = mensajero.recibirDeConversacion(ProtocoloRescate.CONV_RUDOLPH);
        if (mensaje.getPerformative() == ACLMessage.CANCEL) {
            finalizarPorCancel(mensaje);
        } else {
            mensajero.responder(mensaje, ACLMessage.NOT_UNDERSTOOD, "Esperando cierre de misión");
        }
    }

    /** Lee el objetivo activo tras aplicar FIRST/CONFIRM y responde INFORM o FAILURE al Buscador. */
    private void enviarObjetivoOError(ACLMessage solicitud, AccionResultado accion) {
        if (accion.isAplicada() && entorno.isActivo()) {
            Optional<ObjetivoMensaje> objetivo = entorno.leerObjetivoActual();
            if (objetivo.isPresent()) {
                ObjetivoMensaje destino = objetivo.get();
                mensajero.responder(solicitud, ACLMessage.INFORM, destino.formatear());
                if (destino.esCabana()) {
                    estado = Estado.ESPERAR_CIERRE;
                } else {
                    estado = Estado.ATENDER_RECOGIDAS;
                }
            } else {
                mensajero.responder(solicitud, ACLMessage.FAILURE, "OBJETIVO_NO_DISPONIBLE");
                estado = Estado.ESPERAR_CIERRE;
            }
        } else {
            String motivo = extraerMotivo(accion, "ACCION_RUDOLPH_FALLIDA");
            mensajero.responder(solicitud, ACLMessage.FAILURE, motivo);
            estado = Estado.ESPERAR_CIERRE;
        }
    }

    /** Comprueba la señal CANCEL FIN y finaliza el agente Rudolph. */
    private void finalizarPorCancel(ACLMessage mensaje) {
        if (ProtocoloRescate.esCuerpoFin(mensaje.getContent())) {
            estado = Estado.TERMINADO;
            agente.doDelete();
        } else {
            mensajero.responder(mensaje, ACLMessage.NOT_UNDERSTOOD, "Señal de cancelación no reconocida");
        }
    }

    /** Extrae el código de motivo más específico de una acción fallida o rechazada. */
    private static String extraerMotivo(AccionResultado resultado, String defecto) {
        String motivo = defecto;
        if (resultado != null) {
            if (resultado.control() != null && resultado.control().reasonCode() != null) {
                motivo = resultado.control().reasonCode();
            } else if (resultado.reasonCode() != null) {
                motivo = resultado.reasonCode();
            }
        }
        return motivo;
    }

    /** Intenta avisar al Buscador con FAILURE si ocurre una excepción inesperada en Rudolph. */
    private void notificarErrorSiProcede() {
        try {
            mensajero.enviar(NombresAgentes.BUSCADOR, ACLMessage.FAILURE,
                    ProtocoloRescate.CONV_RUDOLPH, "RUDOLPH_ERROR");
        } catch (RuntimeException ignored) {
            // Evita ocultar la excepción original.
        }
    }
}
