package com.mycompany.practica2modular.core;

import com.mycompany.practica2modular.api.ControlRun;
import com.mycompany.practica2modular.api.DBALabClient;
import com.mycompany.practica2modular.api.DBALabParser;
import com.mycompany.practica2modular.api.RetoInfo;
import java.util.List;
import java.util.Optional;

/**
 * Capa de acceso al entorno remoto de DBA Lab.
 * Encapsula la conexión HTTP, el descubrimiento del reto, el ciclo de vida del run
 * y la traducción de lecturas/acciones para que el agente no dependa de la API ni de sus comandos.
 */
public abstract class EntornoDBA {

    protected DBALabClient cliente;
    protected final DBALabParser parserComun = new DBALabParser();
    protected RetoInfo retoActual;
    protected String runId;
    private boolean activo;
    private ControlRun ultimoControl;

    /**
     * Descubre un reto compatible e inicia el run en DBA Lab.
     *
     * @return true si el run ha quedado activo; false si terminó al iniciarse.
     */
    public boolean iniciar(Long challengeIdPreferido) {
        cliente = new DBALabClient();

        retoActual = parserComun.buscarRetoCompatible(
                cliente.descubrirRetos(),
                getTipoEntorno(),
                getSensoresRequeridos(),
                getAccionesRequeridas(),
                challengeIdPreferido
        );

        ControlRun control = parserComun.parsearControl(cliente.iniciarRun(retoActual.id()));
        runId = control.runId();

        if (actualizarEstado(control)) {
            System.out.println("Run iniciado: " + runId + " (Reto ID: " + retoActual.id() + ")");
        }

        return activo;
    }

    /** Solicita el cierre de un run activo y registra el estado devuelto. */
    public void cerrar() {
        if (activo && actualizarEstado(parserComun.parsearControl(cliente.cerrarRun(runId)))) {
            throw new IllegalStateException("DBA Lab dejó el run activo tras solicitar el cierre");
        }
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
     * Consulta un sensor del entorno y verifica automáticamente si el run sigue activo.
     */
    protected Optional<String> leerSensorActivo(String sensorId) {
        Optional<String> resultado = Optional.empty();
        String lectura = cliente.consultarSensor(runId, sensorId);

        if (actualizarEstado(parserComun.parsearControl(lectura))) {
            resultado = Optional.of(lectura);
        }

        return resultado;
    }

    /**
     * Envía una acción al servidor y verifica tanto el estado del run como si la acción fue aplicada.
     */
    protected boolean enviarAccion(String actionCode) {
        boolean seguir = false;
        var resultado = parserComun.parsearResultadoAccion(cliente.ejecutarAccion(runId, actionCode));

        if (actualizarEstado(resultado.control())) {
            if (!resultado.isAplicada()) {
                throw new IllegalStateException("Acción rechazada: " + resultado.reasonCode());
            }
            seguir = true;
        }

        return seguir;
    }

    /** Actualiza el estado interno del run a partir del bloque 'control' y avisa si terminó. */
    private boolean actualizarEstado(ControlRun control) {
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
     * Consulta el estado oficial del run y la última acción registrada cuando ocurre un error.
     */
    public void registrarDiagnosticoError() {
        if (runId != null && cliente != null) {
            try {
                ControlRun estado = parserComun.parsearControl(cliente.consultarEstadoRun(runId));
                System.err.println("Estado registrado: " + estado.status());
                System.err.println("Última acción registrada: " + cliente.consultarUltimaAccion(runId));
                if (estado.isActivo()) {
                    System.err.println("Run activo: " + runId
                            + ". Consulta su estado antes de reanudarlo o cerrarlo expresamente.");
                }
            } catch (RuntimeException consulta) {
                System.err.println("No se pudo consultar el resultado: " + consulta.getMessage());
            }
        }
    }

    /** Devuelve el identificador del tipo de entorno en DBA Lab (p. ej. GRID_2D o THERMOSTAT). */
    protected abstract String getTipoEntorno();

    /** Devuelve la lista de códigos de sensores que el reto debe ofrecer. */
    protected abstract List<String> getSensoresRequeridos();

    /** Devuelve la lista de códigos de acciones que el reto debe soportar. */
    protected abstract List<String> getAccionesRequeridas();
}
