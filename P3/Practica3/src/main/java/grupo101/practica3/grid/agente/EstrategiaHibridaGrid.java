package grupo101.practica3.grid.agente;

import grupo101.practica3.grid.modelo.DireccionGrid;
import grupo101.practica3.grid.modelo.ObstaculosAdyacentes;
import grupo101.practica3.grid.modelo.Posicion;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;

/**
 * Combina avance por Manhattan, seguimiento Bug0 y exploración por fronteras con caché
 * de rutas BFS para escalar en mapas grandes (M2 y M3) y múltiples destinos consecutivos.
 */
public final class EstrategiaHibridaGrid implements EstrategiaGrid {

    private final Set<ContactoGrid> bloqueos = new HashSet<>();
    private final Set<ContactoGrid> estadosRodeo = new HashSet<>();
    private final Deque<DireccionGrid> colaRuta = new ArrayDeque<>();
    private Posicion destinoRuta;
    private Posicion posicionEsperada;
    private Posicion frontera;
    private DireccionGrid rumbo;
    private boolean manoIzquierda;
    private int distanciaContacto;
    private int pasosRodeo;
    private String modo = "Avance directo";

    @Override
    public String modoActual() {
        return modo;
    }

    /**
     * Reinicia el estado de rodeo, bloqueos, frontera y caché de ruta al cambiar de objetivo
     * sin perder el conocimiento acumulado en {@link MapaGrid}.
     */
    @Override
    public void reiniciarParaNuevoObjetivo() {
        bloqueos.clear();
        estadosRodeo.clear();
        limpiarRutaCacheada();
        frontera = null;
        rumbo = null;
        manoIzquierda = false;
        distanciaContacto = 0;
        pasosRodeo = 0;
        modo = "Avance directo";
    }

    /**
     * Decide el siguiente paso priorizando: ruta BFS cacheada/calculada cuando la meta es libre,
     * continuación hacia la frontera activa, avance directo / rodeo Bug0 en O(1) y, como respaldo,
     * cálculo BFS de la mejor frontera.
     */
    @Override
    public Optional<DireccionGrid> decidirMovimiento(Posicion actual, Posicion objetivo,
            ObstaculosAdyacentes adyacentes, MapaGrid mapa, int energiaRestante) {

        Optional<DireccionGrid> resultado = Optional.empty();
        modo = "Sin movimiento viable";
        int distancia = distanciaManhattan(actual, objetivo);

        if (distancia > 0 && distancia <= energiaRestante) {
            boolean decidido = false;

            if (mapa.esLibre(objetivo)) {
                resultado = pasoHaciaDestinoConocido(actual, objetivo, adyacentes, mapa, energiaRestante);
                if (resultado.isPresent()) {
                    modo = "Ruta conocida · BFS";
                    decidido = true;
                }
            }

            if (!decidido && frontera != null) {
                if (mapa.esFrontera(frontera)) {
                    int maxPasosFrontera = energiaRestante - distanciaManhattan(frontera, objetivo);
                    if (maxPasosFrontera > 0) {
                        resultado = pasoHaciaDestinoConocido(actual, frontera, adyacentes, mapa, maxPasosFrontera);
                        if (resultado.isPresent()) {
                            modo = "Exploración · BFS";
                            decidido = true;
                        }
                    }
                } else if (!frontera.equals(actual) || buscarAvanceDirecto(actual, objetivo, adyacentes, mapa) == null) {
                    resultado = buscarMejorFrontera(actual, objetivo, mapa, energiaRestante);
                    decidido = true;
                } else {
                    frontera = null;
                    limpiarRutaCacheada();
                }
            }

            if (!decidido) {
                limpiarRutaCacheada();
                resultado = decidirAvanceORodeo(actual, objetivo, adyacentes, mapa, energiaRestante, distancia);
                if (resultado.isEmpty()) {
                    resultado = buscarMejorFrontera(actual, objetivo, mapa, energiaRestante);
                }
            }
        } else {
            limpiarRutaCacheada();
        }

        return resultado;
    }

