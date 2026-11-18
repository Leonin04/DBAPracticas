package com.mycompany.practica2modular.grid;

import com.mycompany.practica2modular.core.AgenteBaseDBA;
import java.util.List;

/**
 * Agente JADE encargado de resolver los retos Grid 2D.
 * Hereda el ciclo de vida y la comunicación de AgenteBaseDBA.
 */
public class AgenteGrid extends AgenteBaseDBA {

    public static final String TIPO_ENTORNO = "GRID_2D";
    public static final String SENSOR_POSICION = "grid.position";
    public static final String SENSOR_OBSTACULOS = "grid.bumpers";
    public static final String SENSOR_TARGET = "grid.target";
    public static final String SENSOR_ENERGIA = "grid.energy";

    private final GridParser parser = new GridParser();
    private final EstrategiaGrid estrategia = new EstrategiaGrid();
    private final MapaGrid mapa = new MapaGrid();

    private Posicion objetivo;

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
        return List.of(
                EstrategiaGrid.ACCION_NORTE,
                EstrategiaGrid.ACCION_ESTE,
                EstrategiaGrid.ACCION_SUR,
                EstrategiaGrid.ACCION_OESTE
        );
    }

    @Override
    protected boolean inicializarEntorno() {
        // TODO: leer SENSOR_TARGET con leerSensorActivo y guardar 'objetivo'
        throw new UnsupportedOperationException("Pendiente de implementar");
    }

    @Override
    protected void ejecutarPasoControl() {
        // TODO: leer posición, obstáculos y energía; registrar paso en 'mapa';
        // pedir acción a 'estrategia' y enviarla con enviarAccion(accion)
        throw new UnsupportedOperationException("Pendiente de implementar");
    }
}
