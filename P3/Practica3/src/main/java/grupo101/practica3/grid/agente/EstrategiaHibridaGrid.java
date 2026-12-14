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
 * Combina avance directo pegado a la línea M, rodeo Bug2 inteligente y atajos/desatascos
 * por fronteras con caché de rutas BFS para escalar en mapas grandes con energía finita.
 */
public final class EstrategiaHibridaGrid implements EstrategiaGrid {

    private static final int UMBRAL_CELDAS_ATAJO_INICIAL = 20;
    private static final int MIN_MEJORA_ATAJO_INICIAL = 4;
    private static final int ALCANCE_SONDEO_MAPA = 24;
    private static final double TOLERANCIA_LINEA_M = 0.75;

    private final Set<Posicion> visitadasEnObjetivo = new HashSet<>();
    private final Set<ContactoGrid> bloqueos = new HashSet<>();
    private final Set<ContactoGrid> estadosRodeo = new HashSet<>();
    private final Deque<DireccionGrid> colaRuta = new ArrayDeque<>();
    private Posicion inicioObjetivo;
    private boolean pendienteAtajoInicial = true;
    private Posicion destinoRuta;
    private Posicion posicionEsperada;
    private Posicion frontera;
    private DireccionGrid rumbo;
    private boolean manoIzquierda;
    private int distanciaContacto;
    private int pasosRodeo;
    private String modo = "Avance directo";

    private record ResultadoSondeo(int distanciaApertura, int distanciaTope) {
    }

    @Override
    public String modoActual() {
        return modo;
    }

    /**
     * Reinicia el estado del objetivo (visitas locales, línea M, rodeos, bloqueos, frontera
     * y caché de ruta) sin perder el conocimiento acumulado en {@link MapaGrid}.
     */
    @Override
    public void reiniciarParaNuevoObjetivo() {
        visitadasEnObjetivo.clear();
        bloqueos.clear();
        estadosRodeo.clear();
        limpiarRutaCacheada();
        inicioObjetivo = null;
        pendienteAtajoInicial = true;
        frontera = null;
        rumbo = null;
        manoIzquierda = false;
        distanciaContacto = 0;
        pasosRodeo = 0;
        modo = "Avance directo";
    }

