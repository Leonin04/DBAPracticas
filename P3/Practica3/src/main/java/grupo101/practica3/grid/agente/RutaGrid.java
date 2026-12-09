package grupo101.practica3.grid.agente;

import grupo101.practica3.grid.modelo.DireccionGrid;

/**
 * Resultado de una ruta calculada por BFS: número de pasos y primer movimiento desde el origen.
 */
record RutaGrid(int pasos, DireccionGrid primerPaso) {
}
