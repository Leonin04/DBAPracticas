package grupo101.practica3.grid.agente;

import grupo101.practica3.api.AccionResultado;
import grupo101.practica3.api.ControlRun;
import grupo101.practica3.grid.entorno.EntornoGrid;
import grupo101.practica3.grid.modelo.DireccionGrid;
import grupo101.practica3.grid.modelo.Energia;
import grupo101.practica3.grid.modelo.ObstaculosAdyacentes;
import grupo101.practica3.grid.modelo.Posicion;
import grupo101.practica3.protocolo.LenguajeSanta;
import grupo101.practica3.protocolo.MensajeroACL;
import grupo101.practica3.protocolo.NombresAgentes;
import grupo101.practica3.protocolo.ObjetivoMensaje;
import grupo101.practica3.protocolo.ProtocoloRescate;
import jade.core.behaviours.Behaviour;
import jade.lang.acl.ACLMessage;
import java.util.Optional;

/**
 * Máquina de estados completa del Buscador:
 * 1) Contract Net con Santa (traduciendo vía Elfo) hasta obtener runId tras validación.
 * 2) Solicitud secuencial de los 8 renos y la cabaña a Rudolph.
 * 3) Navegación Percepción-Decisión-Acción reutilizando {@link MapaGrid} y {@link EstrategiaGrid}.
 * 4) Declaración de entrega a Santa (vía Elfo) y recepción directa de «HoHoHo!».
 * 5) Cierre ordenado de run y agentes auxiliares (Elfo, Rudolph, Santa).
 */
public class NavegacionGridBehaviour extends Behaviour {

    private static final int INTERVALO_LOG_PASOS = 250;

    private enum Estado {
        ESPERAR_CFP,
        ENVIAR_PROPUESTA,
        ESPERAR_DECISION,
        PEDIR_PRIMER_OBJETIVO,
        NAVEGAR,
        CONFIRMAR_RENO,
        DECLARAR_ENTREGA,
        ESPERAR_DESPEDIDA,
        CERRAR_SISTEMA,
        TERMINADO
    }

    private final AgenteGrid agente;
    private final EntornoGrid entorno;
    private final EstrategiaGrid estrategia;
    private final MapaGrid mapa;
    private final MensajeroACL mensajero;

    private Estado estado = Estado.ESPERAR_CFP;
    private int intento = 1;
    private String conversacionSanta;
    private ACLMessage cfpActual;
    private ObjetivoMensaje objetivoActual;
    private boolean santaTerminado;
    private boolean runTerminadoEnServidor;
    private int pasosEnMision;
    private Posicion posicionConocida;
    private Energia energiaConocida;
    private boolean requiereSincronizacionSensores = true;

    /** Crea el comportamiento coordinador de misión del Buscador. */
    public NavegacionGridBehaviour(
            AgenteGrid agente,
            EntornoGrid entorno,
            EstrategiaGrid estrategia,
            MapaGrid mapa,
            MensajeroACL mensajero) {
        super(agente);
        this.agente = agente;
        this.entorno = entorno;
        this.estrategia = estrategia;
        this.mapa = mapa;
        this.mensajero = mensajero;
    }

    /** Ejecuta una transición de la máquina de estados del Buscador. */
    @Override
    public void action() {
        try {
            switch (estado) {
                case ESPERAR_CFP -> esperarCfpSanta();
                case ENVIAR_PROPUESTA -> enviarPropuestaSanta();
                case ESPERAR_DECISION -> esperarDecisionSanta();
                case PEDIR_PRIMER_OBJETIVO -> pedirPrimerObjetivoRudolph();
                case NAVEGAR -> ejecutarPasoNavegacion();
                case CONFIRMAR_RENO -> confirmarRenoConRudolph();
                case DECLARAR_ENTREGA -> declararEntregaASanta();
                case ESPERAR_DESPEDIDA -> esperarDespedidaSanta();
                case CERRAR_SISTEMA -> cerrarSistemaOrdenadamente();
                case TERMINADO -> { }
            }
        } catch (RuntimeException e) {
            cerrarRecursosAnteError();
            estado = Estado.TERMINADO;
            agente.detenerPorError(e);
        }
    }