    /**
     * Decide el siguiente paso priorizando: ruta BFS si la meta es conocida, atajo inicial BFS
     * sin desvío al cambiar de objetivo, continuación hacia frontera activa, avance directo
     * siguiendo la línea M / rodeo Bug2 inteligente y, solo ante atasco, búsqueda BFS de frontera.
     */
    @Override
    public Optional<DireccionGrid> decidirMovimiento(Posicion actual, Posicion objetivo,
            ObstaculosAdyacentes adyacentes, MapaGrid mapa, int energiaRestante) {

        visitadasEnObjetivo.add(actual);
        if (inicioObjetivo == null) {
            inicioObjetivo = actual;
        }

        Optional<DireccionGrid> resultado = Optional.empty();
        modo = "Sin movimiento viable";
        int distancia = distanciaManhattan(actual, objetivo);

        if (distancia > 0 && distancia <= energiaRestante) {
            boolean decidido = false;

            if (mapa.esLibre(objetivo)) {
                pendienteAtajoInicial = false;
                resultado = pasoHaciaDestinoConocido(actual, objetivo, adyacentes, mapa, energiaRestante);
                if (resultado.isPresent()) {
                    rumbo = null;
                    frontera = null;
                    modo = "Ruta conocida · BFS";
                    decidido = true;
                }
            }

            if (!decidido && pendienteAtajoInicial) {
                pendienteAtajoInicial = false;
                if (frontera == null && mapa.celdasConocidas() >= UMBRAL_CELDAS_ATAJO_INICIAL) {
                    resultado = buscarAtajoInicialBFS(actual, objetivo, adyacentes, mapa, energiaRestante, distancia);
                    if (resultado.isPresent()) {
                        modo = "Atajo conocido · BFS";
                        decidido = true;
                    }
                }
            }

            if (!decidido && frontera != null) {
                if (mapa.esFrontera(frontera) && !frontera.equals(actual)) {
                    int maxPasosFrontera = energiaRestante - distanciaManhattan(frontera, objetivo);
                    if (maxPasosFrontera > 0) {
                        resultado = pasoHaciaDestinoConocido(actual, frontera, adyacentes, mapa, maxPasosFrontera);
                        if (resultado.isPresent()) {
                            modo = "Exploración · BFS";
                            decidido = true;
                        }
                    }
                }
                if (!decidido) {
                    frontera = null;
                    limpiarRutaCacheada();
                }
            }

            if (!decidido) {
                limpiarRutaCacheada();
                resultado = decidirAvanceOBug2(actual, objetivo, adyacentes, mapa, energiaRestante, distancia);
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
     * Busca al cambiar de objetivo una frontera ya alcanzable por BFS sin desvío respecto
     * a Manhattan que acerque al destino en al menos {@value #MIN_MEJORA_ATAJO_INICIAL} celdas.
     */
    private Optional<DireccionGrid> buscarAtajoInicialBFS(Posicion actual, Posicion objetivo,
            ObstaculosAdyacentes adyacentes, MapaGrid mapa, int energiaRestante, int distanciaActual) {

        Optional<DireccionGrid> paso = Optional.empty();
        int radioMaximo = Math.min(energiaRestante, distanciaActual);
        BusquedaGrid.ResultadoBFS bfs = BusquedaGrid.explorarBFS(actual, mapa, radioMaximo);
        Posicion mejorCandidata = null;
        int mejorDistanciaObjetivo = Integer.MAX_VALUE;
        int mejoresPasos = Integer.MAX_VALUE;

        for (var entrada : bfs.rutas().entrySet()) {
            Posicion candidata = entrada.getKey();
            RutaGrid ruta = entrada.getValue();
            if (mapa.esFrontera(candidata) && tengoEnergiaSuficiente(ruta, candidata, objetivo, energiaRestante)) {
                int distCandidata = distanciaManhattan(candidata, objetivo);
                boolean sinDesvio = (long) ruta.pasos() + distCandidata <= distanciaActual;
                boolean mejoraSuficiente = distanciaActual - distCandidata >= MIN_MEJORA_ATAJO_INICIAL;
                if (sinDesvio && mejoraSuficiente && (distCandidata < mejorDistanciaObjetivo
                        || (distCandidata == mejorDistanciaObjetivo && ruta.pasos() < mejoresPasos))) {
                    mejorCandidata = candidata;
                    mejorDistanciaObjetivo = distCandidata;
                    mejoresPasos = ruta.pasos();
                }
            }
        }

        if (mejorCandidata != null) {
            Deque<DireccionGrid> camino = BusquedaGrid.reconstruirCamino(actual, mejorCandidata, bfs.padres());
            cargarRutaDesde(actual, mejorCandidata, camino);
            paso = consumirPasoCacheado(actual, mejorCandidata, adyacentes, energiaRestante);
            if (paso.isPresent() && destinoRuta != null) {
                frontera = mejorCandidata;
            }
        }

        return paso;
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
     * Aplica avance directo por la línea M si no está rodeando; si ya está en rodeo Bug2,
     * sale al cruzar la línea M más cerca del objetivo o al liberar una esquina convexa,
     * o continúa bordeando el muro mientras no repita (posición, rumbo).
     */
    private Optional<DireccionGrid> decidirAvanceOBug2(Posicion actual, Posicion objetivo,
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
            boolean cruceLineaM = pasosRodeo >= 2 && distancia < distanciaContacto
                    && avance != null && enLineaM(actual, objetivo);
            boolean salidaEsquina = pasosRodeo >= 2 && distancia < distanciaContacto
                    && avance != null && !adyacentes.bloquea(lateral) && !avance.equals(lateral);

            if (cruceLineaM || salidaEsquina) {
                rumbo = null;
                modo = cruceLineaM ? "Avance directo · Línea M" : "Avance directo";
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
     * Inicia un rodeo Bug2 al chocar contra un muro real en dirección hacia la meta:
     * prioriza el eje dominante bloqueado, elige izquierda/derecha con sondeo en {@link MapaGrid}
     * y geometría hacia el objetivo, y asigna la mano de seguimiento.
     */
    private Optional<DireccionGrid> iniciarRodeo(Posicion actual, Posicion objetivo,
            ObstaculosAdyacentes adyacentes, MapaGrid mapa) {
        Optional<DireccionGrid> resultado = Optional.empty();
        DireccionGrid intencion = buscarIntencionBloqueada(actual, objetivo, adyacentes);

        if (intencion != null) {
            var contacto = new ContactoGrid(actual, intencion);
            if (bloqueos.add(contacto)) {
                distanciaContacto = distanciaManhattan(actual, objetivo);
                DireccionGrid izquierda = intencion.izquierda();
                DireccionGrid derecha = intencion.derecha();
                boolean rumboElegido = true;

                if (prefiereGiroIzquierdo(actual, objetivo, intencion, adyacentes, mapa, izquierda, derecha)) {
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
        }

        return resultado;
    }

    /**
     * Selecciona entre las celdas frontera alcanzables por BFS (acotado a la energía restante)
     * la de menor cota {@code pasos BFS + Manhattan al objetivo} y cachea el camino hacia ella.
     */
    private Optional<DireccionGrid> buscarMejorFrontera(Posicion actual, Posicion objetivo,
            MapaGrid mapa, int energia) {
        Optional<DireccionGrid> resultado = Optional.empty();
        rumbo = null;
        frontera = null;
        limpiarRutaCacheada();

        BusquedaGrid.ResultadoBFS bfs = BusquedaGrid.explorarBFS(actual, mapa, energia);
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
            if (!colaRuta.isEmpty()) {
                DireccionGrid primerPaso = colaRuta.removeFirst();
                posicionEsperada = primerPaso.desde(actual);
                if (colaRuta.isEmpty()) {
                    destinoRuta = null;
                    posicionEsperada = null;
                }
                modo = "Exploración · BFS";
                resultado = Optional.of(primerPaso);
            }
        }

        return resultado;
    }

    /** Devuelve la etiqueta descriptiva del rodeo según la mano usada para seguir el muro. */
    private String descripcionRodeo() {
        return manoIzquierda ? "Bug2 · mano izquierda" : "Bug2 · mano derecha";
    }

    /**
     * Decide si al empezar un rodeo Bug2 conviene girar a la izquierda antes que a la derecha,
     * combinando salida única, sondeo de obstáculos/aperturas en {@link MapaGrid}, distancia al
     * objetivo y visitas locales en el objetivo actual.
     */
    private boolean prefiereGiroIzquierdo(Posicion actual, Posicion objetivo, DireccionGrid intencion,
            ObstaculosAdyacentes adyacentes, MapaGrid mapa,
            DireccionGrid izquierda, DireccionGrid derecha) {
        boolean prefiere = false;
        if (!adyacentes.bloquea(izquierda)) {
            if (adyacentes.bloquea(derecha)) {
                prefiere = true;
            } else {
                ResultadoSondeo sondeoIzq = sondearLadoEnMapa(actual, izquierda, intencion, mapa);
                ResultadoSondeo sondeoDer = sondearLadoEnMapa(actual, derecha, intencion, mapa);

                if (sondeoIzq.distanciaApertura() != sondeoDer.distanciaApertura()) {
                    prefiere = sondeoIzq.distanciaApertura() < sondeoDer.distanciaApertura();
                } else if (sondeoIzq.distanciaTope() != sondeoDer.distanciaTope()) {
                    prefiere = sondeoIzq.distanciaTope() > sondeoDer.distanciaTope();
                } else {
                    int distIzq = distanciaManhattan(izquierda.desde(actual), objetivo);
                    int distDer = distanciaManhattan(derecha.desde(actual), objetivo);
                    if (distIzq != distDer) {
                        prefiere = distIzq < distDer;
                    } else {
                        boolean izqNueva = !visitadasEnObjetivo.contains(izquierda.desde(actual));
                        boolean derNueva = !visitadasEnObjetivo.contains(derecha.desde(actual));
                        prefiere = izqNueva && !derNueva;
                    }
                }
            }
        }
        return prefiere;
    }

    /** Sondea hasta {@value #ALCANCE_SONDEO_MAPA} celdas en {@link MapaGrid} buscando una apertura o tope. */
    private static ResultadoSondeo sondearLadoEnMapa(Posicion origen, DireccionGrid lado,
            DireccionGrid intencion, MapaGrid mapa) {
        int distanciaApertura = Integer.MAX_VALUE;
        int distanciaTope = ALCANCE_SONDEO_MAPA + 1;
        Posicion cursor = origen;
        boolean continuar = true;
        int paso = 1;

        while (paso <= ALCANCE_SONDEO_MAPA && continuar) {
            cursor = lado.desde(cursor);
            if (mapa.esObstaculo(cursor)) {
                distanciaTope = paso;
                continuar = false;
            } else if (!mapa.esLibre(cursor)) {
                continuar = false;
            } else if (mapa.esLibre(intencion.desde(cursor))) {
                distanciaApertura = paso;
                continuar = false;
            }
            paso++;
        }

        return new ResultadoSondeo(distanciaApertura, distanciaTope);
    }

    /** Busca la dirección reductora realmente bloqueada por muro, priorizando el eje dominante. */
    private static DireccionGrid buscarIntencionBloqueada(Posicion actual, Posicion objetivo,
            ObstaculosAdyacentes adyacentes) {
        int dx = objetivo.x() - actual.x();
        int dy = objetivo.y() - actual.y();
        DireccionGrid dirX = dx > 0 ? DireccionGrid.ESTE : (dx < 0 ? DireccionGrid.OESTE : null);
        DireccionGrid dirY = dy > 0 ? DireccionGrid.SUR : (dy < 0 ? DireccionGrid.NORTE : null);
        DireccionGrid primera = Math.abs(dx) >= Math.abs(dy) ? dirX : dirY;
        DireccionGrid segunda = Math.abs(dx) >= Math.abs(dy) ? dirY : dirX;

        DireccionGrid resultado = null;
        if (primera != null && adyacentes.bloquea(primera)) {
            resultado = primera;
        } else if (segunda != null && adyacentes.bloquea(segunda)) {
            resultado = segunda;
        }
        return resultado;
    }

    /** Busca una dirección libre y no visitada en este objetivo que reduzca Manhattan siguiendo la línea M. */
    private DireccionGrid buscarAvanceDirecto(Posicion actual, Posicion objetivo,
            ObstaculosAdyacentes adyacentes, MapaGrid mapa) {
        int dx = objetivo.x() - actual.x();
        int dy = objetivo.y() - actual.y();
        DireccionGrid dirX = dx > 0 ? DireccionGrid.ESTE : (dx < 0 ? DireccionGrid.OESTE : null);
        DireccionGrid dirY = dy > 0 ? DireccionGrid.SUR : (dy < 0 ? DireccionGrid.NORTE : null);
        boolean validoX = esAvanceValido(dirX, actual, adyacentes);
        boolean validoY = esAvanceValido(dirY, actual, adyacentes);

        DireccionGrid resultado = null;
        if (validoX && validoY) {
            resultado = elegirMejorEjeLineaM(actual, objetivo, dirX, dirY, Math.abs(dx), Math.abs(dy), mapa);
        } else if (validoX) {
            resultado = dirX;
        } else if (validoY) {
            resultado = dirY;
        }

        return resultado;
    }

    /** Comprueba si una dirección cardinal está libre de bumpers y no se pisó en el objetivo actual. */
    private boolean esAvanceValido(DireccionGrid direccion, Posicion actual, ObstaculosAdyacentes adyacentes) {
        return direccion != null && !adyacentes.bloquea(direccion)
                && !visitadasEnObjetivo.contains(direccion.desde(actual));
    }

    /** Elige entre X e Y manteniendo el agente pegado a la línea M y evitando muros conocidos delante. */
    private DireccionGrid elegirMejorEjeLineaM(Posicion actual, Posicion objetivo,
            DireccionGrid dirX, DireccionGrid dirY, int absDx, int absDy, MapaGrid mapa) {
        Posicion sigX = dirX.desde(actual);
        Posicion sigY = dirY.desde(actual);
        long cruzX = calcularProductoCruzLineaM(sigX, objetivo);
        long cruzY = calcularProductoCruzLineaM(sigY, objetivo);

        DireccionGrid elegido;
        if (cruzX < cruzY) {
            elegido = dirX;
        } else if (cruzY < cruzX) {
            elegido = dirY;
        } else {
            boolean libreDelanteX = !mapa.esObstaculo(dirX.desde(sigX));
            boolean libreDelanteY = !mapa.esObstaculo(dirY.desde(sigY));
            if (libreDelanteX != libreDelanteY) {
                elegido = libreDelanteX ? dirX : dirY;
            } else {
                elegido = absDx >= absDy ? dirX : dirY;
            }
        }
        return elegido;
    }

    /** Comprueba si {@code pos} cae sobre el segmento {@code inicioObjetivo -> objetivo}. */
    private boolean enLineaM(Posicion pos, Posicion objetivo) {
        boolean enSegmento = false;
        if (inicioObjetivo != null && objetivo != null && pos != null) {
            int minX = Math.min(inicioObjetivo.x(), objetivo.x());
            int maxX = Math.max(inicioObjetivo.x(), objetivo.x());
            int minY = Math.min(inicioObjetivo.y(), objetivo.y());
            int maxY = Math.max(inicioObjetivo.y(), objetivo.y());
            boolean dentroCaja = pos.x() >= minX && pos.x() <= maxX && pos.y() >= minY && pos.y() <= maxY;
            if (dentroCaja) {
                double dx = (double) objetivo.x() - inicioObjetivo.x();
                double dy = (double) objetivo.y() - inicioObjetivo.y();
                double longitud = Math.hypot(dx, dy);
                if (longitud > 0.0) {
                    double distanciaRecta = Math.abs(calcularProductoCruzLineaM(pos, objetivo)) / longitud;
                    enSegmento = distanciaRecta <= TOLERANCIA_LINEA_M;
                }
            }
        }
        return enSegmento;
    }

    /** Devuelve el valor absoluto del producto cruz respecto al vector {@code inicioObjetivo -> objetivo}. */
    private long calcularProductoCruzLineaM(Posicion pos, Posicion objetivo) {
        long cruz = 0L;
        if (inicioObjetivo != null) {
            long dx = (long) objetivo.x() - inicioObjetivo.x();
            long dy = (long) objetivo.y() - inicioObjetivo.y();
            cruz = Math.abs(dx * (pos.y() - inicioObjetivo.y()) - dy * (pos.x() - inicioObjetivo.x()));
        }
        return cruz;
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
