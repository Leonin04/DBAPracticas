package grupo101.practica3.grid.ui;

import grupo101.practica3.grid.modelo.Posicion;
import grupo101.practica3.grid.modelo.TipoObjetivo;
import grupo101.practica3.grid.modelo.VistaGrid;
import grupo101.practica3.protocolo.EventoMensaje;
import java.awt.BasicStroke;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.event.ActionEvent;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.util.HashSet;
import java.util.List;
import javax.swing.AbstractAction;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JSplitPane;
import javax.swing.JTextPane;
import javax.swing.KeyStroke;
import javax.swing.SwingUtilities;
import javax.swing.text.BadLocationException;
import javax.swing.text.Style;
import javax.swing.text.StyleConstants;
import javax.swing.text.StyledDocument;

/** Ventana de observación del rescate en Grid y de las comunicaciones FIPA en tiempo real. */
public final class VisorGrid {

    private static final int TOTAL_RENOS = 8;
    private static final int RADIO_SEGUIMIENTO = 18;

    private static final Color FONDO = new Color(15, 23, 42);
    private static final Color PANEL_SECUNDARIO = new Color(22, 33, 54);
    private static final Color BORDE_SUAVE = new Color(51, 65, 85);
    private static final Color TEXTO_PRINCIPAL = new Color(226, 232, 240);
    private static final Color TEXTO_ATENUADO = new Color(148, 163, 184);

    private static final Color DESCONOCIDA = new Color(30, 41, 59);
    private static final Color LIBRE = new Color(71, 85, 105);
    private static final Color VISITADA = new Color(37, 99, 135);
    private static final Color MURO = new Color(148, 95, 83);
    private static final Color AGENTE = new Color(103, 232, 249);
    private static final Color RENO = new Color(251, 191, 36);
    private static final Color RENO_RECOGIDO = new Color(52, 211, 153);
    private static final Color CABANA = new Color(74, 222, 128);

    private static final Color COLOR_SANTA = new Color(248, 113, 113);
    private static final Color COLOR_BUSCADOR = new Color(103, 232, 249);
    private static final Color COLOR_ELFO = new Color(110, 231, 183);
    private static final Color COLOR_RUDOLPH = new Color(251, 191, 36);
    private static final Color COLOR_PERFORMATIVA = new Color(196, 181, 253);

    private final JFrame ventana = new JFrame("DBA Lab · Práctica 3 · Rescate en Grid");
    private final JLabel reto = etiqueta("", 16, TEXTO_PRINCIPAL, Font.BOLD);
    private final JLabel runBadge = etiqueta("runId: —", 13, TEXTO_ATENUADO, Font.PLAIN);
    private final JLabel progresoMision = etiqueta("Fase: Esperando inicio   ·   Renos: 0 / 8   ·   Cabaña: Pendiente", 14, RENO, Font.BOLD);
    private final JLabel resumen = etiqueta("Esperando respuesta de DBA Lab…", 13, TEXTO_PRINCIPAL, Font.PLAIN);
    private final JLabel estado = etiqueta("Iniciando", 13, TEXTO_ATENUADO, Font.PLAIN);

    private final JButton botonCamara = crearBoton("Vista: Global (V)");
    private final JButton siguiente = crearBoton("Siguiente reto (S)");
    private final JButton limpiarChat = crearBoton("Limpiar");

    private final Tablero tablero = new Tablero();
    private final JTextPane areaMensajes = new JTextPane();
    private final JLabel contadorMensajes = etiqueta("0 mensajes", 12, TEXTO_ATENUADO, Font.PLAIN);
    private int totalMensajes;

    public VisorGrid(Runnable avanzar, Runnable cerrar) {
        JPanel contenido = new JPanel(new BorderLayout(0, 12));
        contenido.setBackground(FONDO);
        contenido.setBorder(BorderFactory.createEmptyBorder(14, 18, 14, 18));

        JPanel cabecera = construirCabecera(avanzar);
        JSplitPane centro = construirPanelCentral();
        JPanel pie = construirPie();

        contenido.add(cabecera, BorderLayout.NORTH);
        contenido.add(centro, BorderLayout.CENTER);
        contenido.add(pie, BorderLayout.SOUTH);

        ventana.setContentPane(contenido);
        ventana.setDefaultCloseOperation(JFrame.DISPOSE_ON_CLOSE);
        ventana.addWindowListener(new WindowAdapter() {
            @Override
            public void windowClosed(WindowEvent evento) {
                cerrar.run();
            }
        });
        registrarAtajos();
        ventana.pack();
        ventana.setMinimumSize(new Dimension(960, 560));
        ventana.setLocationByPlatform(true);
    }

