package com.mycompany.practica2modular.termostato.agente;

import com.mycompany.practica2modular.api.ControlRun;
import com.mycompany.practica2modular.core.AgenteBaseDBA;
import com.mycompany.practica2modular.core.EntornoDBA;
import com.mycompany.practica2modular.termostato.entorno.EntornoTermostato;
import com.mycompany.practica2modular.termostato.modelo.LimitesTermostato;
import com.mycompany.practica2modular.termostato.modelo.VistaTermostato;
import jade.core.behaviours.Behaviour;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.function.Consumer;

/**
 * Agente JADE encargado de resolver el reto del Termostato.
 * No conoce ningún detalle ni comando de la API: interactúa exclusivamente
 * con EntornoTermostato y EstrategiaTermostato.
 */
public class AgenteTermostato extends AgenteBaseDBA {

    private final EntornoTermostato entorno;
    private final EstrategiaTermostato estrategia;
    private final List<VistaTermostato.Muestra> historial = new ArrayList<>();

    private LimitesTermostato limites;
    private Double objetivo;
    private Double ultimaTemperatura;
    private Boolean enfriandoVisual;
    private int pasos;
    private String error;

    /** Observador local que puede pasarse como segundo argumento JADE. */
    public interface Observador extends Consumer<VistaTermostato> {
        void terminado();
    }

    public AgenteTermostato() {
        this(new EntornoTermostato(), new EstrategiaTermostato());
    }

    AgenteTermostato(EntornoTermostato entorno, EstrategiaTermostato estrategia) {
        this.entorno = Objects.requireNonNull(entorno);
        this.estrategia = Objects.requireNonNull(estrategia);
    }

    @Override
    protected EntornoDBA getEntorno() {
        return entorno;
    }

    /** Lee y valida una sola vez los límites seguros y la temperatura objetivo del reto. */
    @Override
    protected boolean inicializarEntorno() {
        boolean inicializado = false;
        Optional<LimitesTermostato> lecturaLimites = entorno.leerLimites();

        if (lecturaLimites.isPresent()) {
            limites = lecturaLimites.get();
            System.out.println("Límites del termostato: " + limites);

            Optional<Double> lecturaTarget = entorno.leerTarget();
            if (lecturaTarget.isPresent()) {
                double valorTarget = lecturaTarget.get();
                System.out.println("Target: " + valorTarget);

                if (!limites.esValido() || !Double.isFinite(valorTarget)) {
                    throw new IllegalArgumentException("Límites o temperatura orientativa inválidos");
                }
                objetivo = valorTarget;
                publicar("Leyendo sensores");
                inicializado = true;
            }
        }

        return inicializado;
    }

    /** Crea el comportamiento cíclico que regula la refrigeración en cada turno. */
    @Override
    protected Behaviour crearComportamientoControl() {
        return new ControlTermostatoBehaviour(this, entorno, estrategia, limites, objetivo);
    }

    /** Guarda la lectura y decisión actual en el historial y la envía al visor. */
    void registrarDecisionVisual(double temperatura, boolean enfriar) {
        ultimaTemperatura = temperatura;
        enfriandoVisual = enfriar;
        historial.add(new VistaTermostato.Muestra(temperatura, enfriar));
        publicar("En curso");
    }

    /** Incrementa el contador de pasos aplicados para el visor. */
    void registrarPasoVisual() {
        pasos++;
    }

    /** Guarda el mensaje de error antes de delegar la parada segura en la clase base. */
    @Override
    public void detenerPorError(RuntimeException fallo) {
        error = fallo.getMessage();
        super.detenerPorError(fallo);
    }

    /** Publica el estado final del run y avisa al observador o cierra el contenedor JADE. */
    @Override
    protected void takeDown() {
        ControlRun control = entorno.ultimoControl();
        String estado;
        if (error != null) {
            estado = "Error · " + error;
        } else {
            estado = "Agente detenido";
        }
        if (control != null && control.isTerminal()) {
            estado = control.status() + " · " + control.reasonCode() + " · Run " + control.runId();
        }
        publicar(estado);
        Observador observador = observador();
        if (observador == null) {
            super.takeDown();
        } else {
            observador.terminado();
        }
    }

    /** Envía una instantánea inmutable del estado actual al visor si está conectado. */
    void publicar(String estado) {
        Observador observador = observador();
        if (observador != null) {
            observador.accept(new VistaTermostato(
                    ultimaTemperatura,
                    objetivo,
                    limites,
                    enfriandoVisual,
                    pasos,
                    historial,
                    estado
            ));
        }
    }

    /** Recupera el observador gráfico pasado opcionalmente como segundo argumento JADE. */
    private Observador observador() {
        Observador resultado = null;
        Object[] args = getArguments();
        if (args != null && args.length > 1 && args[1] instanceof Observador observador) {
            resultado = observador;
        }
        return resultado;
    }
}
