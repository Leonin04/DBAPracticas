package com.mycompany.practica2modular.termostato.ui;

import com.mycompany.practica2modular.termostato.agente.EstrategiaTermostato;
import com.mycompany.practica2modular.termostato.modelo.LimitesTermostato;
import com.mycompany.practica2modular.termostato.modelo.VistaTermostato;
import java.awt.BasicStroke;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.Shape;
import java.awt.Stroke;
import java.awt.event.ActionEvent;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.awt.geom.RoundRectangle2D;
import java.util.List;
import java.util.Locale;
import javax.swing.AbstractAction;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.KeyStroke;
import javax.swing.SwingUtilities;

/** Ventana de observación del termostato. Las actualizaciones se dibujan en el hilo de Swing. */
final class VisorTermostato {
    private static final Color FONDO = new Color(15, 23, 42);
    private static final Color PANEL = new Color(30, 41, 59);
    private static final Color ESCALA = new Color(71, 85, 105);
    private static final Color MARGEN = new Color(37, 99, 135);
    private static final Color LIMITE = new Color(148, 95, 83);
    private static final Color ENFRIANDO = new Color(103, 232, 249);
    private static final Color OBJETIVO = new Color(163, 230, 110);
    private static final Color TEXTO = new Color(226, 232, 240);
    private static final Color TEXTO_SUAVE = new Color(148, 163, 184);

    private final JFrame ventana = new JFrame("DBA Lab · Termostato");
    private final JLabel resumen = etiqueta("Esperando respuesta de DBA Lab…", 15);
    private final JLabel estado = etiqueta("Iniciando", 14);
    private final PanelTermostato lienzo = new PanelTermostato();
    private final JLabel reto = etiqueta("", 17);
    private final JButton siguiente = new JButton("Siguiente reto (S)");

    VisorTermostato(Runnable avanzar, Runnable cerrar) {
        JPanel contenido = new JPanel(new BorderLayout(0, 12));
        contenido.setBackground(FONDO);
        contenido.setBorder(BorderFactory.createEmptyBorder(18, 20, 18, 20));
        JLabel leyenda = etiqueta(
                "Cian  Enfriando    Blanco  Apagado    Verde  Objetivo    Azul  Margen 20 %    Marrón  Límites",
                13);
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
        raiz.getInputMap(JComponent.WHEN_IN_FOCUSED_WINDOW)
                .put(KeyStroke.getKeyStroke("pressed S"), "siguiente");
        raiz.getActionMap().put("siguiente", new AbstractAction() {
            @Override
            public void actionPerformed(ActionEvent evento) {
                if (siguiente.isEnabled()) {
                    avanzar.run();
                }
            }
        });
        contenido.add(cabecera, BorderLayout.NORTH);
        contenido.add(lienzo, BorderLayout.CENTER);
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
        reto.setText("Reto " + id + "  ·  " + numero + " de " + total);
        siguiente.setEnabled(false);
        resumen.setText("Esperando respuesta de DBA Lab…");
        estado.setText("Iniciando");
        lienzo.vista = null;
        lienzo.repaint();
    }

    void habilitarSiguiente(boolean disponible) {
        siguiente.setEnabled(disponible);
    }

    void mostrarError(String mensaje) {
        estado.setText("Error · " + mensaje);
    }

