package com.mycompany.practica2modular.grid.agente;

import com.mycompany.practica2modular.grid.modelo.DireccionGrid;
import com.mycompany.practica2modular.grid.modelo.Posicion;

/**
 * Par (posición, rumbo) utilizado por la estrategia híbrida para detectar bloqueos o bucles.
 */
record ContactoGrid(Posicion posicion, DireccionGrid rumbo) {
}
