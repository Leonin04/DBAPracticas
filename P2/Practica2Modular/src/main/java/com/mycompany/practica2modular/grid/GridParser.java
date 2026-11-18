/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package com.mycompany.practica2modular.grid;

import com.google.gson.JsonObject;
import com.mycompany.practica2modular.api.DBALabParser;

/**
 *
 * @author david
 */
public class GridParser {

    public Posicion parsearPosicion(String json) {
        JsonObject valor = DBALabParser.extraerObjetoValue(json);

        return new Posicion(valor.get("x").getAsInt(), valor.get("y").getAsInt());
    }

    public ObstaculosAdyacentes parsearObstaculos(String json) {
        JsonObject valor = DBALabParser.extraerObjetoValue(json);

        return new ObstaculosAdyacentes(valor.get("north").getAsBoolean(), valor.get("east").getAsBoolean(), valor.get("south").getAsBoolean(), valor.get("west").getAsBoolean());
    }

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
