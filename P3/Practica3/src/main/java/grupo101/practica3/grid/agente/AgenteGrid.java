package grupo101.practica3.grid.agente;

import grupo101.practica3.api.ControlRun;
import grupo101.practica3.core.AgenteBaseDBA;
import grupo101.practica3.grid.entorno.EntornoGrid;
import grupo101.practica3.grid.modelo.DireccionGrid;
import grupo101.practica3.grid.modelo.Posicion;
import grupo101.practica3.grid.modelo.TipoObjetivo;
import grupo101.practica3.grid.modelo.VistaGrid;
import grupo101.practica3.grid.ui.ObservadorRescate;
import grupo101.practica3.protocolo.ObjetivoMensaje;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.function.Consumer;

/**
 * Agente Buscador (rol {@code PRINCIPAL}). Coordina la misión de rescate con Santa (vía Elfo)
 * y Rudolph, navega hasta los ocho renos y la cabaña reutilizando {@link MapaGrid} y
 * {@link EstrategiaHibridaGrid}, y gestiona el cierre ordenado del sistema.
 */
public class AgenteGrid extends AgenteBaseDBA {

    private static final int UMBRAL_CELDAS_REFRESCO_INMEDIATO = 500;
    private static final long INTERVALO_REFRESCO_UI_MS = 50L;

    private final EntornoGrid entorno;
    private final EstrategiaGrid estrategia;
    private final MapaGrid mapa = new MapaGrid();
    private final List<Posicion> renosRecogidos = new ArrayList<>();

    private ObjetivoMensaje objetivoActual;
    private Posicion ultimaPosicion;
    private Integer energiaVisual;
    private int movimientos;
    private String faseActual = "Esperando convocatoria";
    private String estadoFinal;
    private String error;
    private long ultimoRefrescoUiMs;

    /** Observador local heredado de P2 para compatibilidad con SesionVisorGrid. */
    public interface Observador extends Consumer<VistaGrid> {
        void terminado();
    }

    public AgenteGrid() {
        this(new EntornoGrid(), new EstrategiaHibridaGrid());
    }

    AgenteGrid(EntornoGrid entorno, EstrategiaGrid estrategia) {
        this.entorno = Objects.requireNonNull(entorno);
        this.estrategia = Objects.requireNonNull(estrategia);
    }

    @Override
    protected EntornoGrid getEntorno() {
        return entorno;
    }

    /** Arranca la máquina de estados completa del Buscador. */
    @Override
    protected void iniciarAgente() {
        establecerFase("Esperando convocatoria", "Esperando CFP de Santa");
        addBehaviour(new NavegacionGridBehaviour(this, entorno, estrategia, mapa, getMensajero()));
    }

    /** Fija el destino actual recibido de Rudolph y actualiza fase y visor. */
    void establecerObjetivo(ObjetivoMensaje objetivo) {
        this.objetivoActual = objetivo;
        String fase;
        if (objetivo.esCabana()) {
            fase = "Hacia la cabaña";
        } else {
            fase = "Buscando reno " + (renosRecogidos.size() + 1) + "/8 (id=" + objetivo.id() + ")";
        }
        establecerFase(fase, "Objetivo recibido: " + objetivo.formatear());
        publicar(null, "En curso", true);
    }

    /** Registra la posición de un reno localizado para mostrar el progreso en la UI. */
    void registrarRenoRecogido(Posicion posicion) {
        if (posicion != null) {
            renosRecogidos.add(posicion);
        }
    }

    /** Actualiza la fase actual de la misión, registra hito por consola y notifica a la UI. */
    void establecerFase(String fase, String estado) {
        this.faseActual = fase;
        if (estado != null && !estado.isBlank()) {
            System.out.println("[Buscador] " + fase + " · " + estado);
        } else {
            System.out.println("[Buscador] " + fase);
        }
        ObservadorRescate observador = getObservador();
        if (observador != null) {
            boolean cabanaHabilitada = objetivoActual != null && objetivoActual.esCabana();
            observador.actualizarProgreso(
                    entorno.getRunId(),
                    fase,
                    renosRecogidos.size(),
                    cabanaHabilitada,
                    estado
            );
        }
    }

    /** Guarda un mensaje descriptivo de cierre para mostrarlo en {@link #takeDown()}. */
    void marcarEstadoFinal(String estado) {
        this.estadoFinal = estado;
    }

    /** Actualiza la última posición y energía leídas para reflejarlas en el visor. */
    void actualizarPercepcionVisual(Posicion actual, Integer energia) {
        ultimaPosicion = actual;
        energiaVisual = energia;
    }

    /** Incrementa los pasos y actualiza posición y energía estimada tras aplicar un movimiento. */
    void registrarMovimientoVisual(Posicion nuevaPosicion) {
        movimientos++;
        ultimaPosicion = nuevaPosicion;
        if (energiaVisual != null) {
            energiaVisual--;
        }
    }

    /** Envía una instantánea inmutable del mapa al visor respetando la cadencia para mapas grandes. */
    void publicar(DireccionGrid direccion, String estado, boolean forzar) {
        ObservadorRescate observador = getObservador();
        if (observador != null) {
            long ahora = System.currentTimeMillis();
            boolean debePublicar = forzar
                    || mapa.celdasConocidas() < UMBRAL_CELDAS_REFRESCO_INMEDIATO
                    || (ahora - ultimoRefrescoUiMs) >= INTERVALO_REFRESCO_UI_MS;

            if (debePublicar) {
                ultimoRefrescoUiMs = ahora;
                Posicion posObj = objetivoActual != null ? objetivoActual.posicion() : null;
                TipoObjetivo tipoObj = objetivoActual != null ? objetivoActual.tipo() : TipoObjetivo.NINGUNO;
                Integer idObj = objetivoActual != null ? objetivoActual.id() : null;

                observador.accept(mapa.vista(
                        ultimaPosicion,
                        posObj,
                        tipoObj,
                        idObj,
                        renosRecogidos,
                        movimientos,
                        energiaVisual,
                        direccion,
                        estrategia.modoActual(),
                        faseActual,
                        entorno.getRunId(),
                        estado
                ));
            }
        }
    }

    /** Guarda el mensaje de error antes de delegar la parada segura en la clase base. */
    @Override
    public void detenerPorError(RuntimeException fallo) {
        error = fallo.getMessage();
        super.detenerPorError(fallo);
    }

    /** Publica el estado final del rescate en la UI y delega el cierre controlado en la clase base. */
    @Override
    protected void takeDown() {
        ControlRun control = entorno.ultimoControl();
        String estado;
        if (estadoFinal != null && !estadoFinal.isBlank()) {
            estado = estadoFinal;
        } else if (error != null) {
            estado = "Error · " + error;
        } else if (control != null && control.isTerminal()) {
            estado = control.status() + " · " + control.reasonCode() + " · Run " + control.runId();
        } else {
            estado = "Agente detenido";
        }

        publicar(null, estado, true);
        ObservadorRescate observador = getObservador();
        if (observador != null) {
            boolean cabanaHabilitada = objetivoActual != null && objetivoActual.esCabana();
            observador.actualizarProgreso(
                    entorno.getRunId(),
                    faseActual,
                    renosRecogidos.size(),
                    cabanaHabilitada,
                    estado
            );
        }
        super.takeDown();
    }
}