    /** Indica si el Buscador ha completado el ciclo completo de misión y cierre. */
    @Override
    public boolean done() {
        return estado == Estado.TERMINADO;
    }

    /** Espera el CFP de Santa y lo traduce mediante el Elfo antes de interpretarlo. */
    private void esperarCfpSanta() {
        conversacionSanta = ProtocoloRescate.conversacionSanta(intento);
        ACLMessage mensaje = mensajero.recibirDeConversacion(conversacionSanta);

        if (mensaje.getPerformative() == ACLMessage.CFP) {
            String traducido = traducirConElfo(mensaje.getContent());
            Optional<String> cuerpo = LenguajeSanta.extraerCuerpoGenZ(traducido);
            if (cuerpo.isPresent() && ProtocoloRescate.esCuerpoBuscoVoluntario(cuerpo.get())) {
                cfpActual = mensaje;
                estado = Estado.ENVIAR_PROPUESTA;
            } else {
                agente.marcarEstadoFinal("CFP de Santa con cuerpo inesperado");
                santaTerminado = true;
                estado = Estado.CERRAR_SISTEMA;
            }
        } else if (mensaje.getPerformative() == ACLMessage.FAILURE) {
            santaTerminado = true;
            agente.marcarEstadoFinal("Santa notificó error antes de iniciar");
            estado = Estado.CERRAR_SISTEMA;
        } else {
            agente.marcarEstadoFinal("Mensaje inesperado esperando CFP");
            estado = Estado.CERRAR_SISTEMA;
        }
    }

    /** Traduce la oferta de voluntario al finlandés y responde PROPOSE al CFP de Santa. */
    private void enviarPropuestaSanta() {
        agente.establecerFase("Reclutamiento (intento " + intento + ")", "Ofreciéndose como voluntario");
        String mensajeGenZ = LenguajeSanta.envolverGenZ(ProtocoloRescate.CUERPO_ME_OFREZCO);
        String paraSanta = traducirConElfo(mensajeGenZ);
        mensajero.responder(cfpActual, ACLMessage.PROPOSE, paraSanta);
        estado = Estado.ESPERAR_DECISION;
    }

    /** Traduce la decisión de Santa y vincula el runId o reintenta si hubo rechazo sorteado. */
    private void esperarDecisionSanta() {
        ACLMessage respuesta = mensajero.recibirDeConversacion(conversacionSanta);
        int performativa = respuesta.getPerformative();

        if (performativa == ACLMessage.ACCEPT_PROPOSAL) {
            String traducido = traducirConElfo(respuesta.getContent());
            Optional<String> cuerpo = LenguajeSanta.extraerCuerpoGenZ(traducido);
            Optional<String> runId = cuerpo.isPresent() && ProtocoloRescate.esCuerpoAceptado(cuerpo.get())
                    ? ProtocoloRescate.extraerParametro(cuerpo.get(), "runId")
                    : Optional.empty();

            if (runId.isPresent()) {
                entorno.vincularRun(runId.get());
                agente.establecerFase("Validado", "Run aceptado: " + runId.get());
                estado = Estado.PEDIR_PRIMER_OBJETIVO;
            } else {
                agente.marcarEstadoFinal("Aceptación de Santa sin runId válido");
                estado = Estado.CERRAR_SISTEMA;
            }
        } else if (performativa == ACLMessage.REJECT_PROPOSAL) {
            String traducido = traducirConElfo(respuesta.getContent());
            Optional<String> cuerpo = LenguajeSanta.extraerCuerpoGenZ(traducido);
            boolean reintentar = cuerpo.isPresent()
                    && ProtocoloRescate.esCuerpoRechazado(cuerpo.get())
                    && ProtocoloRescate.extraerBooleano(cuerpo.get(), "retry").orElse(false);

            if (reintentar) {
                agente.establecerFase("Reclutamiento rechazado", "Reintentando sorteo...");
                intento++;
                estado = Estado.ESPERAR_CFP;
            } else {
                santaTerminado = true;
                agente.marcarEstadoFinal("Candidato rechazado tras " + intento + " intentos");
                estado = Estado.CERRAR_SISTEMA;
            }
        } else {
            santaTerminado = true;
            agente.marcarEstadoFinal("Fallo o rechazo inesperado de Santa");
            estado = Estado.CERRAR_SISTEMA;
        }
    }

