package grupo101.practica3.grid.agente;

import grupo101.practica3.grid.modelo.DireccionGrid;
import grupo101.practica3.grid.modelo.Posicion;

/**
 * Par (posición, rumbo) utilizado por la estrategia híbrida para detectar bloqueos o bucles.
 */
record ContactoGrid(Posicion posicion, DireccionGrid rumbo) {
}
