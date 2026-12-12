package grupo101.practica3.grid.ui;

import grupo101.practica3.grid.modelo.Posicion;
import grupo101.practica3.grid.modelo.TipoObjetivo;
import grupo101.practica3.grid.modelo.VistaGrid;
import grupo101.practica3.protocolo.EventoMensaje;
import java.awt.BasicStroke;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Point;
import java.awt.Rectangle;
import java.awt.RenderingHints;
import java.awt.event.ActionEvent;
import java.awt.event.ComponentAdapter;
import java.awt.event.ComponentEvent;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.event.MouseWheelEvent;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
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
import javax.swing.JViewport;
import javax.swing.KeyStroke;
import javax.swing.ScrollPaneConstants;
import javax.swing.SwingUtilities;
import javax.swing.text.BadLocationException;
import javax.swing.text.Style;
import javax.swing.text.StyleConstants;
import javax.swing.text.StyledDocument;

/** Ventana de observación del rescate en Grid y de las comunicaciones FIPA en tiempo real. */
public final class VisorGrid {

    private static final int TOTAL_RENOS = 8;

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

    private final JButton botonZoomMenos = crearBoton("−");
    private final JButton botonZoomMas = crearBoton("+");
    private final JButton botonAjustar = crearBoton("Ajustar (0)");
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
        botonZoomMenos.setToolTipText("Alejar (− o rueda hacia abajo)");
        botonZoomMas.setToolTipText("Acercar (+ o rueda hacia arriba)");
        botonAjustar.setToolTipText("Encajar el mapa completo en pantalla (0)");
        botonZoomMenos.addActionListener(e -> tablero.aplicarZoomCentro(1.0 / Tablero.FACTOR_ZOOM));
        botonZoomMas.addActionListener(e -> tablero.aplicarZoomCentro(Tablero.FACTOR_ZOOM));
        botonAjustar.addActionListener(e -> activarVistaGlobal());
        botonCamara.addActionListener(e -> alternarCamara());
        siguiente.setEnabled(false);
        siguiente.addActionListener(e -> avanzar.run());
        controlesDerecha.add(botonZoomMenos);
        controlesDerecha.add(botonZoomMas);
        controlesDerecha.add(botonAjustar);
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
        JScrollPane scrollTablero = new JScrollPane(tablero,
                ScrollPaneConstants.VERTICAL_SCROLLBAR_AS_NEEDED,
                ScrollPaneConstants.HORIZONTAL_SCROLLBAR_AS_NEEDED);
        scrollTablero.setBorder(null);
        scrollTablero.setWheelScrollingEnabled(false);
        scrollTablero.getViewport().setBackground(FONDO);
        scrollTablero.getHorizontalScrollBar().setUnitIncrement(24);
        scrollTablero.getVerticalScrollBar().setUnitIncrement(24);
        scrollTablero.getViewport().addComponentListener(new ComponentAdapter() {
            @Override
            public void componentResized(ComponentEvent evento) {
                tablero.alRedimensionarViewport();
            }
        });
        tablero.vincularScroll(scrollTablero, this::actualizarEtiquetaCamara);

        JPanel panelTablero = new JPanel(new BorderLayout());
        panelTablero.setBackground(FONDO);
        panelTablero.setBorder(BorderFactory.createLineBorder(BORDE_SUAVE, 1));
        panelTablero.add(scrollTablero, BorderLayout.CENTER);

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
                "A Buscador · R1-8 Reno · C Cabaña · ✓ Recogido · Rueda/+/-: zoom · Arrastrar/barras: mover · V: seguir · 0: ajustar",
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

        inputMap.put(KeyStroke.getKeyStroke("pressed 0"), "ajustarVista");
        inputMap.put(KeyStroke.getKeyStroke("pressed NUMPAD0"), "ajustarVista");
        actionMap.put("ajustarVista", new AbstractAction() {
            @Override
            public void actionPerformed(ActionEvent evento) {
                activarVistaGlobal();
            }
        });

        inputMap.put(KeyStroke.getKeyStroke("pressed PLUS"), "acercar");
        inputMap.put(KeyStroke.getKeyStroke("pressed EQUALS"), "acercar");
        inputMap.put(KeyStroke.getKeyStroke("pressed ADD"), "acercar");
        inputMap.put(KeyStroke.getKeyStroke("typed +"), "acercar");
        actionMap.put("acercar", new AbstractAction() {
            @Override
            public void actionPerformed(ActionEvent evento) {
                tablero.aplicarZoomCentro(Tablero.FACTOR_ZOOM);
            }
        });

