/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package grupo101.practica3.grid.entorno;

import com.google.gson.JsonObject;
import grupo101.practica3.api.DBALabParser;
import grupo101.practica3.grid.modelo.Energia;
import grupo101.practica3.grid.modelo.ObstaculosAdyacentes;
import grupo101.practica3.grid.modelo.Posicion;

/**
 * Parser específico para las percepciones del entorno GRID_2D.
 */
public class GridParser {

    /** Extrae las coordenadas (x, y) de 'grid.position' o 'grid.target'. */
    public Posicion parsearPosicion(String json) {
        JsonObject valor = DBALabParser.extraerObjetoValue(json);

        return new Posicion(valor.get("x").getAsInt(), valor.get("y").getAsInt());
    }

    /** Extrae el estado de bloqueo de los 4 bumpers cardinales de 'grid.bumpers'. */
    public ObstaculosAdyacentes parsearObstaculos(String json) {
        JsonObject valor = DBALabParser.extraerObjetoValue(json);

        return new ObstaculosAdyacentes(valor.get("north").getAsBoolean(), valor.get("east").getAsBoolean(), valor.get("south").getAsBoolean(), valor.get("west").getAsBoolean());
    }

    /** Extrae el modo de energía y el saldo restante de 'grid.energy'. */
    public Energia parsearEnergia(String json) {
        JsonObject valor = DBALabParser.extraerObjetoValue(json);
        String tempMode = DBALabParser.textoOpcional(valor, "mode");
        int tempRemaining = -1;

        if (valor.has("remaining") && !valor.get("remaining").isJsonNull()) {
            tempRemaining = valor.get("remaining").getAsInt();
        }

        return new Energia(tempMode, tempRemaining);
    }
}