    /** Actualiza los indicadores y repinta la gráfica con la última instantánea recibida. */
    public void actualizar(VistaTermostato vista) {
        SwingUtilities.invokeLater(() -> {
            if (ventana.isDisplayable()) {
                String actual;
                if (vista.temperatura() == null) {
                    actual = "—";
                } else {
                    actual = String.format(Locale.ROOT, "%.2f °C", vista.temperatura());
                }
                String objetivo;
                if (vista.objetivo() == null) {
                    objetivo = "—";
                } else {
                    objetivo = String.format(Locale.ROOT, "%.2f °C", vista.objetivo());
                }
                String limites;
                if (vista.limites() == null) {
                    limites = "—";
                } else {
                    limites = String.format(Locale.ROOT, "[%.1f, %.1f] °C",
                            vista.limites().lower(), vista.limites().upper());
                }
                String refrigeracion;
                if (vista.enfriando() == null) {
                    refrigeracion = "—";
                } else if (vista.enfriando()) {
                    refrigeracion = "Encendida";
                } else {
                    refrigeracion = "Apagada";
                }
                resumen.setText("Actual: " + actual
                        + "   ·   Objetivo: " + objetivo
                        + "   ·   Límites: " + limites
                        + "   ·   Refrigeración: " + refrigeracion
                        + "   ·   Pasos: " + vista.pasos());
                estado.setText(vista.estado());
                lienzo.vista = vista;
                lienzo.repaint();
            }
        });
    }

    private static JLabel etiqueta(String texto, int tamano) {
        JLabel etiqueta = new JLabel(texto);
        etiqueta.setForeground(TEXTO);
        etiqueta.setFont(new Font(Font.SANS_SERIF, Font.PLAIN, tamano));
        etiqueta.putClientProperty("html.disable", Boolean.TRUE);
        return etiqueta;
    }

    static final class PanelTermostato extends JPanel {
        private static final Stroke TRAZO_CONTINUO = new BasicStroke(1.5f);
        private static final Stroke TRAZO_SERIE = new BasicStroke(2.2f);
        private static final Stroke TRAZO_DISCONTINUO = new BasicStroke(
                1.2f, BasicStroke.CAP_BUTT, BasicStroke.JOIN_MITER, 10f, new float[]{5f, 5f}, 0f);

        VistaTermostato vista;

        PanelTermostato() {
            setPreferredSize(new Dimension(690, 490));
            setBackground(FONDO);
        }

        @Override
        protected void paintComponent(Graphics original) {
            super.paintComponent(original);
            if (vista != null && vista.limites() != null && vista.limites().esValido()) {
                double lower = vista.limites().lower();
                double upper = vista.limites().upper();
                double amplitud = upper - lower;
                double minEscala = lower - amplitud * 0.15;
                double maxEscala = upper + amplitud * 0.15;
                if (vista.temperatura() != null) {
                    minEscala = Math.min(minEscala, vista.temperatura() - amplitud * 0.05);
                    maxEscala = Math.max(maxEscala, vista.temperatura() + amplitud * 0.05);
                }
                if (vista.objetivo() != null) {
                    minEscala = Math.min(minEscala, vista.objetivo());
                    maxEscala = Math.max(maxEscala, vista.objetivo());
                }
                for (VistaTermostato.Muestra muestra : vista.historial()) {
                    minEscala = Math.min(minEscala, muestra.temperatura() - amplitud * 0.05);
                    maxEscala = Math.max(maxEscala, muestra.temperatura() + amplitud * 0.05);
                }

                int separacion = 16;
                int anchoCamara = Math.min(160, Math.max(120, getWidth() / 5));
                int xGrafica = anchoCamara + separacion;
                int anchoGrafica = Math.max(120, getWidth() - xGrafica);
                int altoPanel = getHeight();
                int yTop = 36;
                int altoUtil = Math.max(60, altoPanel - yTop - 58);
                int yBottom = yTop + altoUtil;

                Graphics2D g = (Graphics2D) original.create();
                try {
                    g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                    g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
                    dibujarTarjetaCamara(g, 0, 0, anchoCamara, altoPanel, yTop, yBottom, minEscala, maxEscala);
                    dibujarTarjetaEvolucion(g, xGrafica, 0, anchoGrafica, altoPanel, yTop, yBottom,
                            minEscala, maxEscala);
                } finally {
                    g.dispose();
                }
            }
        }

