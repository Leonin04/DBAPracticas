package com.mycompany.practica2modular.grid.ui;

import com.mycompany.practica2modular.grid.modelo.Posicion;
import com.mycompany.practica2modular.grid.modelo.VistaGrid;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.event.ActionEvent;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.util.HashSet;
import javax.swing.AbstractAction;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.KeyStroke;
import javax.swing.SwingUtilities;

/** Ventana de observación del agente. Las actualizaciones se dibujan en el hilo de Swing. */
final class VisorGrid {
    private static final Color FONDO = new Color(15, 23, 42);
    private static final Color DESCONOCIDA = new Color(30, 41, 59);
    private static final Color LIBRE = new Color(71, 85, 105);
    private static final Color VISITADA = new Color(37, 99, 135);
    private static final Color MURO = new Color(148, 95, 83);
    private static final Color AGENTE = new Color(103, 232, 249);
    private static final Color META = new Color(163, 230, 110);

    private final JFrame ventana = new JFrame("DBA Lab · Grid");
    private final JLabel resumen = etiqueta("Esperando respuesta de DBA Lab…", 15);
    private final JLabel estado = etiqueta("Iniciando", 14);
    private final Tablero tablero = new Tablero();
    private final JLabel reto = etiqueta("", 17);
    private final JButton siguiente = new JButton("Siguiente reto (S)");

    VisorGrid(Runnable avanzar, Runnable cerrar) {
        JPanel contenido = new JPanel(new BorderLayout(0, 12));
        contenido.setBackground(FONDO);
        contenido.setBorder(BorderFactory.createEmptyBorder(18, 20, 18, 20));
        JLabel leyenda = etiqueta("A  Agente    M  Meta    Azul  Visitada    Gris  Libre    Marrón  Bloqueada", 13);
        JPanel pie = new JPanel(new BorderLayout(0, 8));
        pie.setOpaque(false);
        pie.add(leyenda, BorderLayout.NORTH);
        pie.add(estado, BorderLayout.SOUTH);
        JPanel cabecera = new JPanel(new BorderLayout(12, 8));
        cabecera.setOpaque(false);
        cabecera.add(reto, BorderLayout.CENTER);
        cabecera.add(siguiente, BorderLayout.EAST);
        cabecera.add(resumen, BorderLayout.SOUTH);
        siguiente.setEnabled(false);
        siguiente.addActionListener(evento -> avanzar.run());
        var raiz = ventana.getRootPane();
        raiz.getInputMap(JComponent.WHEN_IN_FOCUSED_WINDOW).put(KeyStroke.getKeyStroke("pressed S"), "siguiente");
        raiz.getActionMap().put("siguiente", new AbstractAction() {
            @Override
            public void actionPerformed(ActionEvent evento) {
                if (siguiente.isEnabled()) {
                    avanzar.run();
                }
            }
        });
        contenido.add(cabecera, BorderLayout.NORTH);
        contenido.add(tablero, BorderLayout.CENTER);
        contenido.add(pie, BorderLayout.SOUTH);
        ventana.setContentPane(contenido);
        ventana.setDefaultCloseOperation(JFrame.DISPOSE_ON_CLOSE);
        ventana.addWindowListener(new WindowAdapter() {
            @Override
            public void windowClosed(WindowEvent evento) {
                cerrar.run();
            }
        });
        ventana.pack();
        ventana.setMinimumSize(new Dimension(560, 440));
        ventana.setLocationByPlatform(true);

    }

    void mostrar() {
        ventana.setVisible(true);
    }

    void cerrarVentana() {
        if (ventana.isDisplayable()) {
            ventana.dispose();
        }
    }

    void iniciarReto(long id, int numero, int total) {
        reto.setText("Reto " + numero + " de " + total + "  ·  challengeId " + id);
        siguiente.setEnabled(false);
        resumen.setText("Esperando respuesta de DBA Lab…");
        estado.setText("Iniciando");
        tablero.vista = null;
        tablero.repaint();
    }

    void habilitarSiguiente(boolean disponible) {
        siguiente.setEnabled(disponible);
    }

    void mostrarError(String mensaje) {
        estado.setText("Error · " + mensaje);
    }

