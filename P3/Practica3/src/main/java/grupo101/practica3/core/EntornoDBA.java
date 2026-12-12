package grupo101.practica3.core;

import com.google.gson.JsonObject;
import grupo101.practica3.api.AccionResultado;
import grupo101.practica3.api.ControlRun;
import grupo101.practica3.api.DBALabClient;
import grupo101.practica3.api.DBALabParser;
import grupo101.practica3.api.ParticipanteInfo;
import grupo101.practica3.api.RetoInfo;
import java.util.List;
import java.util.Optional;

/**
 * Capa común de acceso al entorno remoto de DBA Lab para los roles de Práctica 3.
 * Encapsula la configuración del reto, el participante (agentTypeId), el runId compartido
 * y la ejecución segura de acciones y lecturas de sensores por rol.
 */
public abstract class EntornoDBA {

    protected DBALabClient cliente;
    protected final DBALabParser parserComun = new DBALabParser();
    protected RetoInfo retoActual;
    protected ParticipanteInfo participanteActual;
    protected String agentTypeId;
    protected String runId;
    protected Long ultimoActionIdConfirmado;
    private boolean activo;
    private ControlRun ultimoControl;

    /**
     * Configura el cliente HTTP, el reto y el participante correspondiente a {@link #getRoleCode()}.
     */
    public void configurar(RetoInfo reto, DBALabClient clienteOpcional) {
        if (reto == null) {
            throw new IllegalArgumentException("El reto no puede ser nulo al configurar el entorno");
        }
        this.retoActual = reto;
        this.participanteActual = reto.obtenerParticipante(getRoleCode());
        this.agentTypeId = this.participanteActual.agentTypeId();
        if (clienteOpcional != null) {
            this.cliente = clienteOpcional;
        } else {
            this.cliente = new DBALabClient();
        }
    }

    /**
     * Inicia un nuevo run en DBA Lab para el reto configurado (operación propia de Santa).
     *
     * @return true si el run ha quedado activo; false si terminó al iniciarse.
     */
    public boolean iniciarNuevoRun() {
        if (retoActual == null || cliente == null) {
            throw new IllegalStateException("El entorno debe configurarse antes de iniciar un run");
        }
        ControlRun control = parserComun.parsearControl(cliente.iniciarRun(retoActual.id()));
        this.runId = control.runId();
        this.ultimoActionIdConfirmado = null;

        if (actualizarEstado(control)) {
            System.out.println("Run iniciado: " + runId + " (Reto ID: " + retoActual.id() + ")");
        }

        return activo;
    }

    /**
     * Vincula este entorno a un runId ya iniciado y validado por Santa.
     */
    public void vincularRun(String runId) {
        if (runId == null || runId.isBlank()) {
            throw new IllegalArgumentException("El runId no puede ser nulo ni vacío");
        }
        this.runId = runId.trim();
        this.ultimoActionIdConfirmado = null;
        this.activo = true;
        this.ultimoControl = null;
    }

    /** Consulta en DBA Lab el estado oficial actual del run vinculado. */
    public ControlRun consultarEstadoActual() {
        verificarRunConfigurado();
        ControlRun control = parserComun.parsearControl(cliente.consultarEstadoRun(runId));
        actualizarEstado(control);
        return control;
    }

    /** Solicita el cierre expreso de un run activo y registra el estado devuelto. */
    public void cerrar() {
        if (activo && runId != null && cliente != null) {
            ControlRun control = parserComun.parsearControl(cliente.cerrarRun(runId));
            if (actualizarEstado(control)) {
                throw new IllegalStateException("DBA Lab dejó el run activo tras solicitar el cierre");
            }
        }
    }

    /** Devuelve el identificador del run actualmente vinculado. */
    public String getRunId() {
        return runId;
    }

    /** Devuelve el agentTypeId del participante asociado a este entorno. */
    public String getAgentTypeId() {
        return agentTypeId;
    }

