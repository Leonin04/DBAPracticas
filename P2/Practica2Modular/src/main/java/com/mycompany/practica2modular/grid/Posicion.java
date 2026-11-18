/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package com.mycompany.practica2modular.grid;

/**
 *
 * @author david
 */
public record Posicion(int x, int y) {

    public int calcularManhattan(int objetivoX, int objetivoY) {
        return Math.abs(x - objetivoX) + Math.abs(y - objetivoY);
    }
}