    /** Actualiza el resumen y repinta el tablero con la última instantánea recibida. */
    public void actualizar(VistaGrid vista) {
        SwingUtilities.invokeLater(() -> {
            if (ventana.isDisplayable()) {
                String siguiente;
                if (vista.siguiente() == null) {
                    siguiente = "—";
                } else {
                    siguiente = vista.siguiente().toString();
                }
                String energia;
                if (vista.energia() == null) {
                    energia = "—";
                } else {
                    energia = vista.energia().toString();
                }
                resumen.setText(vista.modo() + "   ·   Siguiente: " + siguiente
                        + "   ·   Pasos: " + vista.movimientos() + "   ·   Energía: " + energia);
                estado.setText(vista.estado());
                tablero.vista = vista;
                tablero.repaint();
            }
        });
    }

    private static JLabel etiqueta(String texto, int tamano) {
        JLabel etiqueta = new JLabel(texto);
        etiqueta.setForeground(new Color(226, 232, 240));
        etiqueta.setFont(new Font(Font.SANS_SERIF, Font.PLAIN, tamano));
        return etiqueta;
    }

    private static final class Tablero extends JPanel {
        private VistaGrid vista;

        Tablero() {
            setPreferredSize(new Dimension(690, 490));
            setBackground(FONDO);
        }

        @Override
        protected void paintComponent(Graphics original) {
            super.paintComponent(original);
            if (vista != null) {
                var celdas = new HashSet<>(vista.libres());
                celdas.addAll(vista.bloqueadas());
                if (vista.posicion() != null) {
                    celdas.add(vista.posicion());
                }
                if (vista.objetivo() != null) {
                    celdas.add(vista.objetivo());
                }
                if (!celdas.isEmpty()) {
                    int minX = celdas.stream().mapToInt(Posicion::x).min().orElseThrow();
                    int minY = celdas.stream().mapToInt(Posicion::y).min().orElseThrow();
                    int columnas = celdas.stream().mapToInt(Posicion::x).max().orElseThrow() - minX + 1;
                    int filas = celdas.stream().mapToInt(Posicion::y).max().orElseThrow() - minY + 1;
                    int lado = Math.max(1, Math.min(48, Math.min(getWidth() / columnas, getHeight() / filas)));
                    int origenX = (getWidth() - lado * columnas) / 2;
                    int origenY = (getHeight() - lado * filas) / 2;
                    Graphics2D g = (Graphics2D) original.create();
                    try {
                        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                        g.setFont(new Font(Font.SANS_SERIF, Font.BOLD, Math.max(9, lado / 2)));
                        for (int fila = 0; fila < filas; fila++) {
                            for (int columna = 0; columna < columnas; columna++) {
                                dibujarCelda(g, new Posicion(minX + columna, minY + fila),
                                        origenX + lado * columna, origenY + lado * fila, lado);
                            }
                        }
                    } finally {
                        g.dispose();
                    }
                }
            }
        }

        /** Dibuja una celda del tablero con su color correspondiente y la marca de agente o meta. */
        private void dibujarCelda(Graphics2D g, Posicion posicion, int x, int y, int lado) {
            boolean agente = posicion.equals(vista.posicion());
            boolean meta = posicion.equals(vista.objetivo());
            Color color = DESCONOCIDA;
            if (vista.bloqueadas().contains(posicion)) {
                color = MURO;
            } else if (vista.visitadas().contains(posicion)) {
                color = VISITADA;
            } else if (vista.libres().contains(posicion)) {
                color = LIBRE;
            }
            Color colorCelda;
            if (meta) {
                colorCelda = META;
            } else if (agente) {
                colorCelda = AGENTE;
            } else {
                colorCelda = color;
            }
            g.setColor(colorCelda);
            int tamano = Math.max(1, lado - 2);
            g.fillRoundRect(x, y, tamano, tamano, 5, 5);
            if ((agente || meta) && lado >= 14) {
                String marca;
                if (agente && meta) {
                    marca = "✓";
                } else if (agente) {
                    marca = "A";
                } else {
                    marca = "M";
                }
                var fuente = g.getFontMetrics();
                g.setColor(FONDO);
                g.drawString(marca, x + (lado - fuente.stringWidth(marca)) / 2,
                        y + (lado + fuente.getAscent() - fuente.getDescent()) / 2);
            }
        }
    }
}
