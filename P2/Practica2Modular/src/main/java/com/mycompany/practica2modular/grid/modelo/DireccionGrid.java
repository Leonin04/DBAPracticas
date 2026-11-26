package com.mycompany.practica2modular.grid.modelo;

/**
 * Direcciones cardinales del tablero ordenadas en sentido horario con su desplazamiento (dx, dy).
 */
public enum DireccionGrid {
    NORTE(0, -1), ESTE(1, 0), SUR(0, 1), OESTE(-1, 0);

    private final int dx;
    private final int dy;

    DireccionGrid(int dx, int dy) {
        this.dx = dx;
        this.dy = dy;
    }

    /** Devuelve la posición resultante de dar un paso en esta dirección. */
    public Posicion desde(Posicion posicion) {
        return new Posicion(posicion.x() + dx, posicion.y() + dy);
    }

    /** Devuelve la dirección obtenida al girar 90 grados a la izquierda. */
    public DireccionGrid izquierda() {
        return values()[(ordinal() + 3) % 4];
    }

    /** Devuelve la dirección obtenida al girar 90 grados a la derecha. */
    public DireccionGrid derecha() {
        return values()[(ordinal() + 1) % 4];
    }

    /** Devuelve la dirección contraria (giro de 180 grados). */
    public DireccionGrid opuesta() {
        return values()[(ordinal() + 2) % 4];
    }
}
