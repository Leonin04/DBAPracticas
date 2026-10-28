package com.mycompany.termostato;

import jade.core.Profile;
import jade.core.ProfileImpl;
import jade.core.Runtime;

public class Termostato {
    public static void main(String[] args) throws Exception {
        Runtime runtime = Runtime.instance();
        runtime.setCloseVM(true);
        Profile perfil = new ProfileImpl();
        perfil.setParameter(Profile.GUI, "false");
        var contenedor = runtime.createMainContainer(perfil);
        contenedor.createNewAgent("termostato", AgenteTermostato.class.getName(), null).start();
    }
}
