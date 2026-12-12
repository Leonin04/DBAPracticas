package grupo101.practica3.grid.entorno;

import grupo101.practica3.api.AccionResultado;
import grupo101.practica3.api.ParticipanteInfo;
import grupo101.practica3.api.RetoInfo;
import grupo101.practica3.core.EntornoDBA;
import grupo101.practica3.grid.modelo.DireccionGrid;
import grupo101.practica3.grid.modelo.Energia;
import grupo101.practica3.grid.modelo.ObstaculosAdyacentes;
import grupo101.practica3.grid.modelo.Posicion;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * Representa el entorno Grid 2D del agente Buscador (rol PRINCIPAL) frente a DBA Lab.
 * Encapsula los identificadores de sensores, acciones de movimiento y parseo de respuestas.
 */
public class EntornoGrid extends EntornoDBA {

    public static final String ROL_PRINCIPAL = "PRINCIPAL";
    public static final String ROL_SANTA = "SANTA";
    public static final String ROL_RUDOLPH = "RUDOLPH";

    private static final String SENSOR_POSICION = "grid.position";
    private static final String SENSOR_OBSTACULOS = "grid.bumpers";
    private static final String SENSOR_ENERGIA = "grid.energy";
    private static final String MODO_ENERGIA_FINITA = "FINITE";
    private static final String MODO_ENERGIA_ILIMITADA = "UNLIMITED";

    private static final Map<DireccionGrid, String> ACCIONES_MOVIMIENTO = Map.of(
            DireccionGrid.NORTE, "grid.move.north",
            DireccionGrid.ESTE, "grid.move.east",
            DireccionGrid.SUR, "grid.move.south",
            DireccionGrid.OESTE, "grid.move.west"
    );

    private final GridParser parser = new GridParser();
    private boolean energiaIlimitadaConfirmada;

    @Override
    public void vincularRun(String runId) {
        super.vincularRun(runId);
        this.energiaIlimitadaConfirmada = false;
    }

    @Override
    protected String getRoleCode() {
        return ROL_PRINCIPAL;
    }

    @Override
    protected List<String> getSensoresRequeridos() {
        return List.of(SENSOR_POSICION, SENSOR_OBSTACULOS);
    }

    @Override
    protected List<String> getAccionesRequeridas() {
        return Arrays.stream(DireccionGrid.values())
                .map(ACCIONES_MOVIMIENTO::get)
                .toList();
    }

    /** Comprueba si un reto corresponde a RESCUE en GRID_2D y ofrece los roles y capacidades requeridos. */
    public boolean esCompatible(RetoInfo reto) {
        boolean compatible = false;

        if (reto != null && reto.esRescate()) {
            if (reto.agents().isEmpty()) {
                compatible = true;
            } else if (reto.tieneRoles(List.of(ROL_SANTA, ROL_PRINCIPAL, ROL_RUDOLPH))) {
                ParticipanteInfo principal = reto.obtenerParticipante(ROL_PRINCIPAL);
                compatible = principal.sensorCodes().containsAll(getSensoresRequeridos())
                        && principal.actionCodes().containsAll(getAccionesRequeridas());
            }
        }

        return compatible;
    }

    /** Indica si el participante PRINCIPAL dispone del sensor de energía en el reto configurado. */
    public boolean tieneSensorEnergia() {
        ParticipanteInfo participante = getParticipante();
        return participante != null && participante.tieneSensor(SENSOR_ENERGIA);
    }

    /** Consulta la posición actual (x, y) del agente Buscador en el tablero. */
    public Optional<Posicion> leerPosicion() {
        Optional<Posicion> resultado = Optional.empty();
        Optional<String> lectura = leerSensorActivo(SENSOR_POSICION);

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

    /**
     * Consulta el modo de energía y los movimientos restantes si el reto declara {@code grid.energy}
     * y no se ha confirmado aún que sea ilimitada; en caso contrario devuelve energía ilimitada sin HTTP.
     */
    public Optional<Energia> leerEnergia() {
        Optional<Energia> resultado;

        if (!tieneSensorEnergia() || energiaIlimitadaConfirmada) {
            resultado = Optional.of(new Energia(MODO_ENERGIA_ILIMITADA, -1));
        } else {
            resultado = Optional.empty();
            Optional<String> lectura = leerSensorActivo(SENSOR_ENERGIA);
            if (lectura.isPresent()) {
                Energia energia = parser.parsearEnergia(lectura.get());
                if (!esEnergiaFinita(energia)) {
                    energiaIlimitadaConfirmada = true;
                }
                resultado = Optional.of(energia);
            }
        }

        return resultado;
    }

    /** Indica si la lectura corresponde a un reto con límite finito de energía. */
    public boolean esEnergiaFinita(Energia lectura) {
        return lectura != null && MODO_ENERGIA_FINITA.equalsIgnoreCase(lectura.mode());
    }

    /** Traduce la dirección cardinal a su código de acción en la API y ejecuta el movimiento. */
    public AccionResultado mover(DireccionGrid direccion) {
        if (direccion == null || !ACCIONES_MOVIMIENTO.containsKey(direccion)) {
            throw new IllegalArgumentException("Dirección no soportada: " + direccion);
        }

        return enviarAccion(ACCIONES_MOVIMIENTO.get(direccion));
    }
}
