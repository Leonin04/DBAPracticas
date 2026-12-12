package grupo101.practica3.core;

import grupo101.practica3.grid.ui.ObservadorRescate;
import grupo101.practica3.protocolo.MensajeroACL;
import jade.core.Agent;

/**
 * Clase base común para los cuatro agentes JADE de la Práctica 3.
 * Prepara la configuración, el {@link MensajeroACL}, el {@link ObservadorRescate} opcional
 * y, en los agentes con acceso a DBA Lab, su {@link EntornoDBA}.
 */
public abstract class AgenteBaseDBA extends Agent {

    private ConfiguracionAgente configuracion;
    private MensajeroACL mensajero;
    private ObservadorRescate observador;

    /** Inicializa la configuración, la mensajería FIPA y el entorno opcional del agente. */
    @Override
    protected final void setup() {
        try {
            configuracion = extraerConfiguracionArgumento();
            observador = configuracion.observador();
            mensajero = new MensajeroACL(this, observador);

            EntornoDBA entorno = getEntorno();
            if (entorno != null && configuracion.reto() != null) {
                entorno.configurar(configuracion.reto(), configuracion.cliente());
            }

            iniciarAgente();
        } catch (RuntimeException e) {
            detenerPorError(e);
        }
    }

    /**
     * Finaliza el agente sin cerrar el contenedor JADE salvo que esté marcado como
     * coordinador de cierre.
     */
    @Override
    protected void takeDown() {
        if (configuracion != null && configuracion.cerrarContenedorAlTerminar()) {
            if (observador != null) {
                observador.terminado();
            } else {
                cerrarContenedorSeguro();
            }
        }
    }

    /** Registra el error, consulta el diagnóstico del run en DBA Lab si aplica y detiene el agente. */
    public void detenerPorError(RuntimeException error) {
        System.err.println("[" + getLocalName() + "] Agente detenido por error: " + error.getMessage());
        error.printStackTrace(System.err);
        EntornoDBA entorno = getEntorno();
        if (entorno != null) {
            entorno.registrarDiagnosticoError();
        }
        doDelete();
    }

    /** Devuelve la configuración recibida al arrancar el agente. */
    protected ConfiguracionAgente getConfiguracion() {
        return configuracion;
    }

    /** Devuelve la fachada de mensajería FIPA asociada a este agente. */
    protected MensajeroACL getMensajero() {
        return mensajero;
    }

    /** Devuelve el observador UI opcional asociado a este agente (puede ser null). */
    protected ObservadorRescate getObservador() {
        return observador;
    }

    /**
     * Devuelve el entorno DBA Lab del agente, o null si no interactúa con el laboratorio (p. ej. Elfo).
     */
    protected EntornoDBA getEntorno() {
        return null;
    }

    /** Registra los comportamientos JADE específicos del agente tras inicializar configuración y entorno. */
    protected abstract void iniciarAgente();

    /** Extrae la {@link ConfiguracionAgente} del primer argumento JADE o devuelve una vacía. */
    private ConfiguracionAgente extraerConfiguracionArgumento() {
        ConfiguracionAgente resultado = new ConfiguracionAgente(null, null, null, false);
        Object[] args = getArguments();

        if (args != null && args.length > 0 && args[0] instanceof ConfiguracionAgente cfg) {
            resultado = cfg;
        }

        return resultado;
    }

    /** Cierra el contenedor JADE en modo consola capturando excepciones de parada. */
    private void cerrarContenedorSeguro() {
        try {
            getContainerController().kill();
        } catch (jade.wrapper.StaleProxyException e) {
            System.err.println("No se pudo cerrar el contenedor JADE: " + e.getMessage());
        }
    }
}
