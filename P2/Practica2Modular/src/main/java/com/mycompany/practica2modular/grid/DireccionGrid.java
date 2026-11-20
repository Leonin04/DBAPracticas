package com.mycompany.practica2modular.grid;

public enum DireccionGrid {
    NORTE(0, -1), ESTE(1, 0), SUR(0, 1), OESTE(-1, 0);

    private final int dx;
    private final int dy;

    DireccionGrid(int dx, int dy) {
        this.dx = dx;
        this.dy = dy;
    }

    public Posicion desde(Posicion posicion) {
        return new Posicion(posicion.x() + dx, posicion.y() + dy);
    }

    DireccionGrid izquierda() {
        return values()[(ordinal() + 3) % 4];
    }

    DireccionGrid derecha() {
        return values()[(ordinal() + 1) % 4];
    }

    DireccionGrid opuesta() {
        return values()[(ordinal() + 2) % 4];
    }
}