    /** Envía el runId a Rudolph para activar y obtener el primer reno. */
    private void pedirPrimerObjetivoRudolph() {
        agente.establecerFase("Coordinando con Rudolph", "Solicitando primer destino");
        Optional<ObjetivoMensaje> primero = solicitarObjetivoARudolph(
                ProtocoloRescate.cuerpoIniciarRudolph(entorno.getRunId()));

        if (primero.isPresent()) {
            objetivoActual = primero.get();
            estrategia.reiniciarParaNuevoObjetivo();
            requiereSincronizacionSensores = true;
            agente.establecerObjetivo(objetivoActual);
            estado = Estado.NAVEGAR;
        } else {
            estado = Estado.CERRAR_SISTEMA;
        }
    }

    /** Ejecuta un paso Percepción-Decisión-Acción hacia el reno o la cabaña actual. */
    private void ejecutarPasoNavegacion() {
        if (!entorno.isActivo()) {
            marcarEstadoDesdeControl("Run inactivo durante la navegación");
            estado = Estado.CERRAR_SISTEMA;
        } else {
            Optional<Posicion> posicion = obtenerPosicionActual();
            Optional<ObstaculosAdyacentes> adyacentes = posicion.isPresent()
                    ? obtenerObstaculosActuales(posicion.get())
                    : Optional.empty();
            Optional<Energia> energia = adyacentes.isPresent()
                    ? obtenerEnergiaActual()
                    : Optional.empty();

            if (posicion.isEmpty() || adyacentes.isEmpty() || energia.isEmpty()) {
                marcarEstadoDesdeControl("Run cerrado al leer sensores");
                estado = Estado.CERRAR_SISTEMA;
            } else {
                requiereSincronizacionSensores = false;
                Posicion actual = posicion.get();
                ObstaculosAdyacentes sensores = adyacentes.get();
                Energia lecturaEnergia = energia.get();
                boolean energiaFinita = entorno.esEnergiaFinita(lecturaEnergia);
                int restante = energiaFinita ? lecturaEnergia.remaining() : Integer.MAX_VALUE;
                Integer energiaVisual = energiaFinita ? restante : null;

                mapa.registrarPaso(actual, sensores);
                agente.actualizarPercepcionVisual(actual, energiaVisual);

                if (actual.equals(objetivoActual.posicion())) {
                    manejarLlegadaADestino(actual);
                } else {
                    avanzarHaciaDestino(actual, sensores, lecturaEnergia, energiaFinita, restante);
                }
            }
        }
    }

    /** Lee {@code grid.position} solo al inicio/resincronización; entre pasos usa la posición conocida. */
    private Optional<Posicion> obtenerPosicionActual() {
        Optional<Posicion> resultado;
        if (requiereSincronizacionSensores || posicionConocida == null) {
            resultado = entorno.leerPosicion();
            resultado.ifPresent(pos -> posicionConocida = pos);
        } else {
            resultado = Optional.of(posicionConocida);
        }
        return resultado;
    }

    /** Reutiliza {@link MapaGrid} si los cuatro vecinos ya son conocidos y solo consulta bumpers en celdas nuevas. */
    private Optional<ObstaculosAdyacentes> obtenerObstaculosActuales(Posicion actual) {
        Optional<ObstaculosAdyacentes> conocidos = mapa.leerObstaculosConocidos(actual);
        return conocidos.isPresent() ? conocidos : entorno.leerObstaculos();
    }

