package grupo101.practica3.santa;

import grupo101.practica3.api.AccionResultado;
import grupo101.practica3.api.ControlRun;
import grupo101.practica3.core.AgenteBaseDBA;
import grupo101.practica3.protocolo.LenguajeSanta;
import grupo101.practica3.protocolo.MensajeroACL;
import grupo101.practica3.protocolo.NombresAgentes;
import grupo101.practica3.protocolo.ProtocoloRescate;
import jade.core.behaviours.Behaviour;
import jade.lang.acl.ACLMessage;
import java.util.Optional;

/**
 * Máquina de estados FIPA Contract Net de Santa Claus:
 * 1) Envía CFP buscando voluntario.
 * 2) Recibe PROPOSE, inicia run, valida candidato y acepta o rechaza (hasta 5 intentos).
 * 3) Espera la declaración de entrega en la cabaña, verifica en DBA Lab y responde "HoHoHo!".
 */
public class MisionSantaBehaviour extends Behaviour {

    private enum Estado {
        ENVIAR_CFP,
        ESPERAR_PROPUESTA,
        ESPERAR_ENTREGA,
        TERMINADO
    }

    private final AgenteBaseDBA agente;
    private final EntornoSanta entorno;
    private final MensajeroACL mensajero;

    private Estado estado = Estado.ENVIAR_CFP;
    private int intento = 1;
    private String conversacionActual;

    /** Crea el comportamiento de misión de Santa Claus. */
    public MisionSantaBehaviour(AgenteBaseDBA agente, EntornoSanta entorno, MensajeroACL mensajero) {
        super(agente);
        this.agente = agente;
        this.entorno = entorno;
        this.mensajero = mensajero;
    }

    /** Ejecuta una transición de la máquina de estados de Santa Claus. */
    @Override
    public void action() {
        try {
            switch (estado) {
                case ENVIAR_CFP -> enviarConvocatoria();
                case ESPERAR_PROPUESTA -> atenderPropuesta();
                case ESPERAR_ENTREGA -> atenderEntrega();
                case TERMINADO -> { }
            }
        } catch (RuntimeException e) {
            notificarErrorSiProcede();
            estado = Estado.TERMINADO;
            agente.detenerPorError(e);
        }
    }

    /** Indica si Santa ha terminado su intervención en la misión. */
    @Override
    public boolean done() {
        return estado == Estado.TERMINADO;
    }

    /** Inicia un hilo Contract Net enviando un CFP en finlandés al Buscador. */
    private void enviarConvocatoria() {
        conversacionActual = ProtocoloRescate.conversacionSanta(intento);
        String contenido = LenguajeSanta.envolverDeSanta(ProtocoloRescate.CUERPO_BUSCO_VOLUNTARIO);
        mensajero.enviar(NombresAgentes.BUSCADOR, ACLMessage.CFP, conversacionActual, contenido);
        estado = Estado.ESPERAR_PROPUESTA;
    }

    /** Atiende la propuesta del Buscador, inicia el run y solicita la validación del candidato. */
    private void atenderPropuesta() {
        ACLMessage mensaje = mensajero.recibirDeConversacion(conversacionActual);
        int performativa = mensaje.getPerformative();

        if (performativa == ACLMessage.CANCEL) {
            cerrarRunSiActivo();
            finalizar();
        } else if (performativa == ACLMessage.PROPOSE) {
            Optional<String> cuerpo = LenguajeSanta.extraerCuerpoParaSanta(mensaje.getContent());
            if (cuerpo.isPresent() && ProtocoloRescate.esCuerpoVoluntario(cuerpo.get())) {
                procesarValidacionCandidato(mensaje);
            } else {
                mensajero.responder(mensaje, ACLMessage.NOT_UNDERSTOOD,
                        LenguajeSanta.envolverDeSanta("Propuesta no entendida"));
                finalizar();
            }
        } else {
            mensajero.responder(mensaje, ACLMessage.NOT_UNDERSTOOD,
                    LenguajeSanta.envolverDeSanta("Performativa inesperada"));
            finalizar();
        }
    }

    /** Crea el run en DBA Lab, ejecuta grid.rescue.validate y responde ACCEPT o REJECT_PROPOSAL. */
    private void procesarValidacionCandidato(ACLMessage propuesta) {
        boolean runActivo = entorno.iniciarNuevoRun();

        if (runActivo) {
            AccionResultado validacion = entorno.validarCandidato();
            ControlRun control = validacion.control();
            boolean aceptado = validacion.isAplicada() && control != null && control.isActivo();

            if (aceptado) {
                String contenido = LenguajeSanta.envolverDeSanta(
                        ProtocoloRescate.cuerpoAceptado(entorno.getRunId()));
                mensajero.responder(propuesta, ACLMessage.ACCEPT_PROPOSAL, contenido);
                estado = Estado.ESPERAR_ENTREGA;
            } else {
                String motivo = extraerMotivo(validacion, "RESCUE_CANDIDATE_REJECTED");
                rechazarYReintentarSiCabe(propuesta, motivo);
            }
        } else {
            rechazarYReintentarSiCabe(propuesta, "RUN_INACTIVO_AL_INICIAR");
        }
    }

