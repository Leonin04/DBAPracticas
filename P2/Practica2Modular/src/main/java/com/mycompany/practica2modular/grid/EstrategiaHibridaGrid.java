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
        modo = "Sin movimiento viable";
        int distancia = distancia(actual, objetivo);
        if (distancia == 0 || distancia > energiaRestante) {
            return Optional.empty();
        }

        var rutas = BusquedaGrid.desde(actual, mapa);
        var rutaMeta = rutas.get(objetivo);
        if (rutaMeta != null && rutaMeta.pasos() <= energiaRestante) {
            modo = "Ruta conocida · BFS";
            return Optional.of(rutaMeta.primerPaso());
        }

        if (frontera != null) {
            if (mapa.esFrontera(frontera) && cabe(rutas.get(frontera), frontera, objetivo, energiaRestante)) {
                modo = "Exploración · BFS";
                return Optional.of(rutas.get(frontera).primerPaso());
            }
            if (!frontera.equals(actual)) {
                return explorar(objetivo, mapa, rutas, energiaRestante);
            }
            frontera = null;
        }

        DireccionGrid avance = avanceDirecto(actual, objetivo, adyacentes);
        if (rumbo == null) {
            if (avance != null) {
                modo = "Avance directo";
                return Optional.of(avance);
            }
            var salida = iniciarRodeo(actual, objetivo, adyacentes, mapa);
            if (salida.isPresent() && cabe(salida.get(), actual, objetivo, energiaRestante)) {
                modo = descripcionRodeo();
                return salida;
            }
        } else {
            DireccionGrid lateral = manoIzquierda ? rumbo.izquierda() : rumbo.derecha();
            if (pasosRodeo >= 2 && distancia < distanciaContacto && avance != null
                    && (!adyacentes.bloquea(lateral) || mapa.esFrontera(avance.desde(actual)))) {
                rumbo = null;
                modo = "Avance directo";
                return Optional.of(avance);
            }

            if (estadosRodeo.add(new Contacto(actual, rumbo))) {
                var orden = List.of(lateral, rumbo, lateral.opuesta(), rumbo.opuesta());
                for (DireccionGrid direccion : orden) {
                    if (!adyacentes.bloquea(direccion)) {
                        if (cabe(direccion, actual, objetivo, energiaRestante)) {
                            rumbo = direccion;
                            pasosRodeo++;
                            modo = descripcionRodeo();
                            return Optional.of(direccion);
                        }
                        break;
                    }
                }
            }
        }
        return explorar(objetivo, mapa, rutas, energiaRestante);
    }

    private Optional<DireccionGrid> iniciarRodeo(Posicion actual, Posicion objetivo,
            ObstaculosAdyacentes adyacentes, MapaGrid mapa) {
        DireccionGrid intencion = null;
        distanciaContacto = distancia(actual, objetivo);
        for (DireccionGrid direccion : DireccionGrid.values()) {
            if (distancia(direccion.desde(actual), objetivo) < distanciaContacto) {
                intencion = direccion;
                break;
            }
        }
        var contacto = new Contacto(actual, intencion);
        Integer conocido = bloqueos.put(contacto, mapa.celdasConocidas());
        if (conocido != null && conocido == mapa.celdasConocidas()) {
            return Optional.empty();
        }

        DireccionGrid izquierda = intencion.izquierda();
        DireccionGrid derecha = intencion.derecha();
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
            return Optional.empty();
        }

        estadosRodeo.clear();
        pasosRodeo = 1;
        return Optional.of(rumbo);
    }

    private Optional<DireccionGrid> explorar(Posicion objetivo, MapaGrid mapa,
            Map<Posicion, BusquedaGrid.Ruta> rutas, int energia) {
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
        if (mejorRuta == null) {
            return Optional.empty();
        }
        modo = "Exploración · BFS";
        return Optional.of(mejorRuta.primerPaso());
    }

    private String descripcionRodeo() {
        return manoIzquierda ? "Rodeo · mano izquierda" : "Rodeo · mano derecha";
    }

    private static DireccionGrid avanceDirecto(Posicion actual, Posicion objetivo,
            ObstaculosAdyacentes adyacentes) {
        int distanciaActual = distancia(actual, objetivo);
        for (DireccionGrid direccion : DireccionGrid.values()) {
            if (!adyacentes.bloquea(direccion) && distancia(direccion.desde(actual), objetivo) < distanciaActual) {
                return direccion;
            }
        }
        return null;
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
