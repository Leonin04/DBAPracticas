/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 */

package com.mycompany.termostato;

    public class Termostato {

        public static void main(String[] args) {
            try {
                DBALabClient cliente = new DBALabClient();
                String retosJson = cliente.descubrirRetos();
                System.out.println("--- RETOS DISPONIBLES EN DBA LAB ---");
                System.out.println(retosJson);
            } catch (Exception e) {
                System.err.println("Error en la prueba: " + e.getMessage());
                e.printStackTrace();
            }
        }
    }
