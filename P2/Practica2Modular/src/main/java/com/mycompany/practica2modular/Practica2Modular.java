package com.mycompany.practica2modular;

import com.mycompany.practica2modular.termostato.AgenteTermostato;
import jade.core.Profile;
import jade.core.ProfileImpl;
import jade.core.Runtime;

/**
 * Punto de entrada para lanzar los agentes de la Práctica 2.
 */
public class Practica2Modular {

    public static void main(String[] args) throws Exception {
        Object[] argumentosAgente = null;
        if (args.length > 0) {
            argumentosAgente = new Object[]{args[0]};
        }

        Runtime runtime = Runtime.instance();
        runtime.setCloseVM(true);
        Profile perfil = new ProfileImpl();
        perfil.setParameter(Profile.GUI, "false");
        var contenedor = runtime.createMainContainer(perfil);
        contenedor.createNewAgent("termostato", AgenteTermostato.class.getName(), argumentosAgente).start();
    }
}
