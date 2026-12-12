package grupo101.practica3.santa;

import grupo101.practica3.api.AccionResultado;
import grupo101.practica3.core.EntornoDBA;
import java.util.List;

/**
 * Entorno de DBA Lab específico para Santa Claus (rol {@code SANTA}).
 * Encapsula la validación del candidato y la comprobación final de la entrega en la cabaña.
 */
public class EntornoSanta extends EntornoDBA {

    public static final String ROL_SANTA = "SANTA";
    private static final String ACCION_VALIDAR = "grid.rescue.validate";
    private static final String ACCION_ENTREGAR = "grid.rescue.deliver";

    @Override
    protected String getRoleCode() {
        return ROL_SANTA;
    }

    @Override
    protected List<String> getSensoresRequeridos() {
        return List.of();
    }

    @Override
    protected List<String> getAccionesRequeridas() {
        return List.of(ACCION_VALIDAR, ACCION_ENTREGAR);
    }

    /** Ejecuta la acción de validación del candidato tras iniciar el run. */
    public AccionResultado validarCandidato() {
        return enviarAccion(ACCION_VALIDAR);
    }

    /** Ejecuta la comprobación oficial de entrega en la cabaña de Santa. */
    public AccionResultado comprobarEntrega() {
        return enviarAccion(ACCION_ENTREGAR);
    }
}