        /** Dibuja el termómetro vertical de la cámara con límites, margen del 20 %, objetivo y lectura actual. */
        private void dibujarTarjetaCamara(Graphics2D g, int x, int y, int ancho, int alto,
                int yTop, int yBottom, double minEscala, double maxEscala) {
            g.setColor(PANEL);
            g.fillRoundRect(x, y, ancho, alto, 14, 14);

            g.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 13));
            g.setColor(TEXTO);
            String titulo = "Cámara";
            FontMetrics fmTitulo = g.getFontMetrics();
            g.drawString(titulo, x + (ancho - fmTitulo.stringWidth(titulo)) / 2, y + 22);

            int anchoTubo = 28;
            int xTubo = x + (ancho - anchoTubo) / 2;
            int altoTubo = yBottom - yTop;
            LimitesTermostato limites = vista.limites();
            double margen = EstrategiaTermostato.calcularMargen(limites);

            int yUpper = yDeTemperatura(limites.upper(), yTop, yBottom, minEscala, maxEscala);
            int yLower = yDeTemperatura(limites.lower(), yTop, yBottom, minEscala, maxEscala);
            int yMargenSup = yDeTemperatura(limites.upper() - margen, yTop, yBottom, minEscala, maxEscala);
            int yMargenInf = yDeTemperatura(limites.lower() + margen, yTop, yBottom, minEscala, maxEscala);

            Shape clipAnterior = g.getClip();
            g.setClip(new RoundRectangle2D.Double(xTubo, yTop, anchoTubo, altoTubo, 14, 14));
            g.setColor(LIMITE);
            g.fillRect(xTubo, yTop, anchoTubo, altoTubo);
            g.setColor(MARGEN);
            g.fillRect(xTubo, yUpper, anchoTubo, Math.max(1, yLower - yUpper));
            g.setColor(ESCALA);
            g.fillRect(xTubo, yMargenSup, anchoTubo, Math.max(1, yMargenInf - yMargenSup));
            g.setClip(clipAnterior);

            g.setStroke(TRAZO_CONTINUO);
            g.setColor(FONDO);
            g.drawRoundRect(xTubo, yTop, anchoTubo, altoTubo, 14, 14);

            if (vista.objetivo() != null) {
                int yObjetivo = yDeTemperatura(vista.objetivo(), yTop, yBottom, minEscala, maxEscala);
                g.setColor(OBJETIVO);
                g.setStroke(TRAZO_SERIE);
                g.drawLine(xTubo - 6, yObjetivo, xTubo + anchoTubo + 6, yObjetivo);
            }

            if (vista.temperatura() != null) {
                double temp = vista.temperatura();
                int yTemp = yDeTemperatura(temp, yTop, yBottom, minEscala, maxEscala);
                Color colorTemp = colorMuestra(temp, Boolean.TRUE.equals(vista.enfriando()), limites);
                g.setColor(FONDO);
                g.fillRoundRect(xTubo - 9, yTemp - 4, anchoTubo + 18, 8, 6, 6);
                g.setColor(colorTemp);
                g.fillRoundRect(xTubo - 7, yTemp - 3, anchoTubo + 14, 6, 5, 5);
            }

