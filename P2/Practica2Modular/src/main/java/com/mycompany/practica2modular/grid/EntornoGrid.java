package com.mycompany.practica2modular.grid;

import com.mycompany.practica2modular.api.RetoInfo;
import com.mycompany.practica2modular.core.EntornoDBA;
import java.util.List;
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
    private static final String ACCION_NORTE = "grid.move.north";
    private static final String ACCION_ESTE = "grid.move.east";
    private static final String ACCION_SUR = "grid.move.south";
    private static final String ACCION_OESTE = "grid.move.west";
    private static final String MODO_ENERGIA_FINITA = "FINITE";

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
        return List.of(ACCION_NORTE, ACCION_ESTE, ACCION_SUR, ACCION_OESTE);
    }

    public boolean esCompatible(RetoInfo reto) {
        return getTipoEntorno().equalsIgnoreCase(reto.environmentType())
                && reto.sensorCodes().containsAll(getSensoresRequeridos())
                && reto.actionCodes().containsAll(getAccionesRequeridas());
    }

    public Optional<Posicion> leerPosicion() {
        Optional<Posicion> resultado = Optional.empty();
        Optional<String> lectura = leerSensorActivo(SENSOR_POSICION);

        if (lectura.isPresent()) {
            resultado = Optional.of(parser.parsearPosicion(lectura.get()));
        }

        return resultado;
    }

    public Optional<Posicion> leerObjetivo() {
        Optional<Posicion> resultado = Optional.empty();
        Optional<String> lectura = leerSensorActivo(SENSOR_TARGET);

        if (lectura.isPresent()) {
            resultado = Optional.of(parser.parsearPosicion(lectura.get()));
        }

        return resultado;
    }

    public Optional<ObstaculosAdyacentes> leerObstaculos() {
        Optional<ObstaculosAdyacentes> resultado = Optional.empty();
        Optional<String> lectura = leerSensorActivo(SENSOR_OBSTACULOS);

        if (lectura.isPresent()) {
            resultado = Optional.of(parser.parsearObstaculos(lectura.get()));
        }

        return resultado;
    }

    public Optional<Energia> leerEnergia() {
        Optional<Energia> resultado = Optional.empty();
        Optional<String> lectura = leerSensorActivo(SENSOR_ENERGIA);

        if (lectura.isPresent()) {
            resultado = Optional.of(parser.parsearEnergia(lectura.get()));
        }

        return resultado;
    }

    public boolean esEnergiaFinita(Energia lectura) {
        return lectura != null && MODO_ENERGIA_FINITA.equalsIgnoreCase(lectura.mode());
    }

    public boolean moverNorte() {
        return enviarAccion(ACCION_NORTE);
    }

    public boolean moverEste() {
        return enviarAccion(ACCION_ESTE);
    }

    public boolean moverSur() {
        return enviarAccion(ACCION_SUR);
    }

    public boolean moverOeste() {
        return enviarAccion(ACCION_OESTE);
    }

    public boolean mover(DireccionGrid direccion) {
        if (direccion == null) {
            throw new IllegalArgumentException("Dirección no válida: null");
        }

        String accion = switch (direccion) {
            case NORTE -> ACCION_NORTE;
            case ESTE -> ACCION_ESTE;
            case SUR -> ACCION_SUR;
            case OESTE -> ACCION_OESTE;
        };

        return enviarAccion(accion);
    }
}