    /** Lee {@code grid.energy} solo al inicio/resincronización y descuenta localmente cada paso aplicado. */
    private Optional<Energia> obtenerEnergiaActual() {
        Optional<Energia> resultado;
        if (requiereSincronizacionSensores || energiaConocida == null) {
            resultado = entorno.leerEnergia();
            resultado.ifPresent(valor -> energiaConocida = valor);
        } else {
            resultado = Optional.of(energiaConocida);
        }
        return resultado;
    }

    /** Gestiona la llegada oficial a un reno o a la cabaña final. */
    private void manejarLlegadaADestino(Posicion actual) {
        if (objetivoActual.esReno()) {
            agente.registrarRenoRecogido(actual);
            System.out.println("[Buscador] Reno id=" + objetivoActual.id()
                    + " localizado en " + actual + " (pasos=" + pasosEnMision + ")");
            agente.publicar(null, "Reno id=" + objetivoActual.id() + " localizado", true);
            estado = Estado.CONFIRMAR_RENO;
        } else {
            System.out.println("[Buscador] Cabaña alcanzada en " + actual
                    + " (pasos=" + pasosEnMision + ")");
            agente.publicar(null, "En la cabaña", true);
            estado = Estado.DECLARAR_ENTREGA;
        }
    }

    /** Decide y ejecuta un movimiento cardinal vigilando la energía de reserva en cabaña. */
    private void avanzarHaciaDestino(
            Posicion actual,
            ObstaculosAdyacentes sensores,
            Energia lecturaEnergia,
            boolean energiaFinita,
            int restante) {

        int distanciaCabana = actual.calcularManhattan(
                objetivoActual.posicion().x(), objetivoActual.posicion().y());
        boolean sinReservaParaCabana = objetivoActual.esCabana()
                && energiaFinita
                && distanciaCabana >= lecturaEnergia.remaining();

        if (sinReservaParaCabana) {
            System.out.println("[Buscador] Energía insuficiente para entrar en la cabaña con reserva ("
                    + lecturaEnergia.remaining() + " restante, dist=" + distanciaCabana + ").");
            agente.publicar(null, "Energía insuficiente para entrega", true);
            agente.marcarEstadoFinal("Energía insuficiente para entrar en la cabaña con reserva");
            estado = Estado.CERRAR_SISTEMA;
        } else {
            int energiaParaEstrategia = (objetivoActual.esCabana() && energiaFinita)
                    ? Math.max(0, restante - 1)
                    : restante;
            Optional<DireccionGrid> decision = estrategia.decidirMovimiento(
                    actual, objetivoActual.posicion(), sensores, mapa, energiaParaEstrategia);
            agente.publicar(decision.orElse(null), "En curso", false);

            if (decision.isEmpty()) {
                System.out.println("[Buscador] Sin movimiento viable hacia " + objetivoActual.posicion());
                agente.marcarEstadoFinal("Sin movimiento viable");
                estado = Estado.CERRAR_SISTEMA;
            } else {
                DireccionGrid direccion = decision.get();
                if (sensores.bloquea(direccion)) {
                    throw new IllegalStateException("La estrategia eligió un movimiento bloqueado: " + direccion);
                }
                AccionResultado resultado = entorno.mover(direccion);
                ControlRun control = resultado.control() != null
                        ? resultado.control()
                        : entorno.ultimoControl();
                boolean sigueActivo = control != null ? control.isActivo() : entorno.isActivo();

                if (resultado.isAplicada() && sigueActivo) {
                    Posicion nuevaPosicion = direccion.desde(actual);
                    posicionConocida = nuevaPosicion;
                    if (energiaFinita) {
                        energiaConocida = new Energia(lecturaEnergia.mode(), Math.max(0, lecturaEnergia.remaining() - 1));
                    }
                    agente.registrarMovimientoVisual(nuevaPosicion);
                    pasosEnMision++;
                    if (pasosEnMision % INTERVALO_LOG_PASOS == 0) {
                        String sufijoEnergia = energiaFinita && energiaConocida != null
                                ? ", energia=" + energiaConocida.remaining()
                                : "";
                        System.out.println("[Buscador] Progreso: " + pasosEnMision + " pasos, pos="
                                + nuevaPosicion + ", celdas=" + mapa.celdasConocidas() + sufijoEnergia);
                    }
                } else {
                    requiereSincronizacionSensores = true;
                    marcarEstadoDesdeControl("Movimiento no aplicado o run terminado");
                    estado = Estado.CERRAR_SISTEMA;
                }
            }
        }
    }