            String textoTemp;
            if (vista.temperatura() == null) {
                textoTemp = "—";
            } else {
                textoTemp = String.format(Locale.ROOT, "%.2f °C", vista.temperatura());
            }
            g.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 14));
            g.setColor(TEXTO);
            FontMetrics fmTemp = g.getFontMetrics();
            g.drawString(textoTemp, x + (ancho - fmTemp.stringWidth(textoTemp)) / 2, yBottom + 23);

            String textoEstado;
            Color colorEstado;
            if (vista.enfriando() == null) {
                textoEstado = "—";
                colorEstado = TEXTO_SUAVE;
            } else if (vista.enfriando()) {
                textoEstado = "● ENFRIANDO";
                colorEstado = ENFRIANDO;
            } else {
                textoEstado = "○ APAGADO";
                colorEstado = TEXTO_SUAVE;
            }
            g.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 11));
            g.setColor(colorEstado);
            FontMetrics fmEstado = g.getFontMetrics();
            g.drawString(textoEstado, x + (ancho - fmEstado.stringWidth(textoEstado)) / 2, yBottom + 42);
        }

        /** Dibuja la gráfica de evolución de la temperatura paso a paso con sus líneas de referencia. */
        private void dibujarTarjetaEvolucion(Graphics2D g, int x, int y, int ancho, int alto,
                int yTop, int yBottom, double minEscala, double maxEscala) {
            g.setColor(PANEL);
            g.fillRoundRect(x, y, ancho, alto, 14, 14);

            g.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 13));
            g.setColor(TEXTO);
            g.drawString("Evolución por paso", x + 18, y + 22);

            int plotX = x + 62;
            int plotAncho = Math.max(40, ancho - 62 - 20);
            int plotAlto = yBottom - yTop;

            g.setColor(FONDO);
            g.fillRoundRect(plotX, yTop, plotAncho, plotAlto, 8, 8);

            LimitesTermostato limites = vista.limites();
            double margen = EstrategiaTermostato.calcularMargen(limites);
            int yUpper = yDeTemperatura(limites.upper(), yTop, yBottom, minEscala, maxEscala);
            int yLower = yDeTemperatura(limites.lower(), yTop, yBottom, minEscala, maxEscala);
            int yMargenSup = yDeTemperatura(limites.upper() - margen, yTop, yBottom, minEscala, maxEscala);
            int yMargenInf = yDeTemperatura(limites.lower() + margen, yTop, yBottom, minEscala, maxEscala);

            Integer yObjetivo = null;
            if (vista.objetivo() != null) {
                yObjetivo = yDeTemperatura(vista.objetivo(), yTop, yBottom, minEscala, maxEscala);
            }

            g.setFont(new Font(Font.SANS_SERIF, Font.PLAIN, 11));
            dibujarLineaReferencia(g, plotX, plotAncho, yUpper, limites.upper(), LIMITE, TRAZO_CONTINUO, true);
            dibujarLineaReferencia(g, plotX, plotAncho, yLower, limites.lower(), LIMITE, TRAZO_CONTINUO, true);

            boolean etiquetarMargenSup = Math.abs(yMargenSup - yUpper) >= 14
                    && Math.abs(yMargenSup - yLower) >= 14
                    && (yObjetivo == null || Math.abs(yMargenSup - yObjetivo) >= 14);
            boolean etiquetarMargenInf = Math.abs(yMargenInf - yUpper) >= 14
                    && Math.abs(yMargenInf - yLower) >= 14
                    && Math.abs(yMargenInf - yMargenSup) >= 14
                    && (yObjetivo == null || Math.abs(yMargenInf - yObjetivo) >= 14);
            dibujarLineaReferencia(g, plotX, plotAncho, yMargenSup, limites.upper() - margen,
                    MARGEN, TRAZO_DISCONTINUO, etiquetarMargenSup);
            dibujarLineaReferencia(g, plotX, plotAncho, yMargenInf, limites.lower() + margen,
                    MARGEN, TRAZO_DISCONTINUO, etiquetarMargenInf);

            if (yObjetivo != null) {
                boolean etiquetarObjetivo = Math.abs(yObjetivo - yUpper) >= 14
                        && Math.abs(yObjetivo - yLower) >= 14;
                dibujarLineaReferencia(g, plotX, plotAncho, yObjetivo, vista.objetivo(),
                        OBJETIVO, TRAZO_CONTINUO, etiquetarObjetivo);
            }

            List<VistaTermostato.Muestra> historial = vista.historial();
            if (historial.isEmpty()) {
                String mensaje = "Esperando lecturas de temperatura…";
                g.setFont(new Font(Font.SANS_SERIF, Font.PLAIN, 13));
                g.setColor(TEXTO_SUAVE);
                FontMetrics fmMensaje = g.getFontMetrics();
                g.drawString(mensaje, plotX + (plotAncho - fmMensaje.stringWidth(mensaje)) / 2,
                        yTop + (plotAlto + fmMensaje.getAscent() - fmMensaje.getDescent()) / 2);
            } else {
                int n = historial.size();
                int divisiones = Math.max(10, n - 1);
                g.setStroke(TRAZO_SERIE);
                for (int i = 1; i < n; i++) {
                    VistaTermostato.Muestra anterior = historial.get(i - 1);
                    VistaTermostato.Muestra actual = historial.get(i);
                    int x1 = xDePaso(i - 1, divisiones, plotX, plotAncho);
                    int y1 = yDeTemperatura(anterior.temperatura(), yTop, yBottom, minEscala, maxEscala);
                    int x2 = xDePaso(i, divisiones, plotX, plotAncho);
                    int y2 = yDeTemperatura(actual.temperatura(), yTop, yBottom, minEscala, maxEscala);
                    g.setColor(colorMuestra(actual.temperatura(), actual.enfriando(), limites));
                    g.drawLine(x1, y1, x2, y2);
                }

                for (int i = 0; i < n; i++) {
                    VistaTermostato.Muestra muestra = historial.get(i);
                    int px = xDePaso(i, divisiones, plotX, plotAncho);
                    int py = yDeTemperatura(muestra.temperatura(), yTop, yBottom, minEscala, maxEscala);
                    g.setColor(FONDO);
                    g.fillOval(px - 5, py - 5, 10, 10);
                    g.setColor(colorMuestra(muestra.temperatura(), muestra.enfriando(), limites));
                    g.fillOval(px - 3, py - 3, 7, 7);
                }

                g.setFont(new Font(Font.SANS_SERIF, Font.PLAIN, 11));
                g.setColor(TEXTO_SUAVE);
                g.drawString("Paso 1", plotX, yBottom + 20);
                if (n > 1) {
                    String ultimoPaso = "Paso " + n;
                    FontMetrics fmPaso = g.getFontMetrics();
                    int xUltimo = xDePaso(n - 1, divisiones, plotX, plotAncho);
                    int xTexto = Math.min(plotX + plotAncho - fmPaso.stringWidth(ultimoPaso),
                            xUltimo - fmPaso.stringWidth(ultimoPaso) / 2);
                    g.drawString(ultimoPaso, Math.max(plotX + 48, xTexto), yBottom + 20);
                }
            }
        }

        private void dibujarLineaReferencia(Graphics2D g, int plotX, int plotAncho, int yLinea,
                double valor, Color color, Stroke trazo, boolean dibujarEtiqueta) {
            g.setColor(color);
            g.setStroke(trazo);
            g.drawLine(plotX, yLinea, plotX + plotAncho, yLinea);
            if (dibujarEtiqueta) {
                String texto = String.format(Locale.ROOT, "%.1f°", valor);
                FontMetrics fm = g.getFontMetrics();
                g.drawString(texto, plotX - fm.stringWidth(texto) - 8,
                        yLinea + (fm.getAscent() - fm.getDescent()) / 2);
            }
        }

        private static Color colorMuestra(double temperatura, boolean enfriando, LimitesTermostato limites) {
            Color resultado;
            if (!limites.esSegura(temperatura)) {
                resultado = LIMITE;
            } else if (enfriando) {
                resultado = ENFRIANDO;
            } else {
                resultado = TEXTO;
            }
            return resultado;
        }

        private static int xDePaso(int indice, int divisiones, int plotX, int plotAncho) {
            return plotX + (int) Math.round((double) indice * plotAncho / divisiones);
        }

        private static int yDeTemperatura(double valor, int yTop, int yBottom,
                double minEscala, double maxEscala) {
            double proporcion = (valor - minEscala) / (maxEscala - minEscala);
            double clamped = Math.max(0.0, Math.min(1.0, proporcion));
            return yBottom - (int) Math.round(clamped * (yBottom - yTop));
        }
    }
}
