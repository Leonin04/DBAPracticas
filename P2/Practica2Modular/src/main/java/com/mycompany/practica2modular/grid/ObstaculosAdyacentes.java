/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package com.mycompany.practica2modular.grid;

/**
 *
 * @author david
 */
public record ObstaculosAdyacentes(boolean north, boolean east, boolean south, boolean west) {
    
    public boolean bloquea(DireccionGrid direccion) {
        return switch (direccion) {
            case NORTE -> north;
            case ESTE -> east;
            case SUR -> south;
            case OESTE -> west;
        };
    }
}
