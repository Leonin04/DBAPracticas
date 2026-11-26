package com.mycompany.practica2modular.grid.modelo;

import java.util.Set;

/** Instantánea del turno, apta para su lectura desde otro hilo. */
public record VistaGrid(Posicion posicion, Posicion objetivo, Set<Posicion> libres,
        Set<Posicion> bloqueadas, Set<Posicion> visitadas, int movimientos,
        Integer energia, DireccionGrid siguiente, String modo, String estado) {
    public VistaGrid {
        libres = Set.copyOf(libres);
        bloqueadas = Set.copyOf(bloqueadas);
        visitadas = Set.copyOf(visitadas);
    }
}