    /** Devuelve la descripción del participante del rol actual en el reto. */
    public ParticipanteInfo getParticipante() {
        return participanteActual;
    }

    /** Devuelve el reto actualmente configurado. */
    public RetoInfo getRetoActual() {
        return retoActual;
    }

    /** Devuelve el último estado de control recibido del servidor. */
    public ControlRun ultimoControl() {
        return ultimoControl;
    }

    /** Indica si el run sigue activo según la última respuesta recibida. */
    public boolean isActivo() {
        return activo;
    }

    /**
     * Consulta un sensor del participante actual y verifica si el run sigue activo.
     */
    protected Optional<String> leerSensorActivo(String sensorId) {
        verificarRunConfigurado();
        Optional<String> resultado = Optional.empty();
        String lectura = cliente.consultarSensor(runId, agentTypeId, sensorId);

        if (actualizarEstado(parserComun.parsearControl(lectura))) {
            resultado = Optional.of(lectura);
        }

        return resultado;
    }

    /**
     * Envía una acción sin campo request y devuelve el {@link AccionResultado} completo.
     */
    protected AccionResultado enviarAccion(String actionCode) {
        return enviarAccion(actionCode, null);
    }

    /**
     * Envía una acción segura (con reintentos en RUN_BUSY y recuperación en RESULT_UNCONFIRMED)
     * y devuelve el {@link AccionResultado} completo para que el rol gestione su resultado.
     */
    protected AccionResultado enviarAccion(String actionCode, JsonObject request) {
        verificarRunConfigurado();
        AccionResultado resultado = cliente.ejecutarAccionSegura(
                runId,
                agentTypeId,
                actionCode,
                request,
                ultimoActionIdConfirmado
        );

        if (resultado.actionId() != null) {
            ultimoActionIdConfirmado = resultado.actionId();
        }
        if (resultado.control() != null) {
            actualizarEstado(resultado.control());
        }

        return resultado;
    }

    /** Actualiza el estado interno del run a partir del bloque 'control' y avisa si terminó. */
    protected boolean actualizarEstado(ControlRun control) {
        ultimoControl = control;
        if (control.isActivo()) {
            activo = true;
        } else {
            activo = false;
            System.out.println("Run terminado: " + control.status() + " (" + control.reasonCode() + ")");
        }

        return activo;
    }

    /**
     * Consulta el estado oficial del run y la última acción registrada del participante cuando ocurre un error.
     */
    public void registrarDiagnosticoError() {
        if (runId != null && cliente != null) {
            try {
                ControlRun estado = parserComun.parsearControl(cliente.consultarEstadoRun(runId));
                System.err.println("Estado registrado: " + estado.status() + " (" + estado.reasonCode() + ")");
                if (agentTypeId != null && !agentTypeId.isBlank()) {
                    System.err.println("Última acción registrada (" + getRoleCode() + "): "
                            + cliente.consultarUltimaAccion(runId, agentTypeId));
                }
                if (estado.isActivo()) {
                    System.err.println("Run activo: " + runId
                            + ". Consulta su estado antes de reanudarlo o cerrarlo expresamente.");
                }
            } catch (RuntimeException consulta) {
                System.err.println("No se pudo consultar el resultado: " + consulta.getMessage());
            }
        }
    }

    /** Comprueba que el entorno tiene cliente, participante y runId listos para operar. */
    private void verificarRunConfigurado() {
        if (cliente == null || agentTypeId == null || runId == null || runId.isBlank()) {
            throw new IllegalStateException("El entorno no está vinculado a un runId y participante válidos");
        }
    }

    /** Devuelve el roleCode en DBA Lab asociado a este entorno ("SANTA", "PRINCIPAL" o "RUDOLPH"). */
    protected abstract String getRoleCode();

    /** Devuelve la lista de códigos de sensores requeridos para este participante. */
    protected abstract List<String> getSensoresRequeridos();

    /** Devuelve la lista de códigos de acciones requeridas para este participante. */
    protected abstract List<String> getAccionesRequeridas();
}