    private JPanel construirCabecera(Runnable avanzar) {
        JPanel filaSuperior = new JPanel(new BorderLayout(12, 0));
        filaSuperior.setOpaque(false);

        JPanel infoIzquierda = new JPanel(new FlowLayout(FlowLayout.LEFT, 12, 0));
        infoIzquierda.setOpaque(false);
        infoIzquierda.add(reto);
        infoIzquierda.add(runBadge);

        JPanel controlesDerecha = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        controlesDerecha.setOpaque(false);
        botonCamara.addActionListener(e -> alternarCamara());
        siguiente.setEnabled(false);
        siguiente.addActionListener(e -> avanzar.run());
        controlesDerecha.add(botonCamara);
        controlesDerecha.add(siguiente);

        filaSuperior.add(infoIzquierda, BorderLayout.CENTER);
        filaSuperior.add(controlesDerecha, BorderLayout.EAST);

        JPanel bloqueEstado = new JPanel(new BorderLayout(0, 4));
        bloqueEstado.setOpaque(false);
        bloqueEstado.add(progresoMision, BorderLayout.NORTH);
        bloqueEstado.add(resumen, BorderLayout.SOUTH);

        JPanel cabecera = new JPanel(new BorderLayout(0, 8));
        cabecera.setOpaque(false);
        cabecera.add(filaSuperior, BorderLayout.NORTH);
        cabecera.add(bloqueEstado, BorderLayout.SOUTH);
        return cabecera;
    }

    private JSplitPane construirPanelCentral() {
        JPanel panelTablero = new JPanel(new BorderLayout());
        panelTablero.setBackground(FONDO);
        panelTablero.setBorder(BorderFactory.createLineBorder(BORDE_SUAVE, 1));
        panelTablero.add(tablero, BorderLayout.CENTER);

        JPanel panelChat = construirPanelComunicacion();

        JSplitPane split = new JSplitPane(JSplitPane.HORIZONTAL_SPLIT, panelTablero, panelChat);
        split.setOpaque(false);
        split.setBorder(null);
        split.setDividerSize(8);
        split.setResizeWeight(0.65);
        split.setContinuousLayout(true);
        return split;
    }

