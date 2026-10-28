package com.mycompany.termostato;

import jade.core.Agent;
import jade.core.behaviours.CyclicBehaviour;
import java.util.List;

public class AgenteTermostato extends Agent {

    private DBALabClient cliente;
    private final DBALabParser parser = new DBALabParser();
    private String runId;
    private DBALabParser.LimitesTermostato limites;
    private double target;

    @Override
    protected void setup() {
        try {
            cliente = new DBALabClient();
            var reto = parser.parsearRetos(cliente.descubrirRetos()).stream() //Para este ejercicio necesitamos como requisito que existan limites, target y las funciones on y off
                    .filter(r -> "THERMOSTAT".equalsIgnoreCase(r.environmentType())) //Por lo que buscamos el primero
                    .filter(r -> r.sensorCodes().containsAll(List.of("thermostat.temperature",
                            "thermostat.limits", "thermostat.target")))
                    .filter(r -> r.actionCodes().containsAll(List.of(
                            "thermostat.refrigeration.on", "thermostat.refrigeration.off")))
                    .findFirst().orElseThrow(() -> new IllegalStateException(
                            "No hay un reto THERMOSTAT con las capacidades necesarias"));

            var control = parser.parsearControl(cliente.iniciarRun(reto.id()));
            runId = control.runId();
            if (!continuar(control)) {
                return;
            }
            System.out.println("Run iniciado: " + runId);

            String lectura = cliente.consultarSensor(runId, "thermostat.limits");
            if (!continuar(parser.parsearControl(lectura))) {
                return;
            }
            limites = parser.parsearLimites(lectura);
            System.out.println("Limites del termostato: " + limites.toString());
            lectura = cliente.consultarSensor(runId, "thermostat.target");
            if (!continuar(parser.parsearControl(lectura))) {
                return;
            }
            target = parser.parsearTarget(lectura);
            System.out.println("Target: " + target);
            if (!Double.isFinite(limites.lower()) || !Double.isFinite(limites.upper())
                    || limites.lower() >= limites.upper() || !Double.isFinite(target)) {
                throw new IllegalArgumentException("Límites o temperatura orientativa inválidos");
            }
            // Un paso por turno. Las esperas HTTP afectan solo a este agente JADE.
            addBehaviour(new CyclicBehaviour(this) {
                @Override
                public void action() {
                    try {
                        paso();
                    } catch (RuntimeException e) {
                        detenerPorError(e);
                    }
                }
            });
        } catch (RuntimeException e) {
            detenerPorError(e);
        }
    }

    @Override
    protected void takeDown() {
        // Este contenedor está dedicado al termostato: cerrarlo al terminar.
        try {
            getContainerController().kill();
        } catch (jade.wrapper.StaleProxyException e) {
            System.err.println("No se pudo cerrar el contenedor JADE: " + e.getMessage());
        }
    }

    private void paso() {
        String lectura = cliente.consultarSensor(runId, "thermostat.temperature");
        if (!continuar(parser.parsearControl(lectura))) {
            return;
        }
        double temperatura = parser.parsearTemperatura(lectura);
        if (!Double.isFinite(temperatura)) {
            throw new IllegalArgumentException("Temperatura inválida");
        }
        // Cerca de los extremos se da prioridad a alejarse del límite.
        double margen = (limites.upper() - limites.lower()) * 0.2;
        boolean enfriar;
        if (temperatura >= limites.upper() - margen) {
            enfriar = true;
        } else if (temperatura <= limites.lower() + margen) {
            enfriar = false;
        } else {
            enfriar = temperatura > target;
        }
        String accion = "thermostat.refrigeration." + (enfriar ? "on" : "off");
        System.out.println("Temperatura: " + temperatura + " °C; acción: " + accion);
        var resultado = parser.parsearResultadoAccion(cliente.ejecutarAccion(runId, accion));
        if (!continuar(resultado.control())) {
            return;
        }
        if (!resultado.isAplicada()) {
            throw new IllegalStateException("Acción rechazada: " + resultado.reasonCode());
        }
    }

    private boolean continuar(DBALabParser.ControlRun control) {
        boolean seguir;

        if (control.isActivo()) {
            seguir = true;
        } else {
            System.out.println("Run terminado: " + control.status()
                    + " (" + control.reasonCode() + ")");
            doDelete();
            seguir = false;
        }

        return seguir;
    }

    private void detenerPorError(RuntimeException error) {
        System.err.println("Agente detenido: " + error.getMessage());
        // No repetir POST ni cerrar automáticamente un run cuyo resultado es incierto.
        if (runId != null) {
            try {
                var estado = parser.parsearControl(cliente.consultarEstadoRun(runId));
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
}