    /** Avisa a Rudolph de la recogida del reno actual y recibe el siguiente destino o la cabaña. */
    private void confirmarRenoConRudolph() {
        Optional<ObjetivoMensaje> siguiente = solicitarObjetivoARudolph(
                ProtocoloRescate.cuerpoLlegadaReno(objetivoActual.id()));

        if (siguiente.isPresent()) {
            objetivoActual = siguiente.get();
            estrategia.reiniciarParaNuevoObjetivo();
            requiereSincronizacionSensores = true;
            agente.establecerObjetivo(objetivoActual);
            estado = Estado.NAVEGAR;
        } else {
            estado = Estado.CERRAR_SISTEMA;
        }
    }

    /** Traduce la declaración de entrega en cabaña y la envía a Santa mediante INFORM. */
    private void declararEntregaASanta() {
        agente.establecerFase("Verificando entrega", "Avisando a Santa de la llegada a la cabaña");
        String mensajeGenZ = LenguajeSanta.envolverGenZ(ProtocoloRescate.CUERPO_ENTREGA);
        String paraSanta = traducirConElfo(mensajeGenZ);
        mensajero.enviar(NombresAgentes.SANTA, ACLMessage.INFORM, conversacionSanta, paraSanta);
        estado = Estado.ESPERAR_DESPEDIDA;
    }

    /** Recibe la despedida directa "HoHoHo!" sin pedir traducción al Elfo (o FAILURE si falló). */
    private void esperarDespedidaSanta() {
        ACLMessage respuesta = mensajero.recibirDeConversacion(conversacionSanta);
        santaTerminado = true;
        runTerminadoEnServidor = true;
        int performativa = respuesta.getPerformative();

        if (performativa == ACLMessage.INFORM && LenguajeSanta.esDespedidaSanta(respuesta.getContent())) {
            System.out.println("[Buscador] Santa confirmó la entrega: " + respuesta.getContent());
            agente.establecerFase("Misión completada", "HoHoHo!");
            agente.marcarEstadoFinal("SUCCEEDED · RESCUE_DELIVERED · HoHoHo!");
        } else if (performativa == ACLMessage.FAILURE) {
            String texto = respuesta.getContent();
            if (LenguajeSanta.esMensajeDeSanta(texto)) {
                texto = traducirConElfo(texto);
            }
            agente.establecerFase("Entrega fallida", texto);
            agente.marcarEstadoFinal("FAILED · " + texto);
        } else {
            agente.marcarEstadoFinal("Respuesta final inesperada de Santa");
        }

        estado = Estado.CERRAR_SISTEMA;
    }

    /** Cierra el run si sigue activo y envía CANCEL FIN a todos los agentes pendientes. */
    private void cerrarSistemaOrdenadamente() {
        cerrarRunSiActivo();
        enviarCierreOrdenado();
        estado = Estado.TERMINADO;
        agente.doDelete();
    }

    /** Solicita una traducción bidireccional al Elfo mediante REQUEST -> AGREE -> INFORM. */
    private String traducirConElfo(String mensajeOriginal) {
        mensajero.enviar(NombresAgentes.ELFO, ACLMessage.REQUEST, ProtocoloRescate.CONV_ELFO, mensajeOriginal);

        ACLMessage respuestaAgree = mensajero.recibirDeConversacion(ProtocoloRescate.CONV_ELFO);
        if (respuestaAgree.getPerformative() != ACLMessage.AGREE) {
            throw new IllegalStateException("El Elfo no aceptó la traducción ("
                    + ACLMessage.getPerformative(respuestaAgree.getPerformative()) + "): "
                    + respuestaAgree.getContent());
        }

        ACLMessage respuestaTraduccion = mensajero.recibirDeConversacion(ProtocoloRescate.CONV_ELFO);
        if (respuestaTraduccion.getPerformative() != ACLMessage.INFORM
                || respuestaTraduccion.getContent() == null) {
            throw new IllegalStateException("El Elfo no devolvió la traducción esperada");
        }

        return respuestaTraduccion.getContent();
    }