    private JPanel construirPanelComunicacion() {
        JPanel panelChat = new JPanel(new BorderLayout(0, 8));
        panelChat.setBackground(PANEL_SECUNDARIO);
        panelChat.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(BORDE_SUAVE, 1),
                BorderFactory.createEmptyBorder(10, 12, 10, 12)));
        panelChat.setPreferredSize(new Dimension(380, 500));

        JPanel cabeceraChat = new JPanel(new BorderLayout(8, 0));
        cabeceraChat.setOpaque(false);
        JLabel tituloChat = etiqueta("Comunicaciones FIPA (ACL)", 14, TEXTO_PRINCIPAL, Font.BOLD);
        JPanel derechaChat = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        derechaChat.setOpaque(false);
        derechaChat.add(contadorMensajes);
        limpiarChat.addActionListener(e -> limpiarMensajes());
        derechaChat.add(limpiarChat);
        cabeceraChat.add(tituloChat, BorderLayout.WEST);
        cabeceraChat.add(derechaChat, BorderLayout.EAST);

        areaMensajes.setEditable(false);
        areaMensajes.setBackground(PANEL_SECUNDARIO);
        areaMensajes.setForeground(TEXTO_PRINCIPAL);
        areaMensajes.setFont(new Font(Font.MONOSPACED, Font.PLAIN, 12));
        areaMensajes.setBorder(BorderFactory.createEmptyBorder(4, 4, 4, 4));
        inicializarEstilosChat();

        JScrollPane scroll = new JScrollPane(areaMensajes);
        scroll.setBorder(BorderFactory.createLineBorder(BORDE_SUAVE, 1));
        scroll.getViewport().setBackground(PANEL_SECUNDARIO);

        panelChat.add(cabeceraChat, BorderLayout.NORTH);
        panelChat.add(scroll, BorderLayout.CENTER);
        return panelChat;
    }

    private JPanel construirPie() {
        JLabel leyenda = etiqueta(
                "A Buscador   ·   R1-8 Reno activo   ·   C Cabaña   ·   ✓ Recogido   ·   Azul Visitada   ·   Gris Libre   ·   Marrón Muro",
                12, TEXTO_ATENUADO, Font.PLAIN);
        JPanel pie = new JPanel(new BorderLayout(0, 6));
        pie.setOpaque(false);
        pie.add(leyenda, BorderLayout.NORTH);
        pie.add(estado, BorderLayout.SOUTH);
        return pie;
    }

    private void registrarAtajos() {
        var raiz = ventana.getRootPane();
        var inputMap = raiz.getInputMap(JComponent.WHEN_IN_FOCUSED_WINDOW);
        var actionMap = raiz.getActionMap();

        inputMap.put(KeyStroke.getKeyStroke("pressed S"), "siguiente");
        actionMap.put("siguiente", new AbstractAction() {
            @Override
            public void actionPerformed(ActionEvent evento) {
                if (siguiente.isEnabled()) {
                    siguiente.doClick();
                }
            }
        });

        inputMap.put(KeyStroke.getKeyStroke("pressed V"), "alternarCamara");
        actionMap.put("alternarCamara", new AbstractAction() {
            @Override
            public void actionPerformed(ActionEvent evento) {
                alternarCamara();
            }
        });
    }

    private void alternarCamara() {
        tablero.seguirAgente = !tablero.seguirAgente;
        if (tablero.seguirAgente) {
            botonCamara.setText("Vista: Seguir agente (V)");
        } else {
            botonCamara.setText("Vista: Global (V)");
        }
        tablero.repaint();
    }

    public void mostrar() {
        ventana.setVisible(true);
    }

    public void cerrarVentana() {
        if (ventana.isDisplayable()) {
            ventana.dispose();
        }
    }

    public void iniciarReto(long id, int numero, int total) {
        SwingUtilities.invokeLater(() -> {
            reto.setText("Reto " + numero + " de " + total + "  ·  challengeId " + id);
            runBadge.setText("runId: —");
            siguiente.setEnabled(false);
            progresoMision.setText("Fase: Iniciando   ·   Renos: 0 / " + TOTAL_RENOS + "   ·   Cabaña: Pendiente");
            resumen.setText("Esperando respuesta de DBA Lab…");
            estado.setText("Iniciando");
            tablero.vista = null;
            tablero.repaint();
            limpiarMensajesInterno();
        });
    }

    public void habilitarSiguiente(boolean disponible) {
        SwingUtilities.invokeLater(() -> siguiente.setEnabled(disponible));
    }

    public void mostrarError(String mensaje) {
        SwingUtilities.invokeLater(() -> estado.setText("Error · " + mensaje));
    }

    /** Actualiza el resumen, la barra de misión y repinta el tablero con la última instantánea. */
    public void actualizar(VistaGrid vista) {
        SwingUtilities.invokeLater(() -> {
            if (ventana.isDisplayable() && vista != null) {
                String textoSiguiente = vista.siguiente() == null ? "—" : vista.siguiente().toString();
                String textoEnergia = vista.energia() == null ? "—" : vista.energia().toString();
                String textoModo = vista.modo() == null ? "Navegación" : vista.modo();
                String textoFase = vista.fase() == null ? "En curso" : vista.fase();

                if (vista.runId() != null && !vista.runId().isBlank()) {
                    runBadge.setText("runId: " + vista.runId());
                }

                int recogidos = vista.renosRecogidos().size();
                String estadoCabana = determinarEstadoCabana(vista);
                progresoMision.setText("Fase: " + textoFase + "   ·   Renos: " + recogidos + " / " + TOTAL_RENOS
                        + "   ·   Cabaña: " + estadoCabana);

                resumen.setText(textoModo + "   ·   Siguiente: " + textoSiguiente
                        + "   ·   Pasos: " + vista.movimientos() + "   ·   Energía: " + textoEnergia);
                estado.setText(vista.estado());
                tablero.vista = vista;
                tablero.repaint();
            }
        });
    }

    /** Actualiza únicamente la cabecera de fase/progreso entre mensajes o antes del primer paso. */
    public void actualizarProgreso(String runId, String fase, int renosRecogidos,
            boolean cabanaHabilitada, String textoEstado) {
        SwingUtilities.invokeLater(() -> {
            if (ventana.isDisplayable()) {
                if (runId != null && !runId.isBlank()) {
                    runBadge.setText("runId: " + runId);
                }
                String estadoCabana = cabanaHabilitada ? "Habilitada" : "Pendiente";
                String textoFase = fase == null ? "En curso" : fase;
                progresoMision.setText("Fase: " + textoFase + "   ·   Renos: "
                        + Math.min(renosRecogidos, TOTAL_RENOS) + " / " + TOTAL_RENOS
                        + "   ·   Cabaña: " + estadoCabana);
                if (textoEstado != null && !textoEstado.isBlank()) {
                    estado.setText(textoEstado);
                }
            }
        });
    }

    /** Añade un mensaje FIPA ACL al panel lateral con código de color por agente. */
    public void registrarMensaje(EventoMensaje evento) {
        if (evento == null) {
            return;
        }
        SwingUtilities.invokeLater(() -> {
            if (ventana.isDisplayable()) {
                StyledDocument doc = areaMensajes.getStyledDocument();
                try {
                    doc.insertString(doc.getLength(), "[" + evento.hora() + "] ", doc.getStyle("meta"));
                    doc.insertString(doc.getLength(), evento.emisor(), doc.getStyle(estiloAgente(evento.emisor())));
                    doc.insertString(doc.getLength(), " → ", doc.getStyle("meta"));
                    doc.insertString(doc.getLength(), evento.receptor() + " ", doc.getStyle(estiloAgente(evento.receptor())));
                    doc.insertString(doc.getLength(), "[" + evento.performativa() + "]", doc.getStyle("performativa"));
                    if (!evento.conversationId().isBlank()) {
                        doc.insertString(doc.getLength(), " (" + evento.conversationId() + ")", doc.getStyle("meta"));
                    }
                    doc.insertString(doc.getLength(), "\n  " + evento.contenido() + "\n\n", doc.getStyle("cuerpo"));

                    totalMensajes++;
                    contadorMensajes.setText(totalMensajes + (totalMensajes == 1 ? " mensaje" : " mensajes"));
                    areaMensajes.setCaretPosition(doc.getLength());
                } catch (BadLocationException ignored) {
                    // No ocurre al insertar al final del documento.
                }
            }
        });
    }

    private void limpiarMensajes() {
        SwingUtilities.invokeLater(this::limpiarMensajesInterno);
    }

    private void limpiarMensajesInterno() {
        areaMensajes.setText("");
        totalMensajes = 0;
        contadorMensajes.setText("0 mensajes");
    }

    private void inicializarEstilosChat() {
        StyledDocument doc = areaMensajes.getStyledDocument();
        crearEstilo(doc, "meta", TEXTO_ATENUADO, false);
        crearEstilo(doc, "cuerpo", TEXTO_PRINCIPAL, false);
        crearEstilo(doc, "performativa", COLOR_PERFORMATIVA, true);
        crearEstilo(doc, "santa", COLOR_SANTA, true);
        crearEstilo(doc, "buscador", COLOR_BUSCADOR, true);
        crearEstilo(doc, "elfo", COLOR_ELFO, true);
        crearEstilo(doc, "rudolph", COLOR_RUDOLPH, true);
    }

    private static void crearEstilo(StyledDocument doc, String nombre, Color color, boolean negrita) {
        Style style = doc.addStyle(nombre, null);
        StyleConstants.setForeground(style, color);
        StyleConstants.setBold(style, negrita);
    }

    private static String estiloAgente(String nombreAgente) {
        String lower = nombreAgente.toLowerCase();
        if (lower.contains("santa")) {
            return "santa";
        }
        if (lower.contains("elfo") || lower.contains("elf")) {
            return "elfo";
        }
        if (lower.contains("rudolph")) {
            return "rudolph";
        }
        return "buscador";
    }

    private static String determinarEstadoCabana(VistaGrid vista) {
        if (vista.tipoObjetivo() == TipoObjetivo.CABANA) {
            if (vista.objetivo() != null && vista.objetivo().equals(vista.posicion())) {
                return "En cabaña";
            }
            return "Habilitada";
        }
        if (vista.renosRecogidos().size() >= TOTAL_RENOS) {
            return "Habilitada";
        }
        return "Pendiente";
    }

    private static JLabel etiqueta(String texto, int tamano, Color color, int estiloFuente) {
        JLabel etiqueta = new JLabel(texto);
        etiqueta.setForeground(color);
        etiqueta.setFont(new Font(Font.SANS_SERIF, estiloFuente, tamano));
        return etiqueta;
    }

    private static JButton crearBoton(String texto) {
        JButton boton = new JButton(texto);
        boton.setFocusPainted(false);
        return boton;
    }

    /** Panel de renderizado del tablero optimizado para trabajar en O(celdas conocidas). */
    private static final class Tablero extends JPanel {

        private VistaGrid vista;
        private boolean seguirAgente;

        Tablero() {
            setPreferredSize(new Dimension(660, 500));
            setBackground(FONDO);
        }

        @Override
        protected void paintComponent(Graphics original) {
            super.paintComponent(original);
            if (vista == null) {
                return;
            }

            RangoVista rango = calcularRango();
            if (rango == null) {
                return;
            }

            int columnas = rango.maxX - rango.minX + 1;
            int filas = rango.maxY - rango.minY + 1;
            int lado = Math.max(1, Math.min(48, Math.min(getWidth() / columnas, getHeight() / filas)));
            int origenX = (getWidth() - lado * columnas) / 2;
            int origenY = (getHeight() - lado * filas) / 2;

            Graphics2D g = (Graphics2D) original.create();
            try {
                g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g.setFont(new Font(Font.SANS_SERIF, Font.BOLD, Math.max(9, lado / 2)));

                // Fondo del área descubierta del mapa en una sola operación (evita O(W*H)).
                g.setColor(DESCONOCIDA);
                g.fillRect(origenX, origenY, lado * columnas, lado * filas);

                int arco = lado >= 8 ? 5 : 0;
                int tamano = Math.max(1, lado - (lado >= 6 ? 2 : 0));

                for (Posicion pos : vista.libres()) {
                    dibujarCelda(g, pos, rango, origenX, origenY, lado, tamano, arco, LIBRE);
                }
                for (Posicion pos : vista.visitadas()) {
                    dibujarCelda(g, pos, rango, origenX, origenY, lado, tamano, arco, VISITADA);
                }
                for (Posicion pos : vista.bloqueadas()) {
                    dibujarCelda(g, pos, rango, origenX, origenY, lado, tamano, arco, MURO);
                }

                List<Posicion> recogidos = vista.renosRecogidos();
                for (int i = 0; i < recogidos.size(); i++) {
                    Posicion pos = recogidos.get(i);
                    dibujarCelda(g, pos, rango, origenX, origenY, lado, tamano, arco, RENO_RECOGIDO);
                    dibujarEtiquetaCelda(g, pos, rango, origenX, origenY, lado, "✓");
                }

                Posicion objetivo = vista.objetivo();
                if (objetivo != null) {
                    Color colorObj = vista.tipoObjetivo() == TipoObjetivo.CABANA ? CABANA : RENO;
                    dibujarCelda(g, objetivo, rango, origenX, origenY, lado, tamano, arco, colorObj);
                    String etiquetaObj = etiquetaObjetivo();
                    dibujarEtiquetaCelda(g, objetivo, rango, origenX, origenY, lado, etiquetaObj);
                    dibujarHaloSiPequeno(g, objetivo, rango, origenX, origenY, lado, colorObj);
                }

                Posicion agente = vista.posicion();
                if (agente != null) {
                    dibujarCelda(g, agente, rango, origenX, origenY, lado, tamano, arco, AGENTE);
                    String marcaAgente = agente.equals(objetivo) ? "✓" : "A";
                    dibujarEtiquetaCelda(g, agente, rango, origenX, origenY, lado, marcaAgente);
                    dibujarHaloSiPequeno(g, agente, rango, origenX, origenY, lado, AGENTE);
                }
            } finally {
                g.dispose();
            }
        }

        private RangoVista calcularRango() {
            if (seguirAgente && vista.posicion() != null) {
                Posicion p = vista.posicion();
                return new RangoVista(
                        p.x() - RADIO_SEGUIMIENTO,
                        p.x() + RADIO_SEGUIMIENTO,
                        p.y() - RADIO_SEGUIMIENTO,
                        p.y() + RADIO_SEGUIMIENTO);
            }

            var celdas = new HashSet<Posicion>(vista.libres());
            celdas.addAll(vista.bloqueadas());
            celdas.addAll(vista.renosRecogidos());
            if (vista.posicion() != null) {
                celdas.add(vista.posicion());
            }
            if (vista.objetivo() != null) {
                celdas.add(vista.objetivo());
            }
            if (celdas.isEmpty()) {
                return null;
            }

            int minX = Integer.MAX_VALUE;
            int maxX = Integer.MIN_VALUE;
            int minY = Integer.MAX_VALUE;
            int maxY = Integer.MIN_VALUE;
            for (Posicion c : celdas) {
                if (c.x() < minX) minX = c.x();
                if (c.x() > maxX) maxX = c.x();
                if (c.y() < minY) minY = c.y();
                if (c.y() > maxY) maxY = c.y();
            }
            return new RangoVista(minX, maxX, minY, maxY);
        }

        private void dibujarCelda(Graphics2D g, Posicion pos, RangoVista rango,
                int origenX, int origenY, int lado, int tamano, int arco, Color color) {
            if (!rango.contiene(pos)) {
                return;
            }
            int px = origenX + lado * (pos.x() - rango.minX);
            int py = origenY + lado * (pos.y() - rango.minY);
            g.setColor(color);
            if (arco > 0) {
                g.fillRoundRect(px, py, tamano, tamano, arco, arco);
            } else {
                g.fillRect(px, py, tamano, tamano);
            }
        }

        private void dibujarEtiquetaCelda(Graphics2D g, Posicion pos, RangoVista rango,
                int origenX, int origenY, int lado, String marca) {
            if (lado < 14 || !rango.contiene(pos)) {
                return;
            }
            int px = origenX + lado * (pos.x() - rango.minX);
            int py = origenY + lado * (pos.y() - rango.minY);
            var fuente = g.getFontMetrics();
            g.setColor(FONDO);
            g.drawString(marca, px + (lado - fuente.stringWidth(marca)) / 2,
                    py + (lado + fuente.getAscent() - fuente.getDescent()) / 2);
        }

        private void dibujarHaloSiPequeno(Graphics2D g, Posicion pos, RangoVista rango,
                int origenX, int origenY, int lado, Color color) {
            if (lado >= 8 || !rango.contiene(pos)) {
                return;
            }
            int cx = origenX + lado * (pos.x() - rango.minX) + lado / 2;
            int cy = origenY + lado * (pos.y() - rango.minY) + lado / 2;
            g.setColor(color);
            g.setStroke(new BasicStroke(2f));
            g.drawOval(cx - 6, cy - 6, 12, 12);
        }

        private String etiquetaObjetivo() {
            if (vista.tipoObjetivo() == TipoObjetivo.CABANA) {
                return "C";
            }
            if (vista.idObjetivo() != null) {
                return "R" + vista.idObjetivo();
            }
            return "R";
        }

        private record RangoVista(int minX, int maxX, int minY, int maxY) {
            boolean contiene(Posicion p) {
                return p.x() >= minX && p.x() <= maxX && p.y() >= minY && p.y() <= maxY;
            }
        }
    }
}