    /** Responde REJECT_PROPOSAL indicando si habrá un nuevo intento Contract Net. */
    private void rechazarYReintentarSiCabe(ACLMessage propuesta, String motivo) {
        boolean reintentar = intento < ProtocoloRescate.MAX_INTENTOS_VALIDACION;
        String contenido = LenguajeSanta.envolverDeSanta(
                ProtocoloRescate.cuerpoRechazado(motivo, reintentar));
        mensajero.responder(propuesta, ACLMessage.REJECT_PROPOSAL, contenido);

        if (reintentar) {
            intento++;
            estado = Estado.ENVIAR_CFP;
        } else {
            finalizar();
        }
    }

    /** Espera la declaración de entrega en cabaña (INFORM) o cancelación si el Buscador abortó. */
    private void atenderEntrega() {
        ACLMessage mensaje = mensajero.recibirDeConversacion(conversacionActual);
        int performativa = mensaje.getPerformative();

        if (performativa == ACLMessage.CANCEL) {
            cerrarRunSiActivo();
            finalizar();
        } else if (performativa == ACLMessage.INFORM) {
            Optional<String> cuerpo = LenguajeSanta.extraerCuerpoParaSanta(mensaje.getContent());
            if (cuerpo.isPresent() && ProtocoloRescate.esCuerpoEntrega(cuerpo.get())) {
                verificarEntregaEnLaboratorio(mensaje);
            } else {
                mensajero.responder(mensaje, ACLMessage.NOT_UNDERSTOOD,
                        LenguajeSanta.envolverDeSanta("Entrega no entendida"));
                finalizar();
            }
        } else {
            mensajero.responder(mensaje, ACLMessage.NOT_UNDERSTOOD,
                    LenguajeSanta.envolverDeSanta("Performativa inesperada"));
            finalizar();
        }
    }

    /** Solicita grid.rescue.deliver a DBA Lab y envía "HoHoHo!" directo si tuvo éxito. */
    private void verificarEntregaEnLaboratorio(ACLMessage mensajeEntrega) {
        AccionResultado entrega = entorno.comprobarEntrega();
        ControlRun control = entrega.control() != null ? entrega.control() : entorno.ultimoControl();

        if (entrega.isAplicada() && control != null && control.isExito()) {
            System.out.println("[Santa] Entrega confirmada por DBA Lab: "
                    + control.status() + " (" + control.reasonCode() + ")");
            mensajero.responder(mensajeEntrega, ACLMessage.INFORM, LenguajeSanta.DESPEDIDA_SANTA);
        } else {
            String motivo = extraerMotivo(entrega, "ENTREGA_FALLIDA");
            String contenido = LenguajeSanta.envolverDeSanta(
                    ProtocoloRescate.cuerpoFalloEntrega(motivo));
            mensajero.responder(mensajeEntrega, ACLMessage.FAILURE, contenido);
        }

        finalizar();
    }

    /** Extrae el código de motivo más específico de un resultado de acción. */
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

    /** Intenta cerrar el run en DBA Lab si sigue activo al recibir una cancelación. */
    private void cerrarRunSiActivo() {
        try {
            if (entorno.getRunId() != null && entorno.isActivo()) {
                entorno.cerrar();
            }
        } catch (RuntimeException ignored) {
            // El run pudo haber cerrado ya en DBA Lab por otro motivo.
        }
    }

    /** Intenta avisar al Buscador con FAILURE si ocurre un error inesperado en Santa. */
    private void notificarErrorSiProcede() {
        if (conversacionActual != null) {
            try {
                String contenido = LenguajeSanta.envolverDeSanta(
                        ProtocoloRescate.cuerpoFalloEntrega("SANTA_ERROR"));
                mensajero.enviar(NombresAgentes.BUSCADOR, ACLMessage.FAILURE, conversacionActual, contenido);
            } catch (RuntimeException ignored) {
                // Evita enmascarar la excepción original.
            }
        }
    }

    /** Marca el comportamiento como terminado y solicita la parada del agente Santa. */
    private void finalizar() {
        estado = Estado.TERMINADO;
        agente.doDelete();
    }
}
