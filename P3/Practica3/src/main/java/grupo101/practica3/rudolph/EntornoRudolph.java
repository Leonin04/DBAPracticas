package grupo101.practica3.rudolph;

import com.google.gson.JsonObject;
import grupo101.practica3.api.AccionResultado;
import grupo101.practica3.api.DBALabParser;
import grupo101.practica3.core.EntornoDBA;
import grupo101.practica3.grid.modelo.Posicion;
import grupo101.practica3.grid.modelo.TipoObjetivo;
import grupo101.practica3.protocolo.ObjetivoMensaje;
import java.util.List;
import java.util.Optional;

/**
 * Entorno de DBA Lab específico para Rudolph (rol {@code RUDOLPH}).
 * Encapsula el avance secuencial de objetivos ({@code FIRST}/{@code CONFIRM}) y la lectura
 * del sensor {@code grid.rescue.objective}.
 */
public class EntornoRudolph extends EntornoDBA {

    public static final String ROL_RUDOLPH = "RUDOLPH";
    private static final String ACCION_SIGUIENTE = "grid.rescue.next-objective";
    private static final String SENSOR_OBJETIVO = "grid.rescue.objective";

    @Override
    protected String getRoleCode() {
        return ROL_RUDOLPH;
    }

    @Override
    protected List<String> getSensoresRequeridos() {
        return List.of(SENSOR_OBJETIVO);
    }

    @Override
    protected List<String> getAccionesRequeridas() {
        return List.of(ACCION_SIGUIENTE);
    }

    /** Activa en DBA Lab el primer reno de la misión ({@code kind: "FIRST"}). */
    public AccionResultado activarPrimerObjetivo() {
        JsonObject request = new JsonObject();
        request.addProperty("kind", "FIRST");
        return enviarAccion(ACCION_SIGUIENTE, request);
    }

    /** Confirma la recogida de un reno y habilita el siguiente objetivo ({@code kind: "CONFIRM"}). */
    public AccionResultado confirmarRecogida(int objectiveId) {
        JsonObject request = new JsonObject();
        request.addProperty("kind", "CONFIRM");
        request.addProperty("objectiveId", objectiveId);
        return enviarAccion(ACCION_SIGUIENTE, request);
    }

    /** Consulta el sensor {@code grid.rescue.objective} y devuelve el destino activo si no es NONE. */
    public Optional<ObjetivoMensaje> leerObjetivoActual() {
        Optional<ObjetivoMensaje> resultado = Optional.empty();
        Optional<String> lectura = leerSensorActivo(SENSOR_OBJETIVO);

        if (lectura.isPresent()) {
            JsonObject valor = DBALabParser.extraerObjetoValue(lectura.get());
            String kind = DBALabParser.textoOpcional(valor, "kind");

            if (ObjetivoMensaje.TIPO_RENO.equalsIgnoreCase(kind)
                    || ObjetivoMensaje.TIPO_CABANA.equalsIgnoreCase(kind)) {
                TipoObjetivo tipo = ObjetivoMensaje.TIPO_CABANA.equalsIgnoreCase(kind)
                        ? TipoObjetivo.CABANA
                        : TipoObjetivo.RENO;
                Integer id = DBALabParser.enteroOpcional(valor, "id");
                int idEfectivo = id != null ? id : (tipo == TipoObjetivo.CABANA ? 9 : 0);
                int x = valor.get("x").getAsInt();
                int y = valor.get("y").getAsInt();
                resultado = Optional.of(new ObjetivoMensaje(tipo, idEfectivo, new Posicion(x, y)));
            }
        }

        return resultado;
    }
}
