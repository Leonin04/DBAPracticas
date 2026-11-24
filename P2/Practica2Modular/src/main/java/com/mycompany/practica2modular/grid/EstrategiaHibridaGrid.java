package com.mycompany.practica2modular.grid;

import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

/** Combina avance por Manhattan, seguimiento Bug0 y exploración por fronteras. */
public final class EstrategiaHibridaGrid implements EstrategiaGrid {
    private record Contacto(Posicion posicion, DireccionGrid rumbo) {}

    private final Map<Contacto, Integer> bloqueos = new HashMap<>();
    private final Set<Contacto> estadosRodeo = new HashSet<>();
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

    @Override
    public Optional<DireccionGrid> decidirMovimiento(Posicion actual, Posicion objetivo,
            ObstaculosAdyacentes adyacentes, MapaGrid mapa, int energiaRestante) {
        Optional<DireccionGrid> resultado = Optional.empty();
        modo = "Sin movimiento viable";
        int distancia = distancia(actual, objetivo);

        if (distancia > 0 && distancia <= energiaRestante) {
            var rutas = BusquedaGrid.desde(actual, mapa);
            var rutaMeta = rutas.get(objetivo);

            if (rutaMeta != null && rutaMeta.pasos() <= energiaRestante) {
                modo = "Ruta conocida · BFS";
                resultado = Optional.of(rutaMeta.primerPaso());
            } else {
                boolean decidido = false;

                if (frontera != null) {
                    if (mapa.esFrontera(frontera) && cabe(rutas.get(frontera), frontera, objetivo, energiaRestante)) {
                        modo = "Exploración · BFS";
                        resultado = Optional.of(rutas.get(frontera).primerPaso());
                        decidido = true;
                    } else if (!frontera.equals(actual)) {
                        resultado = explorar(objetivo, mapa, rutas, energiaRestante);
                        decidido = true;
                    } else {
                        frontera = null;
                    }
                }

                if (!decidido) {
                    resultado = decidirAvanceORodeo(actual, objetivo, adyacentes, mapa, energiaRestante, distancia);
                    if (resultado.isEmpty()) {
                        resultado = explorar(objetivo, mapa, rutas, energiaRestante);
                    }
                }
            }
        }

        return resultado;
    }

    private Optional<DireccionGrid> decidirAvanceORodeo(Posicion actual, Posicion objetivo,
            ObstaculosAdyacentes adyacentes, MapaGrid mapa, int energiaRestante, int distancia) {
        Optional<DireccionGrid> resultado = Optional.empty();
        DireccionGrid avance = avanceDirecto(actual, objetivo, adyacentes);

        if (rumbo == null) {
            if (avance != null) {
                modo = "Avance directo";
                resultado = Optional.of(avance);
            } else {
                var salida = iniciarRodeo(actual, objetivo, adyacentes, mapa);
                if (salida.isPresent() && cabe(salida.get(), actual, objetivo, energiaRestante)) {
                    modo = descripcionRodeo();
                    resultado = salida;
                }
            }
        } else {
            DireccionGrid lateral = manoIzquierda ? rumbo.izquierda() : rumbo.derecha();
            if (pasosRodeo >= 2 && !adyacentes.bloquea(lateral)
                    && distancia < distanciaContacto && avance != null) {
                rumbo = null;
                modo = "Avance directo";
                resultado = Optional.of(avance);
            } else if (estadosRodeo.add(new Contacto(actual, rumbo))) {
                var orden = List.of(lateral, rumbo, lateral.opuesta(), rumbo.opuesta());
                boolean primeraLibreEvaluada = false;
                int i = 0;

                while (i < orden.size() && !primeraLibreEvaluada) {
                    DireccionGrid direccion = orden.get(i);
                    if (!adyacentes.bloquea(direccion)) {
                        primeraLibreEvaluada = true;
                        if (cabe(direccion, actual, objetivo, energiaRestante)) {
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

    private Optional<DireccionGrid> iniciarRodeo(Posicion actual, Posicion objetivo,
            ObstaculosAdyacentes adyacentes, MapaGrid mapa) {
        Optional<DireccionGrid> resultado = Optional.empty();
        DireccionGrid[] direcciones = DireccionGrid.values();
        DireccionGrid intencion = null;
        distanciaContacto = distancia(actual, objetivo);
        int i = 0;

        while (i < direcciones.length && intencion == null) {
            if (distancia(direcciones[i].desde(actual), objetivo) < distanciaContacto) {
                intencion = direcciones[i];
            }
            i++;
        }

        var contacto = new Contacto(actual, intencion);
        Integer conocido = bloqueos.put(contacto, mapa.celdasConocidas());
        if (conocido == null || conocido != mapa.celdasConocidas()) {
            DireccionGrid izquierda = intencion.izquierda();
            DireccionGrid derecha = intencion.derecha();
            boolean rumboElegido = true;

            if (!adyacentes.bloquea(izquierda) && (adyacentes.bloquea(derecha)
                    || distancia(izquierda.desde(actual), objetivo) < distancia(derecha.desde(actual), objetivo))) {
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

    private Optional<DireccionGrid> explorar(Posicion objetivo, MapaGrid mapa,
            Map<Posicion, BusquedaGrid.Ruta> rutas, int energia) {
        Optional<DireccionGrid> resultado = Optional.empty();
        rumbo = null;
        frontera = null;
        BusquedaGrid.Ruta mejorRuta = null;
        long mejorCoste = Long.MAX_VALUE;
        for (var entrada : rutas.entrySet()) {
            Posicion candidata = entrada.getKey();
            var ruta = entrada.getValue();
            if (mapa.esFrontera(candidata) && cabe(ruta, candidata, objetivo, energia)) {
                long coste = (long) ruta.pasos() + distancia(candidata, objetivo);
                if (coste < mejorCoste || (coste == mejorCoste && ruta.pasos() < mejorRuta.pasos())) {
                    frontera = candidata;
                    mejorRuta = ruta;
                    mejorCoste = coste;
                }
            }
        }
        if (mejorRuta != null) {
            modo = "Exploración · BFS";
            resultado = Optional.of(mejorRuta.primerPaso());
        }
        return resultado;
    }

    private String descripcionRodeo() {
        return manoIzquierda ? "Rodeo · mano izquierda" : "Rodeo · mano derecha";
    }

    private static DireccionGrid avanceDirecto(Posicion actual, Posicion objetivo,
            ObstaculosAdyacentes adyacentes) {
        DireccionGrid resultado = null;
        DireccionGrid[] direcciones = DireccionGrid.values();
        int distanciaActual = distancia(actual, objetivo);
        int i = 0;

        while (i < direcciones.length && resultado == null) {
            DireccionGrid direccion = direcciones[i];
            if (!adyacentes.bloquea(direccion) && distancia(direccion.desde(actual), objetivo) < distanciaActual) {
                resultado = direccion;
            }
            i++;
        }

        return resultado;
    }

    private static boolean cabe(BusquedaGrid.Ruta ruta, Posicion destino, Posicion objetivo, int energia) {
        return ruta != null && ruta.pasos() > 0 && (long) ruta.pasos() + distancia(destino, objetivo) <= energia;
    }

    private static boolean cabe(DireccionGrid direccion, Posicion actual, Posicion objetivo, int energia) {
        return 1L + distancia(direccion.desde(actual), objetivo) <= energia;
    }

    private static int distancia(Posicion actual, Posicion objetivo) {
        return actual.calcularManhattan(objetivo.x(), objetivo.y());
    }
}