    /** Envía una petición a Rudolph mediante REQUEST -> AGREE -> INFORM / FAILURE. */
    private Optional<ObjetivoMensaje> solicitarObjetivoARudolph(String cuerpo) {
        Optional<ObjetivoMensaje> resultado = Optional.empty();
        mensajero.enviar(NombresAgentes.RUDOLPH, ACLMessage.REQUEST, ProtocoloRescate.CONV_RUDOLPH, cuerpo);

        ACLMessage respuestaAgree = mensajero.recibirDeConversacion(ProtocoloRescate.CONV_RUDOLPH);
        if (respuestaAgree.getPerformative() != ACLMessage.AGREE) {
            throw new IllegalStateException("Rudolph no aceptó la petición ("
                    + ACLMessage.getPerformative(respuestaAgree.getPerformative()) + "): "
                    + respuestaAgree.getContent());
        }

        ACLMessage respuestaDestino = mensajero.recibirDeConversacion(ProtocoloRescate.CONV_RUDOLPH);
        int performativa = respuestaDestino.getPerformative();

        if (performativa == ACLMessage.INFORM) {
            Optional<ObjetivoMensaje> objetivo = ObjetivoMensaje.parsear(respuestaDestino.getContent());
            if (objetivo.isPresent()) {
                resultado = objetivo;
            } else {
                throw new IllegalStateException("Objetivo recibido de Rudolph con formato inválido: "
                        + respuestaDestino.getContent());
            }
        } else if (performativa == ACLMessage.FAILURE) {
            agente.marcarEstadoFinal("Rudolph informó fallo: " + respuestaDestino.getContent());
        } else {
            throw new IllegalStateException("Respuesta inesperada de Rudolph: "
                    + ACLMessage.getPerformative(performativa));
        }

        return resultado;
    }

    /** Registra en el agente el estado final extraído del último bloque ControlRun conocido. */
    private void marcarEstadoDesdeControl(String defecto) {
        ControlRun control = entorno.ultimoControl();
        if (control != null) {
            agente.marcarEstadoFinal(control.status() + " · " + control.reasonCode()
                    + " · Run " + control.runId());
        } else {
            agente.marcarEstadoFinal(defecto);
        }
    }

    /** Cierra explícitamente el run activo en DBA Lab ante abandono o error a mitad de misión. */
    private void cerrarRunSiActivo() {
        try {
            if (!runTerminadoEnServidor && entorno.getRunId() != null && entorno.isActivo()) {
                entorno.cerrar();
            }
        } catch (RuntimeException ignored) {
            // El run pudo haberse cerrado ya en DBA Lab.
        }
    }

    /** Envía la señal CANCEL FIN a los agentes que puedan seguir esperando en blockingReceive(). */
    private void enviarCierreOrdenado() {
        if (!santaTerminado && conversacionSanta != null) {
            enviarCancelSeguro(NombresAgentes.SANTA, conversacionSanta);
        }
        enviarCancelSeguro(NombresAgentes.RUDOLPH, ProtocoloRescate.CONV_RUDOLPH);
        enviarCancelSeguro(NombresAgentes.ELFO, ProtocoloRescate.CONV_ELFO);
    }

    /** Envía CANCEL FIN de forma segura para no interrumpir la limpieza del resto de agentes. */
    private void enviarCancelSeguro(String receptor, String conversationId) {
        try {
            mensajero.enviar(receptor, ACLMessage.CANCEL, conversationId, ProtocoloRescate.CUERPO_FIN);
        } catch (RuntimeException ignored) {
            // Si el agente receptor ya cerró, ignoramos el fallo en cierre.
        }
    }

    /** Libera run y agentes auxiliares antes de parar por excepción inesperada. */
    private void cerrarRecursosAnteError() {
        cerrarRunSiActivo();
        enviarCierreOrdenado();
    }
}