        inputMap.put(KeyStroke.getKeyStroke("pressed MINUS"), "alejar");
        inputMap.put(KeyStroke.getKeyStroke("pressed SUBTRACT"), "alejar");
        inputMap.put(KeyStroke.getKeyStroke("typed -"), "alejar");
        actionMap.put("alejar", new AbstractAction() {
            @Override
            public void actionPerformed(ActionEvent evento) {
                tablero.aplicarZoomCentro(1.0 / Tablero.FACTOR_ZOOM);
            }
        });
    }

    private void alternarCamara() {
        tablero.alternarModoSeguimiento();
        actualizarEtiquetaCamara();
    }

    private void activarVistaGlobal() {
        tablero.activarModoGlobal();
        actualizarEtiquetaCamara();
    }

    private void actualizarEtiquetaCamara() {
        switch (tablero.modo()) {
            case GLOBAL -> botonCamara.setText("Vista: Global (V)");
            case SEGUIR_AGENTE -> botonCamara.setText("Vista: Seguir (V)");
            case LIBRE -> botonCamara.setText("Vista: Libre (V)");
        }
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
            tablero.reiniciarVista();
            actualizarEtiquetaCamara();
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
                tablero.actualizarVista(vista);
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

    /** Panel de renderizado del tablero con zoom continuo, scroll y arrastre en O(celdas conocidas). */
    private static final class Tablero extends JPanel {

        private enum ModoCamara {
            GLOBAL,
            SEGUIR_AGENTE,
            LIBRE
        }

        private static final int MARGEN_PX = 16;
        private static final double ESCALA_MIN_GLOBAL = 0.05;
        private static final double ESCALA_MIN_MANUAL = 0.20;
        private static final double ESCALA_MAX = 48.0;
        private static final double ESCALA_SEGUIMIENTO_DEFECTO = 14.0;
        private static final double FACTOR_ZOOM = 1.25;

        private VistaGrid vista;
        private RangoVista rangoActual;
        private ModoCamara modo = ModoCamara.GLOBAL;
        private double escalaManual = ESCALA_SEGUIMIENTO_DEFECTO;
        private double escalaActual = 1.0;

        private JScrollPane scrollPane;
        private Runnable alCambiarModo;

        private boolean arrastrando;
        private int arrastreScreenX;
        private int arrastreScreenY;
        private Point arrastreViewPos;

        Tablero() {
            setPreferredSize(new Dimension(660, 500));
            setBackground(FONDO);
            registrarEventosRaton();
        }

        void vincularScroll(JScrollPane scroll, Runnable callbackModo) {
            this.scrollPane = scroll;
            this.alCambiarModo = callbackModo;
        }

        ModoCamara modo() {
            return modo;
        }

        void reiniciarVista() {
            vista = null;
            rangoActual = null;
            modo = ModoCamara.GLOBAL;
            escalaManual = ESCALA_SEGUIMIENTO_DEFECTO;
            escalaActual = 1.0;
            actualizarDimensionPreferida();
            repaint();
        }

        void alternarModoSeguimiento() {
            if (modo == ModoCamara.GLOBAL) {
                modo = ModoCamara.SEGUIR_AGENTE;
                if (escalaManual < 6.0) {
                    escalaManual = ESCALA_SEGUIMIENTO_DEFECTO;
                }
                actualizarDimensionPreferida();
                validarScroll();
                centrarEnAgente();
            } else {
                modo = ModoCamara.GLOBAL;
                actualizarDimensionPreferida();
                validarScroll();
            }
            repaint();
        }

        void activarModoGlobal() {
            modo = ModoCamara.GLOBAL;
            actualizarDimensionPreferida();
            validarScroll();
            repaint();
        }

        void alRedimensionarViewport() {
            actualizarDimensionPreferida();
            if (modo == ModoCamara.SEGUIR_AGENTE) {
                validarScroll();
                centrarEnAgente();
            }
            repaint();
        }

        void actualizarVista(VistaGrid nuevaVista) {
            RangoVista rangoPrevio = rangoActual;
            this.vista = nuevaVista;
            this.rangoActual = calcularRango(nuevaVista);

            boolean cambioTamano = actualizarDimensionPreferida();
            if (cambioTamano) {
                validarScroll();
            }

            if (modo == ModoCamara.SEGUIR_AGENTE) {
                centrarEnAgente();
            } else if (modo == ModoCamara.LIBRE && rangoPrevio != null && rangoActual != null) {
                int deltaMinX = rangoPrevio.minX() - rangoActual.minX();
                int deltaMinY = rangoPrevio.minY() - rangoActual.minY();
                if (deltaMinX != 0 || deltaMinY != 0) {
                    compensarDesplazamientoOrigen(deltaMinX, deltaMinY);
                }
            }
            repaint();
        }

        void aplicarZoomCentro(double factor) {
            if (vista == null || rangoActual == null || scrollPane == null) {
                return;
            }
            JViewport vp = scrollPane.getViewport();
            Point pos = vp.getViewPosition();
            Dimension ext = vp.getExtentSize();
            aplicarZoomEnPunto(factor, pos.x + ext.width / 2, pos.y + ext.height / 2);
        }

        private void registrarEventosRaton() {
            addMouseWheelListener(this::alGirarRueda);
            var adaptadorArrastre = new MouseAdapter() {
                @Override
                public void mousePressed(MouseEvent e) {
                    alPulsarRaton(e);
                }

                @Override
                public void mouseDragged(MouseEvent e) {
                    alArrastrarRaton(e);
                }

                @Override
                public void mouseReleased(MouseEvent e) {
                    alSoltarRaton();
                }
            };
            addMouseListener(adaptadorArrastre);
            addMouseMotionListener(adaptadorArrastre);
        }

        private void alGirarRueda(MouseWheelEvent e) {
            if (vista == null || rangoActual == null || e.getWheelRotation() == 0) {
                return;
            }
            double factor = e.getWheelRotation() < 0 ? FACTOR_ZOOM : (1.0 / FACTOR_ZOOM);
            aplicarZoomEnPunto(factor, e.getX(), e.getY());
        }

        private void alPulsarRaton(MouseEvent e) {
            if (!SwingUtilities.isLeftMouseButton(e) || scrollPane == null) {
                return;
            }
            arrastrando = true;
            arrastreScreenX = e.getXOnScreen();
            arrastreScreenY = e.getYOnScreen();
            arrastreViewPos = new Point(scrollPane.getViewport().getViewPosition());
            setCursor(Cursor.getPredefinedCursor(Cursor.MOVE_CURSOR));
        }

        private void alArrastrarRaton(MouseEvent e) {
            if (!arrastrando || scrollPane == null || arrastreViewPos == null) {
                return;
            }
            if (modo == ModoCamara.SEGUIR_AGENTE) {
                modo = ModoCamara.LIBRE;
                notificarCambioModo();
            }
            int dx = e.getXOnScreen() - arrastreScreenX;
            int dy = e.getYOnScreen() - arrastreScreenY;
            moverViewport(arrastreViewPos.x - dx, arrastreViewPos.y - dy);
        }

        private void alSoltarRaton() {
            arrastrando = false;
            arrastreViewPos = null;
            setCursor(Cursor.getDefaultCursor());
        }

        private void aplicarZoomEnPunto(double factor, int mouseX, int mouseY) {
            if (vista == null || rangoActual == null || scrollPane == null) {
                return;
            }
            JViewport vp = scrollPane.getViewport();
            Point viewPosPrevio = vp.getViewPosition();
            int offsetViewportX = mouseX - viewPosPrevio.x;
            int offsetViewportY = mouseY - viewPosPrevio.y;

            double escalaPrevia = escalaActual;
            Dimension tamanoPrevio = getTamanoActual();
            double origenPrevioX = calcularOrigen(tamanoPrevio.width, rangoActual.columnas(), escalaPrevia);
            double origenPrevioY = calcularOrigen(tamanoPrevio.height, rangoActual.filas(), escalaPrevia);
            double mundoX = (mouseX - origenPrevioX) / escalaPrevia;
            double mundoY = (mouseY - origenPrevioY) / escalaPrevia;

            if (modo == ModoCamara.GLOBAL) {
                modo = ModoCamara.LIBRE;
                escalaManual = limitarEscalaManual(escalaPrevia * factor);
                notificarCambioModo();
            } else {
                escalaManual = limitarEscalaManual(escalaManual * factor);
            }

            actualizarDimensionPreferida();
            validarScroll();

            if (modo == ModoCamara.SEGUIR_AGENTE) {
                centrarEnAgente();
            } else {
                Dimension nuevoTamano = getTamanoActual();
                double nuevoOrigenX = calcularOrigen(nuevoTamano.width, rangoActual.columnas(), escalaActual);
                double nuevoOrigenY = calcularOrigen(nuevoTamano.height, rangoActual.filas(), escalaActual);
                int nuevoViewX = (int) Math.round(nuevoOrigenX + mundoX * escalaActual - offsetViewportX);
                int nuevoViewY = (int) Math.round(nuevoOrigenY + mundoY * escalaActual - offsetViewportY);
                moverViewport(nuevoViewX, nuevoViewY);
            }
            repaint();
        }

        private boolean actualizarDimensionPreferida() {
            Dimension viewport = getTamanoViewport();
            int anchoMin = Math.max(1, viewport.width);
            int altoMin = Math.max(1, viewport.height);

            Dimension nuevoPref;
            if (rangoActual == null) {
                escalaActual = modo == ModoCamara.GLOBAL ? 1.0 : escalaManual;
                nuevoPref = new Dimension(anchoMin, altoMin);
            } else if (modo == ModoCamara.GLOBAL) {
                double availW = Math.max(1.0, anchoMin - 2.0 * MARGEN_PX);
                double availH = Math.max(1.0, altoMin - 2.0 * MARGEN_PX);
                escalaActual = Math.max(
                        ESCALA_MIN_GLOBAL,
                        Math.min(ESCALA_MAX, Math.min(availW / rangoActual.columnas(), availH / rangoActual.filas())));
                nuevoPref = new Dimension(anchoMin, altoMin);
            } else {
                escalaActual = escalaManual;
                int prefW = Math.max(anchoMin, (int) Math.ceil(rangoActual.columnas() * escalaActual) + 2 * MARGEN_PX);
                int prefH = Math.max(altoMin, (int) Math.ceil(rangoActual.filas() * escalaActual) + 2 * MARGEN_PX);
                nuevoPref = new Dimension(prefW, prefH);
            }

            boolean cambiado = !nuevoPref.equals(getPreferredSize());
            if (cambiado) {
                setPreferredSize(nuevoPref);
                revalidate();
            }
            return cambiado;
        }

        private void validarScroll() {
            if (scrollPane != null) {
                scrollPane.validate();
            }
        }

        private void centrarEnAgente() {
            if (scrollPane == null || vista == null || vista.posicion() == null || rangoActual == null) {
                return;
            }
            Dimension tamano = getTamanoActual();
            double origenX = calcularOrigen(tamano.width, rangoActual.columnas(), escalaActual);
            double origenY = calcularOrigen(tamano.height, rangoActual.filas(), escalaActual);
            Posicion p = vista.posicion();
            double cx = origenX + (p.x() - rangoActual.minX() + 0.5) * escalaActual;
            double cy = origenY + (p.y() - rangoActual.minY() + 0.5) * escalaActual;

            Dimension ext = scrollPane.getViewport().getExtentSize();
            moverViewport((int) Math.round(cx - ext.width / 2.0), (int) Math.round(cy - ext.height / 2.0));
        }

        private void compensarDesplazamientoOrigen(int deltaMinX, int deltaMinY) {
            if (scrollPane == null) {
                return;
            }
            Point actual = scrollPane.getViewport().getViewPosition();
            int nuevoX = (int) Math.round(actual.x + deltaMinX * escalaActual);
            int nuevoY = (int) Math.round(actual.y + deltaMinY * escalaActual);
            moverViewport(nuevoX, nuevoY);
        }

        private void moverViewport(int x, int y) {
            if (scrollPane == null) {
                return;
            }
            JViewport vp = scrollPane.getViewport();
            Dimension ext = vp.getExtentSize();
            Dimension vistaDim = getTamanoActual();
            int maxX = Math.max(0, vistaDim.width - ext.width);
            int maxY = Math.max(0, vistaDim.height - ext.height);
            int clampedX = Math.max(0, Math.min(x, maxX));
            int clampedY = Math.max(0, Math.min(y, maxY));
            Point actual = vp.getViewPosition();
            if (actual.x != clampedX || actual.y != clampedY) {
                vp.setViewPosition(new Point(clampedX, clampedY));
            }
        }

        private Dimension getTamanoViewport() {
            if (scrollPane != null) {
                Dimension ext = scrollPane.getViewport().getExtentSize();
                if (ext.width > 0 && ext.height > 0) {
                    return ext;
                }
            }
            return new Dimension(Math.max(1, getWidth()), Math.max(1, getHeight()));
        }

        private Dimension getTamanoActual() {
            Dimension pref = getPreferredSize();
            return new Dimension(Math.max(getWidth(), pref.width), Math.max(getHeight(), pref.height));
        }

        private void notificarCambioModo() {
            if (alCambiarModo != null) {
                alCambiarModo.run();
            }
        }

        private static double limitarEscalaManual(double escala) {
            return Math.max(ESCALA_MIN_MANUAL, Math.min(ESCALA_MAX, escala));
        }

        private static double calcularOrigen(int anchoPanel, int celdas, double escala) {
            return Math.max((double) MARGEN_PX, (anchoPanel - celdas * escala) / 2.0);
        }

        @Override
        protected void paintComponent(Graphics original) {
            super.paintComponent(original);
            if (vista == null) {
                return;
            }

            RangoVista rango = rangoActual != null ? rangoActual : calcularRango(vista);
            if (rango == null) {
                return;
            }

            int columnas = rango.columnas();
            int filas = rango.filas();
            double escala;
            if (modo == ModoCamara.GLOBAL) {
                double availW = Math.max(1.0, getWidth() - 2.0 * MARGEN_PX);
                double availH = Math.max(1.0, getHeight() - 2.0 * MARGEN_PX);
                escala = Math.max(ESCALA_MIN_GLOBAL, Math.min(ESCALA_MAX, Math.min(availW / columnas, availH / filas)));
            } else {
                escala = escalaManual;
            }
            escalaActual = escala;

            double origenX = calcularOrigen(getWidth(), columnas, escala);
            double origenY = calcularOrigen(getHeight(), filas, escala);
            int tamano = escala >= 6.0 ? Math.max(1, (int) Math.round(escala) - 2) : Math.max(1, (int) Math.ceil(escala));
            int arco = escala >= 8.0 ? 5 : 0;
            int ladoCelda = Math.max(1, (int) Math.round(escala));

            Graphics2D g = (Graphics2D) original.create();
            try {
                Rectangle clip = g.getClipBounds();
                if (escala >= 6.0) {
                    g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                }

                // Fondo del área descubierta del mapa en una sola operación (evita O(W*H)).
                g.setColor(DESCONOCIDA);
                g.fillRect(
                        (int) Math.floor(origenX),
                        (int) Math.floor(origenY),
                        Math.max(1, (int) Math.ceil(columnas * escala)),
                        Math.max(1, (int) Math.ceil(filas * escala)));

                for (Posicion pos : vista.libres()) {
                    dibujarCelda(g, clip, pos, rango, origenX, origenY, escala, tamano, arco, LIBRE);
                }
                for (Posicion pos : vista.visitadas()) {
                    dibujarCelda(g, clip, pos, rango, origenX, origenY, escala, tamano, arco, VISITADA);
                }
                for (Posicion pos : vista.bloqueadas()) {
                    dibujarCelda(g, clip, pos, rango, origenX, origenY, escala, tamano, arco, MURO);
                }

                g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g.setFont(new Font(Font.SANS_SERIF, Font.BOLD, Math.max(9, ladoCelda / 2)));

                List<Posicion> recogidos = vista.renosRecogidos();
                for (int i = 0; i < recogidos.size(); i++) {
                    Posicion pos = recogidos.get(i);
                    dibujarCelda(g, clip, pos, rango, origenX, origenY, escala, tamano, arco, RENO_RECOGIDO);
                    dibujarEtiquetaCelda(g, pos, rango, origenX, origenY, escala, ladoCelda, "✓");
                    dibujarPuntoSiPequeno(g, pos, rango, origenX, origenY, escala, RENO_RECOGIDO);
                }

                Posicion objetivo = vista.objetivo();
                if (objetivo != null) {
                    Color colorObj = vista.tipoObjetivo() == TipoObjetivo.CABANA ? CABANA : RENO;
                    dibujarCelda(g, clip, objetivo, rango, origenX, origenY, escala, tamano, arco, colorObj);
                    dibujarEtiquetaCelda(g, objetivo, rango, origenX, origenY, escala, ladoCelda, etiquetaObjetivo());
                    dibujarHaloSiPequeno(g, objetivo, rango, origenX, origenY, escala, colorObj);
                }

                Posicion agente = vista.posicion();
                if (agente != null) {
                    dibujarCelda(g, clip, agente, rango, origenX, origenY, escala, tamano, arco, AGENTE);
                    String marcaAgente = agente.equals(objetivo) ? "✓" : "A";
                    dibujarEtiquetaCelda(g, agente, rango, origenX, origenY, escala, ladoCelda, marcaAgente);
                    dibujarHaloSiPequeno(g, agente, rango, origenX, origenY, escala, AGENTE);
                }
            } finally {
                g.dispose();
            }
        }

        private static RangoVista calcularRango(VistaGrid v) {
            if (v == null) {
                return null;
            }
            int[] limites = {Integer.MAX_VALUE, Integer.MIN_VALUE, Integer.MAX_VALUE, Integer.MIN_VALUE};
            expandirLimites(limites, v.libres());
            expandirLimites(limites, v.visitadas());
            expandirLimites(limites, v.bloqueadas());
            expandirLimites(limites, v.renosRecogidos());
            expandirLimite(limites, v.posicion());
            expandirLimite(limites, v.objetivo());

            if (limites[0] > limites[1]) {
                return null;
            }
            return new RangoVista(limites[0], limites[1], limites[2], limites[3]);
        }

        private static void expandirLimites(int[] limites, Iterable<Posicion> posiciones) {
            for (Posicion pos : posiciones) {
                expandirLimite(limites, pos);
            }
        }

        private static void expandirLimite(int[] limites, Posicion pos) {
            if (pos == null) {
                return;
            }
            if (pos.x() < limites[0]) {
                limites[0] = pos.x();
            }
            if (pos.x() > limites[1]) {
                limites[1] = pos.x();
            }
            if (pos.y() < limites[2]) {
                limites[2] = pos.y();
            }
            if (pos.y() > limites[3]) {
                limites[3] = pos.y();
            }
        }

        private void dibujarCelda(Graphics2D g, Rectangle clip, Posicion pos, RangoVista rango,
                double origenX, double origenY, double escala, int tamano, int arco, Color color) {
            if (!rango.contiene(pos)) {
                return;
            }
            int px = (int) Math.floor(origenX + (pos.x() - rango.minX) * escala);
            int py = (int) Math.floor(origenY + (pos.y() - rango.minY) * escala);
            if (clip != null && (px + tamano < clip.x || px > clip.x + clip.width
                    || py + tamano < clip.y || py > clip.y + clip.height)) {
                return;
            }
            g.setColor(color);
            if (arco > 0) {
                g.fillRoundRect(px, py, tamano, tamano, arco, arco);
            } else {
                g.fillRect(px, py, tamano, tamano);
            }
        }

        private void dibujarEtiquetaCelda(Graphics2D g, Posicion pos, RangoVista rango,
                double origenX, double origenY, double escala, int ladoCelda, String marca) {
            if (escala < 14.0 || !rango.contiene(pos)) {
                return;
            }
            int px = (int) Math.round(origenX + (pos.x() - rango.minX) * escala);
            int py = (int) Math.round(origenY + (pos.y() - rango.minY) * escala);
            var fuente = g.getFontMetrics();
            g.setColor(FONDO);
            g.drawString(marca, px + (ladoCelda - fuente.stringWidth(marca)) / 2,
                    py + (ladoCelda + fuente.getAscent() - fuente.getDescent()) / 2);
        }

        private void dibujarPuntoSiPequeno(Graphics2D g, Posicion pos, RangoVista rango,
                double origenX, double origenY, double escala, Color color) {
            if (escala >= 8.0 || !rango.contiene(pos)) {
                return;
            }
            int cx = (int) Math.round(origenX + (pos.x() - rango.minX + 0.5) * escala);
            int cy = (int) Math.round(origenY + (pos.y() - rango.minY + 0.5) * escala);
            g.setColor(color);
            g.fillOval(cx - 2, cy - 2, 5, 5);
        }

        private void dibujarHaloSiPequeno(Graphics2D g, Posicion pos, RangoVista rango,
                double origenX, double origenY, double escala, Color color) {
            if (escala >= 8.0 || !rango.contiene(pos)) {
                return;
            }
            int cx = (int) Math.round(origenX + (pos.x() - rango.minX + 0.5) * escala);
            int cy = (int) Math.round(origenY + (pos.y() - rango.minY + 0.5) * escala);
            g.setColor(color);
            g.fillOval(cx - 2, cy - 2, 4, 4);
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
            int columnas() {
                return maxX - minX + 1;
            }

            int filas() {
                return maxY - minY + 1;
            }

            boolean contiene(Posicion p) {
                return p.x() >= minX && p.x() <= maxX && p.y() >= minY && p.y() <= maxY;
            }
        }
    }
}
