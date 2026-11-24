package com.mycompany.practica2modular.grid;

/**
 * Par (posición, rumbo) utilizado por la estrategia híbrida para detectar bloqueos o bucles.
 */
record ContactoGrid(Posicion posicion, DireccionGrid rumbo) {
}
