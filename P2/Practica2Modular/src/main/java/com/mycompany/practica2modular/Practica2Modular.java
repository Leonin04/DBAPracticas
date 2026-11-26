package com.mycompany.practica2modular;

import com.mycompany.practica2modular.grid.agente.AgenteGrid;
import com.mycompany.practica2modular.grid.ui.SesionVisorGrid;
import com.mycompany.practica2modular.termostato.agente.AgenteTermostato;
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

    /** Arranca el visor gráfico o el contenedor JADE con el agente seleccionado. */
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
            modo = seleccionarModoInteractivo(scanner);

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

    /** Pide al usuario por consola qué agente lanzar y si quiere abrirlo con visor gráfico. */
    private static String seleccionarModoInteractivo(Scanner scanner) {
        System.out.println("Selecciona el agente a lanzar:");
        System.out.println("  1. Termostato");
        System.out.println("  2. Grid 2D");
        System.out.print("Opción: ");
        String opcionAgente = scanner.nextLine().trim();

        String agenteBase;
        String etiquetaAgente;
        if ("1".equals(opcionAgente) || "termostato".equalsIgnoreCase(opcionAgente)) {
            agenteBase = "termostato";
            etiquetaAgente = "Termostato";
        } else if ("2".equals(opcionAgente) || "grid".equalsIgnoreCase(opcionAgente)) {
            agenteBase = "grid";
            etiquetaAgente = "Grid 2D";
        } else {
            throw new IllegalArgumentException("Opción no válida: " + opcionAgente);
        }

        System.out.println("Selecciona el modo de ejecución (" + etiquetaAgente + "):");
        System.out.println("  1. Sin GUI");
        System.out.println("  2. Con GUI");
        System.out.print("Opción: ");
        String opcionGui = scanner.nextLine().trim();

        boolean conGui;
        if ("1".equals(opcionGui) || "sin gui".equalsIgnoreCase(opcionGui)
                || "sin-gui".equalsIgnoreCase(opcionGui) || "consola".equalsIgnoreCase(opcionGui)) {
            conGui = false;
        } else if ("2".equals(opcionGui) || "con gui".equalsIgnoreCase(opcionGui)
                || "con-gui".equalsIgnoreCase(opcionGui) || "gui".equalsIgnoreCase(opcionGui)
                || "visor".equalsIgnoreCase(opcionGui)) {
            conGui = true;
        } else {
            throw new IllegalArgumentException("Opción no válida: " + opcionGui);
        }

        String modo;
        if (conGui) {
            modo = agenteBase + "-gui";
        } else {
            modo = agenteBase;
        }
        return modo;
    }

    /** Convierte el primer argumento recibido en el ID numérico del reto, o null si no se indicó. */
    private static Long extraerIdReto(Object[] argumentosAgente) {
        Long id = null;
        if (argumentosAgente != null) {
            id = Long.valueOf(argumentosAgente[0].toString());
        }
        return id;
    }
}