    /**
     * Obtiene el siguiente paso hacia un destino conocido reutilizando {@code colaRuta} si sigue
     * siendo válida o calculando un camino BFS directo con parada temprana.
     */
    private Optional<DireccionGrid> pasoHaciaDestinoConocido(Posicion actual, Posicion destino,
            ObstaculosAdyacentes adyacentes, MapaGrid mapa, int energiaMaximaRuta) {

        Optional<DireccionGrid> paso = consumirPasoCacheado(actual, destino, adyacentes, energiaMaximaRuta);

        if (paso.isEmpty()) {
            Optional<Deque<DireccionGrid>> camino = BusquedaGrid.calcularCaminoBFS(actual, destino, mapa);
            if (camino.isPresent() && !camino.get().isEmpty() && camino.get().size() <= energiaMaximaRuta) {
                cargarRutaDesde(actual, destino, camino.get());
                paso = consumirPasoCacheado(actual, destino, adyacentes, energiaMaximaRuta);
            } else {
                limpiarRutaCacheada();
            }
        }

        return paso;
    }

    /**
     * Extrae el primer paso de {@code colaRuta} si corresponde a la posición y destino esperados,
     * cabe en la energía disponible y no está bloqueado por los bumpers.
     */
    private Optional<DireccionGrid> consumirPasoCacheado(Posicion actual, Posicion destinoEsperado,
            ObstaculosAdyacentes adyacentes, int energiaMaximaRuta) {

        Optional<DireccionGrid> paso = Optional.empty();
        boolean cacheValida = destinoEsperado.equals(destinoRuta)
                && actual.equals(posicionEsperada)
                && !colaRuta.isEmpty()
                && colaRuta.size() <= energiaMaximaRuta
                && !adyacentes.bloquea(colaRuta.peekFirst());

        if (cacheValida) {
            DireccionGrid elegido = colaRuta.removeFirst();
            posicionEsperada = elegido.desde(actual);
            if (colaRuta.isEmpty()) {
                destinoRuta = null;
                posicionEsperada = null;
            }
            paso = Optional.of(elegido);
        } else {
            limpiarRutaCacheada();
        }

        return paso;
    }

    /** Registra un camino completo y la posición actual exacta esperada para el primer paso. */
    private void cargarRutaDesde(Posicion actual, Posicion destino, Deque<DireccionGrid> camino) {
        colaRuta.clear();
        colaRuta.addAll(camino);
        destinoRuta = destino;
        posicionEsperada = actual;
    }

    /** Limpia por completo la ruta cacheada. */
    private void limpiarRutaCacheada() {
        colaRuta.clear();
        destinoRuta = null;
        posicionEsperada = null;
    }

    /**
     * Aplica avance directo si no está rodeando; si ya está en rodeo Bug0, comprueba si puede
     * salir hacia la meta o sigue bordeando el muro mientras no repita (posición, rumbo).
     */
    private Optional<DireccionGrid> decidirAvanceORodeo(Posicion actual, Posicion objetivo,
            ObstaculosAdyacentes adyacentes, MapaGrid mapa, int energiaRestante, int distancia) {
        Optional<DireccionGrid> resultado = Optional.empty();
        DireccionGrid avance = buscarAvanceDirecto(actual, objetivo, adyacentes, mapa);

        if (rumbo == null) {
            if (avance != null) {
                modo = "Avance directo";
                resultado = Optional.of(avance);
            } else {
                var salida = iniciarRodeo(actual, objetivo, adyacentes, mapa);
                if (salida.isPresent() && tengoEnergiaSuficiente(salida.get(), actual, objetivo, energiaRestante)) {
                    modo = descripcionRodeo();
                    resultado = salida;
                }
            }
        } else {
            DireccionGrid lateral = manoIzquierda ? rumbo.izquierda() : rumbo.derecha();
            if (pasosRodeo >= 2 && !adyacentes.bloquea(lateral) && distancia < distanciaContacto && avance != null) {
                rumbo = null;
                modo = "Avance directo";
                resultado = Optional.of(avance);
            } else if (estadosRodeo.add(new ContactoGrid(actual, rumbo))) {
                var orden = List.of(lateral, rumbo, lateral.opuesta(), rumbo.opuesta());
                boolean primeraLibreEvaluada = false;
                int i = 0;

                while (i < orden.size() && !primeraLibreEvaluada) {
                    DireccionGrid direccion = orden.get(i);
                    if (!adyacentes.bloquea(direccion)) {
                        primeraLibreEvaluada = true;
                        if (tengoEnergiaSuficiente(direccion, actual, objetivo, energiaRestante)) {
                            rumbo = direccion;
                            pasosRodeo++;
                            modo = descripcionRodeo();
                            resultado = Optional.of(direccion);
                        }
                    }
                    i++;
                }
            }
        }

        return resultado;
    }

