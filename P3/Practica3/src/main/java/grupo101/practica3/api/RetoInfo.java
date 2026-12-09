package grupo101.practica3.api;

import java.util.List;
import java.util.Optional;

/**
 * Información descriptiva de un reto disponible en DBA Lab, incluyendo su tipo de misión
 * y los participantes (roles) descubiertos en el detalle del reto.
 */
public record RetoInfo(
        long id,
        String environmentType,
        String missionType,
        List<String> sensorCodes,
        List<String> actionCodes,
        List<ParticipanteInfo> agents) {

    public static final String ENTORNO_GRID_2D = "GRID_2D";
    public static final String MISION_RESCATE = "RESCUE";

    public RetoInfo {
        if (sensorCodes == null) {
            sensorCodes = List.of();
        } else {
            sensorCodes = List.copyOf(sensorCodes);
        }

        if (actionCodes == null) {
            actionCodes = List.of();
        } else {
            actionCodes = List.copyOf(actionCodes);
        }

        if (agents == null) {
            agents = List.of();
        } else {
            agents = List.copyOf(agents);
        }
    }

    /** Constructor de compatibilidad para listados sin detalle de misión ni participantes. */
    public RetoInfo(long id, String environmentType, List<String> sensorCodes, List<String> actionCodes) {
        this(id, environmentType, null, sensorCodes, actionCodes, List.of());
    }

    /** Indica si el reto corresponde a una misión de rescate en Grid 2D. */
    public boolean esRescate() {
        return ENTORNO_GRID_2D.equalsIgnoreCase(environmentType)
                && MISION_RESCATE.equalsIgnoreCase(missionType);
    }

    /** Busca un participante del reto por su roleCode mediante búsqueda secuencial estructurada. */
    public Optional<ParticipanteInfo> buscarParticipante(String roleCode) {
        ParticipanteInfo encontrado = null;
        int i = 0;

        while (i < agents.size() && encontrado == null) {
            ParticipanteInfo candidato = agents.get(i);
            if (candidato.tieneRol(roleCode)) {
                encontrado = candidato;
            }
            i++;
        }

        return Optional.ofNullable(encontrado);
    }

    /** Obtiene el participante asociado al roleCode o lanza excepción si el reto no lo declara. */
    public ParticipanteInfo obtenerParticipante(String roleCode) {
        Optional<ParticipanteInfo> participante = buscarParticipante(roleCode);
        if (participante.isEmpty()) {
            throw new IllegalStateException(
                    "El reto " + id + " no declara un participante con rol '" + roleCode + "'");
        }
        return participante.get();
    }

    /** Comprueba si el reto declara todos los códigos de rol indicados. */
    public boolean tieneRoles(List<String> rolesRequeridos) {
        boolean todosPresentes = true;
        int i = 0;

        if (rolesRequeridos != null) {
            while (i < rolesRequeridos.size() && todosPresentes) {
                if (buscarParticipante(rolesRequeridos.get(i)).isEmpty()) {
                    todosPresentes = false;
                }
                i++;
            }
        }

        return todosPresentes;
    }
}
