package com.mycompany.practica2modular.core;

import com.mycompany.practica2modular.api.ControlRun;
import com.mycompany.practica2modular.api.DBALabClient;
import com.mycompany.practica2modular.api.DBALabParser;
import com.mycompany.practica2modular.api.RetoInfo;
import jade.core.Agent;
import java.util.List;
import java.util.Optional;

/**
 * Clase base abstracta para cualquier agente que interactúe con DBA Lab.
 * Encapsula la conexión HTTP, el descubrimiento del reto, el inicio/cierre del run,
 * la validación del estado de control y la gestión segura de errores.
 */
public abstract class AgenteBaseDBA extends Agent {

    protected DBALabClient cliente;
    protected final DBALabParser parserComun = new DBALabParser();
    protected RetoInfo retoActual;
    protected String runId;

    @Override
    protected final void setup() {
        try {
            cliente = new DBALabClient();
            Long challengeIdPreferido = extraerChallengeIdArgumento();

            retoActual = parserComun.buscarRetoCompatible(
                    cliente.descubrirRetos(),
                    getTipoEntorno(),
                    getSensoresRequeridos(),
                    getAccionesRequeridas(),
                    challengeIdPreferido
            );

            var control = parserComun.parsearControl(cliente.iniciarRun(retoActual.id()));
            runId = control.runId();

            if (continuar(control)) {
                System.out.println("[" + getLocalName() + "] Run iniciado: " + runId + " (Reto ID: " + retoActual.id() + ")");
                if (inicializarEntorno()) {
                    addBehaviour(new CicloControlBehaviour(this));
                }
            }
        } catch (RuntimeException e) {
            detenerPorError(e);
        }
    }

    @Override
    protected void takeDown() {
        try {
            getContainerController().kill();
        } catch (jade.wrapper.StaleProxyException e) {
            System.err.println("No se pudo cerrar el contenedor JADE: " + e.getMessage());
        }
    }

    /**
     * Consulta un sensor del entorno y verifica automáticamente si el run sigue activo.
     *
     * @return El JSON de la lectura si el run continúa activo, o Optional.empty() si ha terminado.
     */
    protected Optional<String> leerSensorActivo(String sensorId) {
        Optional<String> resultado = Optional.empty();
        String lectura = cliente.consultarSensor(runId, sensorId);

        if (continuar(parserComun.parsearControl(lectura))) {
            resultado = Optional.of(lectura);
        }

        return resultado;
    }

    /**
     * Envía una acción al servidor y verifica tanto el estado del run como si la acción fue aplicada.
     *
     * @return true si el run sigue activo tras aplicar la acción; false si el run ha terminado.
     */
    protected boolean enviarAccion(String actionCode) {
        boolean seguir = false;
        var resultado = parserComun.parsearResultadoAccion(cliente.ejecutarAccion(runId, actionCode));

        if (continuar(resultado.control())) {
            if (!resultado.isAplicada()) {
                throw new IllegalStateException("Acción rechazada: " + resultado.reasonCode());
            }
            seguir = true;
        }

        return seguir;
    }

    protected boolean continuar(ControlRun control) {
        boolean seguir;

        if (control.isActivo()) {
            seguir = true;
        } else {
            System.out.println("[" + getLocalName() + "] Run terminado: "
                    + control.status() + " (" + control.reasonCode() + ")");
            doDelete();
            seguir = false;
        }

        return seguir;
    }

    public void detenerPorError(RuntimeException error) {
        System.err.println("[" + getLocalName() + "] Agente detenido por error: " + error.getMessage());
        if (runId != null) {
            try {
                var estado = parserComun.parsearControl(cliente.consultarEstadoRun(runId));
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
        doDelete();
    }

    private Long extraerChallengeIdArgumento() {
        Long challengeId = null;
        Object[] args = getArguments();

        if (args != null && args.length > 0 && args[0] != null) {
            String valor = args[0].toString().trim();
            if (!valor.isEmpty()) {
                challengeId = Long.parseLong(valor);
            }
        }

        return challengeId;
    }

    protected abstract String getTipoEntorno();

    protected abstract List<String> getSensoresRequeridos();

    protected abstract List<String> getAccionesRequeridas();

    protected abstract boolean inicializarEntorno();

    protected abstract void ejecutarPasoControl();
}
