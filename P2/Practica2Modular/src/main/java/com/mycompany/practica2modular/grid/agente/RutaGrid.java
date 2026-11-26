package com.mycompany.practica2modular.grid.agente;

import com.mycompany.practica2modular.grid.modelo.DireccionGrid;

/**
 * Resultado de una ruta calculada por BFS: número de pasos y primer movimiento desde el origen.
 */
record RutaGrid(int pasos, DireccionGrid primerPaso) {
}
