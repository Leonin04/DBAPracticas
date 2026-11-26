package com.mycompany.practica2modular.grid.entorno;

import com.mycompany.practica2modular.api.RetoInfo;
import com.mycompany.practica2modular.core.EntornoDBA;
import com.mycompany.practica2modular.grid.modelo.DireccionGrid;
import com.mycompany.practica2modular.grid.modelo.Energia;
import com.mycompany.practica2modular.grid.modelo.ObstaculosAdyacentes;
import com.mycompany.practica2modular.grid.modelo.Posicion;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * Representa el entorno Grid 2D frente a DBA Lab.
 * Encapsula todos los identificadores de sensores, acciones y el parseo de respuestas
 * para que AgenteGrid desconozca por completo los comandos de la API.
 */
public class EntornoGrid extends EntornoDBA {

    private static final String TIPO_ENTORNO = "GRID_2D";
    private static final String SENSOR_POSICION = "grid.position";
    private static final String SENSOR_OBSTACULOS = "grid.bumpers";
    private static final String SENSOR_TARGET = "grid.target";
    private static final String SENSOR_ENERGIA = "grid.energy";
    private static final String MODO_ENERGIA_FINITA = "FINITE";

    private static final Map<DireccionGrid, String> ACCIONES_MOVIMIENTO = Map.of(
            DireccionGrid.NORTE, "grid.move.north",
            DireccionGrid.ESTE, "grid.move.east",
            DireccionGrid.SUR, "grid.move.south",
            DireccionGrid.OESTE, "grid.move.west"
    );

    private final GridParser parser = new GridParser();

    @Override
    protected String getTipoEntorno() {
        return TIPO_ENTORNO;
    }

    @Override
    protected List<String> getSensoresRequeridos() {
        return List.of(SENSOR_POSICION, SENSOR_OBSTACULOS, SENSOR_TARGET, SENSOR_ENERGIA);
    }

    @Override
    protected List<String> getAccionesRequeridas() {
        return Arrays.stream(DireccionGrid.values())
                .map(ACCIONES_MOVIMIENTO::get)
                .toList();
    }

    /** Comprueba si un reto ofrece el tipo, sensores y acciones necesarios para Grid 2D. */
    public boolean esCompatible(RetoInfo reto) {
        return getTipoEntorno().equalsIgnoreCase(reto.environmentType())
                && reto.sensorCodes().containsAll(getSensoresRequeridos())
                && reto.actionCodes().containsAll(getAccionesRequeridas());
    }

    /** Consulta la posición actual (x, y) del agente en el tablero. */
    public Optional<Posicion> leerPosicion() {
        Optional<Posicion> resultado = Optional.empty();
        Optional<String> lectura = leerSensorActivo(SENSOR_POSICION);

        if (lectura.isPresent()) {
            resultado = Optional.of(parser.parsearPosicion(lectura.get()));
        }

        return resultado;
    }

    /** Consulta las coordenadas (x, y) de la meta del reto. */
    public Optional<Posicion> leerObjetivo() {
        Optional<Posicion> resultado = Optional.empty();
        Optional<String> lectura = leerSensorActivo(SENSOR_TARGET);

        if (lectura.isPresent()) {
            resultado = Optional.of(parser.parsearPosicion(lectura.get()));
        }

        return resultado;
    }

    /** Consulta los bumpers para saber qué direcciones adyacentes están bloqueadas. */
    public Optional<ObstaculosAdyacentes> leerObstaculos() {
        Optional<ObstaculosAdyacentes> resultado = Optional.empty();
        Optional<String> lectura = leerSensorActivo(SENSOR_OBSTACULOS);

        if (lectura.isPresent()) {
            resultado = Optional.of(parser.parsearObstaculos(lectura.get()));
        }

        return resultado;
    }

    /** Consulta el modo de energía y los movimientos restantes del agente. */
    public Optional<Energia> leerEnergia() {
        Optional<Energia> resultado = Optional.empty();
        Optional<String> lectura = leerSensorActivo(SENSOR_ENERGIA);

        if (lectura.isPresent()) {
            resultado = Optional.of(parser.parsearEnergia(lectura.get()));
        }

        return resultado;
    }

    /** Indica si el reto actual tiene un límite finito de energía. */
    public boolean esEnergiaFinita(Energia lectura) {
        return lectura != null && MODO_ENERGIA_FINITA.equalsIgnoreCase(lectura.mode());
    }

    /** Traduce la dirección cardinal a su código de acción en la API y ejecuta el movimiento. */
    public boolean mover(DireccionGrid direccion) {
        if (direccion == null || !ACCIONES_MOVIMIENTO.containsKey(direccion)) {
            throw new IllegalArgumentException("Dirección no soportada: " + direccion);
        }

        return enviarAccion(ACCIONES_MOVIMIENTO.get(direccion));
    }
}
