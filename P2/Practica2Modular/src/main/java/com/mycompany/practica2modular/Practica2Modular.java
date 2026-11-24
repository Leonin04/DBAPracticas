package com.mycompany.practica2modular;

import com.mycompany.practica2modular.grid.AgenteGrid;
import com.mycompany.practica2modular.grid.ui.SesionVisorGrid;
import com.mycompany.practica2modular.termostato.AgenteTermostato;
import com.mycompany.practica2modular.termostato.ui.SesionVisorTermostato;
import jade.core.Profile;
import jade.core.ProfileImpl;
import jade.core.Runtime;
import java.util.Scanner;

/**
 * Punto de entrada para lanzar los agentes de la Práctica 2.
 * Permite elegir el entorno por argumentos ("termostato", "termostato-gui", "grid" o "grid-gui",
 * más un challengeId opcional) o mediante un menú interactivo por consola si no se pasan argumentos.
 */
public class Practica2Modular {

    public static void main(String[] args) throws Exception {
        String modo;
        Object[] argumentosAgente = null;

        if (args.length > 0) {
            modo = args[0].trim().toLowerCase();
            if (args.length > 1) {
                argumentosAgente = new Object[]{args[1]};
            }
        } else {
            Scanner scanner = new Scanner(System.in);
            System.out.println("Selecciona el agente a lanzar:");
            System.out.println("  1. Termostato");
            System.out.println("  2. Termostato con visor");
            System.out.println("  3. Grid 2D");
            System.out.println("  4. Grid 2D con visor");
            System.out.print("Opción: ");
            String opcion = scanner.nextLine().trim();

            if ("4".equals(opcion) || "grid-gui".equalsIgnoreCase(opcion)) {
                modo = "grid-gui";
            } else if ("3".equals(opcion) || "grid".equalsIgnoreCase(opcion)) {
                modo = "grid";
            } else if ("2".equals(opcion) || "termostato-gui".equalsIgnoreCase(opcion)) {
                modo = "termostato-gui";
            } else if ("1".equals(opcion) || "termostato".equalsIgnoreCase(opcion)) {
                modo = "termostato";
            } else {
                throw new IllegalArgumentException("Opción no válida: " + opcion);
            }

            System.out.print("ID del reto (pulsa Enter para usar el primero compatible): ");
            String idReto = scanner.nextLine().trim();
            if (!idReto.isEmpty()) {
                argumentosAgente = new Object[]{idReto};
            }
        }

        if ("termostato-gui".equals(modo)) {
            SesionVisorTermostato.abrir(extraerIdReto(argumentosAgente));
        } else if ("grid-gui".equals(modo)) {
            SesionVisorGrid.abrir(extraerIdReto(argumentosAgente));
        } else {
            String nombreAgente;
            String claseAgente;

            if ("termostato".equals(modo)) {
                nombreAgente = "termostato";
                claseAgente = AgenteTermostato.class.getName();
            } else if ("grid".equals(modo)) {
                nombreAgente = "grid";
                claseAgente = AgenteGrid.class.getName();
            } else {
                throw new IllegalArgumentException(
                        "Modo no reconocido: '" + modo
                                + "'. Usa 'termostato', 'termostato-gui', 'grid' o 'grid-gui'.");
            }

            Runtime runtime = Runtime.instance();
            runtime.setCloseVM(true);
            Profile perfil = new ProfileImpl();
            perfil.setParameter(Profile.GUI, "false");
            try {
                var contenedor = runtime.createMainContainer(perfil);
                contenedor.createNewAgent(nombreAgente, claseAgente, argumentosAgente).start();
            } catch (Exception e) {
                runtime.shutDown();
                throw e;
            }
        }
    }

    private static Long extraerIdReto(Object[] argumentosAgente) {
        Long id = null;
        if (argumentosAgente != null) {
            id = Long.valueOf(argumentosAgente[0].toString());
        }
        return id;
    }
}