    /**
     * Inicia un rodeo Bug0 al chocar contra un bloqueo no repetido: fija la dirección de intención,
     * elige si rodear por la izquierda, derecha o marcha atrás y asigna la mano de seguimiento.
     */
    private Optional<DireccionGrid> iniciarRodeo(Posicion actual, Posicion objetivo,
            ObstaculosAdyacentes adyacentes, MapaGrid mapa) {
        Optional<DireccionGrid> resultado = Optional.empty();
        DireccionGrid[] direcciones = DireccionGrid.values();
        DireccionGrid intencion = null;
        distanciaContacto = distanciaManhattan(actual, objetivo);
        int i = 0;

        while (i < direcciones.length && intencion == null) {
            if (distanciaManhattan(direcciones[i].desde(actual), objetivo) < distanciaContacto) {
                intencion = direcciones[i];
            }
            i++;
        }

        var contacto = new ContactoGrid(actual, intencion);
        if (bloqueos.add(contacto)) {
            DireccionGrid izquierda = intencion.izquierda();
            DireccionGrid derecha = intencion.derecha();
            boolean rumboElegido = true;

            if (prefiereGiroIzquierdo(actual, objetivo, adyacentes, mapa, izquierda, derecha)) {
                rumbo = izquierda;
                manoIzquierda = false;
            } else if (!adyacentes.bloquea(derecha)) {
                rumbo = derecha;
                manoIzquierda = true;
            } else if (!adyacentes.bloquea(intencion.opuesta())) {
                rumbo = intencion.opuesta();
                manoIzquierda = true;
            } else {
                rumboElegido = false;
            }

            if (rumboElegido) {
                estadosRodeo.clear();
                pasosRodeo = 1;
                resultado = Optional.of(rumbo);
            }
        }

        return resultado;
    }

    /**
     * Selecciona entre las celdas frontera alcanzables por BFS la de menor cota
     * (pasos BFS + Manhattan al objetivo) y cachea el camino completo hacia ella.
     */
    private Optional<DireccionGrid> buscarMejorFrontera(Posicion actual, Posicion objetivo,
            MapaGrid mapa, int energia) {
        Optional<DireccionGrid> resultado = Optional.empty();
        rumbo = null;
        frontera = null;
        limpiarRutaCacheada();

        BusquedaGrid.ResultadoBFS bfs = BusquedaGrid.explorarBFS(actual, mapa);
        RutaGrid mejorRuta = null;
        long mejorCoste = Long.MAX_VALUE;

        for (var entrada : bfs.rutas().entrySet()) {
            Posicion candidata = entrada.getKey();
            RutaGrid ruta = entrada.getValue();
            if (mapa.esFrontera(candidata) && tengoEnergiaSuficiente(ruta, candidata, objetivo, energia)) {
                long coste = (long) ruta.pasos() + distanciaManhattan(candidata, objetivo);
                if (coste < mejorCoste || (coste == mejorCoste && ruta.pasos() < mejorRuta.pasos())) {
                    frontera = candidata;
                    mejorRuta = ruta;
                    mejorCoste = coste;
                }
            }
        }

        if (mejorRuta != null && frontera != null) {
            Deque<DireccionGrid> camino = BusquedaGrid.reconstruirCamino(actual, frontera, bfs.padres());
            cargarRutaDesde(actual, frontera, camino);
            DireccionGrid primerPaso = colaRuta.removeFirst();
            posicionEsperada = primerPaso.desde(actual);
            if (colaRuta.isEmpty()) {
                destinoRuta = null;
                posicionEsperada = null;
            }
            modo = "Exploración · BFS";
            resultado = Optional.of(primerPaso);
        }

        return resultado;
    }

