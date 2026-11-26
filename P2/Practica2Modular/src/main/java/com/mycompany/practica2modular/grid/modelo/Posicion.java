/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package com.mycompany.practica2modular.grid.modelo;

/**
 * Coordenadas enteras (x, y) de una celda del tablero Grid 2D.
 */
public record Posicion(int x, int y) {

    /** Calcula la distancia Manhattan desde esta celda hasta las coordenadas objetivo. */
    public int calcularManhattan(int objetivoX, int objetivoY) {
        return Math.abs(x - objetivoX) + Math.abs(y - objetivoY);
    }
}
