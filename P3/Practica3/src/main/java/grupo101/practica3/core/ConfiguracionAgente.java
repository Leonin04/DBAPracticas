package grupo101.practica3.core;

import grupo101.practica3.api.DBALabClient;
import grupo101.practica3.api.RetoInfo;
import grupo101.practica3.grid.ui.ObservadorRescate;

/**
 * Configuración compartida entregada a los agentes JADE mediante sus argumentos de inicio.
 */
public record ConfiguracionAgente(
        RetoInfo reto,
        DBALabClient cliente,
        ObservadorRescate observador,
        boolean cerrarContenedorAlTerminar) {

    /** Crea la configuración estándar de un agente secundario que no cierra el contenedor al morir. */
    public static ConfiguracionAgente paraAgente(
            RetoInfo reto,
            DBALabClient cliente,
            ObservadorRescate observador) {
        return new ConfiguracionAgente(reto, cliente, observador, false);
    }

    /** Crea la configuración del agente coordinador, indicando si debe cerrar el contenedor al terminar. */
    public static ConfiguracionAgente paraCoordinador(
            RetoInfo reto,
            DBALabClient cliente,
            ObservadorRescate observador,
            boolean cerrarContenedorAlTerminar) {
        return new ConfiguracionAgente(reto, cliente, observador, cerrarContenedorAlTerminar);
    }
}