    /** Devuelve la etiqueta descriptiva del rodeo según la mano usada para seguir el muro. */
    private String descripcionRodeo() {
        return manoIzquierda ? "Rodeo · mano izquierda" : "Rodeo · mano derecha";
    }

    /**
     * Decide si al empezar un rodeo conviene girar a la izquierda antes que a la derecha,
     * priorizando salida única, celda no visitada y menor distancia Manhattan a la meta.
     */
    private static boolean prefiereGiroIzquierdo(Posicion actual, Posicion objetivo,
            ObstaculosAdyacentes adyacentes, MapaGrid mapa,
            DireccionGrid izquierda, DireccionGrid derecha) {
        boolean prefiere = false;
        if (!adyacentes.bloquea(izquierda)) {
            if (adyacentes.bloquea(derecha)) {
                prefiere = true;
            } else {
                Posicion posIzquierda = izquierda.desde(actual);
                Posicion posDerecha = derecha.desde(actual);
                boolean izquierdaNueva = mapa.getVisitas(posIzquierda) == 0;
                boolean derechaNueva = mapa.getVisitas(posDerecha) == 0;
                if (izquierdaNueva && !derechaNueva) {
                    prefiere = true;
                } else if (izquierdaNueva == derechaNueva
                        && distanciaManhattan(posIzquierda, objetivo) < distanciaManhattan(posDerecha, objetivo)) {
                    prefiere = true;
                }
            }
        }
        return prefiere;
    }

    /** Busca la primera dirección libre hacia una celda no visitada que reduzca la distancia Manhattan. */
    private static DireccionGrid buscarAvanceDirecto(Posicion actual, Posicion objetivo,
            ObstaculosAdyacentes adyacentes, MapaGrid mapa) {
        DireccionGrid resultado = null;
        DireccionGrid[] direcciones = DireccionGrid.values();
        int distanciaActual = distanciaManhattan(actual, objetivo);
        int i = 0;

        while (i < direcciones.length && resultado == null) {
            DireccionGrid direccion = direcciones[i];
            Posicion vecina = direccion.desde(actual);
            if (!adyacentes.bloquea(direccion) && mapa.getVisitas(vecina) == 0
                    && distanciaManhattan(vecina, objetivo) < distanciaActual) {
                resultado = direccion;
            }
            i++;
        }

        return resultado;
    }

    /** Comprueba si la energía restante cubre los pasos de la ruta más la cota Manhattan al objetivo. */
    private static boolean tengoEnergiaSuficiente(RutaGrid ruta, Posicion destino, Posicion objetivo, int energia) {
        return ruta != null && ruta.pasos() > 0 && (long) ruta.pasos() + distanciaManhattan(destino, objetivo) <= energia;
    }

    /** Comprueba si tras dar un paso en la dirección elegida queda energía para llegar por Manhattan. */
    private static boolean tengoEnergiaSuficiente(DireccionGrid direccion, Posicion actual, Posicion objetivo, int energia) {
        return 1L + distanciaManhattan(direccion.desde(actual), objetivo) <= energia;
    }

    /** Calcula la distancia Manhattan entre dos posiciones del tablero. */
    private static int distanciaManhattan(Posicion actual, Posicion objetivo) {
        return actual.calcularManhattan(objetivo.x(), objetivo.y());
    }
}
