package codigo.ide.astgrafo;

import javax.swing.JPanel;
import javax.swing.ToolTipManager;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Cursor;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Point;
import java.awt.RenderingHints;
import java.awt.Shape;
import java.awt.event.ComponentAdapter;
import java.awt.event.ComponentEvent;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.event.MouseWheelEvent;
import java.awt.geom.AffineTransform;
import java.awt.geom.CubicCurve2D;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Path2D;
import java.awt.geom.Point2D;
import java.awt.geom.Rectangle2D;
import java.awt.geom.RoundRectangle2D;
import java.util.List;

/**
 * Lienzo interactivo con renderizado Java2D para el grafo del AST de HYDRO.
 * Soporta arrastre libre de nodos, paneo por fondo, zoom con rueda, selección,
 * centrado, ajuste a pantalla y colapso/expansión de ramas.
 */
public class LienzoGrafoAst extends JPanel {

    public interface Listener {
        void alCambiarSeleccion(NodoGrafoAst seleccionado);
        void alCambiarVista(double zoom, GrafoAst grafo);
    }

    private static final Color BG_CANVAS = new Color(0x0E1720);
    private static final Color GRID_DOT = new Color(0x223445);
    private static final Color CARD_BG = new Color(0x182633);
    private static final Color CARD_BG_SELECTED = new Color(0x1F3242);
    private static final Color CARD_BG_HOVER = new Color(0x1C2D3C);
    private static final Color CARD_BORDER_BASE = new Color(0x2D4457);
    private static final Color CARD_SHADOW = new Color(0, 0, 0, 90);
    private static final Color EDGE_COLOR = new Color(0x4E6E85);
    private static final Color EDGE_HIGHLIGHT = new Color(0x67E8F9);
    private static final Color TEXT_PRIMARY = new Color(0xE2E8F0);
    private static final Color TEXT_SECONDARY = new Color(0x94A3B8);
    private static final Color SELECTED_RING = new Color(0xF8FAFC);

    private static final Color BLUE_ACCENT = new Color(0x38BDF8);
    private static final Color GREEN_ACCENT = new Color(0x4ADE80);
    private static final Color PURPLE_ACCENT = new Color(0xC084FC);
    private static final Color ORANGE_ACCENT = new Color(0xFB923C);

    private static final double MIN_ZOOM = 0.20;
    private static final double MAX_ZOOM = 2.50;

    private GrafoAst grafo = GrafoAst.noDisponible("sin análisis");
    private NodoGrafoAst nodoSeleccionado;
    private NodoGrafoAst nodoHover;
    private NodoGrafoAst nodoArrastrado;

    private double zoom = 1.0;
    private double offsetX = 0.0;
    private double offsetY = 0.0;
    private boolean ajusteInicialPendiente = true;

    private boolean paneando;
    private boolean huboArrastre;
    private int inicioPantallaX;
    private int inicioPantallaY;
    private double inicioOffsetX;
    private double inicioOffsetY;
    private double inicioMundoX;
    private double inicioMundoY;
    private double inicioNodoX;
    private double inicioNodoY;

    private Listener listener;

    public LienzoGrafoAst() {
        setBackground(BG_CANVAS);
        setOpaque(true);
        ToolTipManager.sharedInstance().registerComponent(this);
        registrarEventos();
    }

    public void setListener(Listener listener) {
        this.listener = listener;
    }

    public void setGrafo(GrafoAst nuevoGrafo) {
        this.grafo = nuevoGrafo != null ? nuevoGrafo : GrafoAst.noDisponible("sin análisis");
        this.nodoSeleccionado = null;
        this.nodoHover = null;
        this.nodoArrastrado = null;
        this.paneando = false;
        this.ajusteInicialPendiente = true;
        if (this.grafo.estaDisponible()) {
            ajustarAPantalla();
        } else {
            zoom = 1.0;
            offsetX = 0.0;
            offsetY = 0.0;
            notificarSeleccion();
            notificarVista();
            repaint();
        }
    }

    public GrafoAst getGrafo() { return grafo; }
    public NodoGrafoAst getNodoSeleccionado() { return nodoSeleccionado; }
    public double getZoom() { return zoom; }
    public double getOffsetX() { return offsetX; }
    public double getOffsetY() { return offsetY; }

    public void seleccionarNodo(NodoGrafoAst nodo) {
        this.nodoSeleccionado = nodo;
        notificarSeleccion();
        repaint();
    }

    public void zoomIn() {
        aplicarZoomCentrado(zoom * 1.15);
    }

    public void zoomOut() {
        aplicarZoomCentrado(zoom / 1.15);
    }

    public void resetZoom() {
        aplicarZoomEnPunto(1.0, getWidth() / 2.0, getHeight() / 2.0);
    }

    public void centrarGrafo() {
        if (!grafo.estaDisponible()) {
            repaint();
            return;
        }
        Rectangle2D.Double bounds = grafo.getLimitesVisibles();
        double w = Math.max(1, getWidth());
        double h = Math.max(1, getHeight());
        offsetX = w / 2.0 - (bounds.getCenterX() * zoom);
        offsetY = h / 2.0 - (bounds.getCenterY() * zoom);
        ajusteInicialPendiente = false;
        notificarVista();
        repaint();
    }

    public void ajustarAPantalla() {
        if (!grafo.estaDisponible()) {
            repaint();
            return;
        }
        int w = getWidth();
        int h = getHeight();
        if (w <= 40 || h <= 40) {
            ajusteInicialPendiente = true;
            centrarGrafo();
            return;
        }
        Rectangle2D.Double bounds = grafo.getLimitesVisibles();
        double margen = 48.0;
        double dispW = Math.max(80.0, w - margen * 2.0);
        double dispH = Math.max(80.0, h - margen * 2.0);
        double nuevaZoom = Math.min(dispW / bounds.width, dispH / bounds.height);
        zoom = clampZoom(Math.min(1.15, nuevaZoom));
        offsetX = w / 2.0 - (bounds.getCenterX() * zoom);
        offsetY = h / 2.0 - (bounds.getCenterY() * zoom);
        ajusteInicialPendiente = false;
        notificarVista();
        repaint();
    }

    public void restaurarLayout() {
        if (!grafo.estaDisponible()) {
            return;
        }
        grafo.calcularLayoutAutomatico();
        ajustarAPantalla();
    }

    public void expandirTodo() {
        if (!grafo.estaDisponible()) {
            return;
        }
        grafo.expandirTodo();
        ajustarAPantalla();
    }

    public void colapsarRamas() {
        if (!grafo.estaDisponible()) {
            return;
        }
        grafo.colapsarRamas();
        if (nodoSeleccionado != null && !grafo.getNodosVisibles().contains(nodoSeleccionado)) {
            nodoSeleccionado = null;
            notificarSeleccion();
        }
        ajustarAPantalla();
    }

    public void alternarColapso(NodoGrafoAst nodo) {
        if (!grafo.estaDisponible() || nodo == null || !nodo.tieneHijos()) {
            return;
        }
        nodo.setColapsado(!nodo.isColapsado());
        grafo.calcularLayoutAutomatico();
        if (nodoSeleccionado != null && !grafo.getNodosVisibles().contains(nodoSeleccionado)) {
            nodoSeleccionado = nodo;
        }
        notificarSeleccion();
        notificarVista();
        repaint();
    }

    public Point2D.Double pantallaAMundo(double sx, double sy) {
        return new Point2D.Double((sx - offsetX) / zoom, (sy - offsetY) / zoom);
    }

    public Point2D.Double mundoAPantalla(double wx, double wy) {
        return new Point2D.Double(wx * zoom + offsetX, wy * zoom + offsetY);
    }

    private void aplicarZoomCentrado(double nuevaZoom) {
        double cx = getWidth() > 0 ? getWidth() / 2.0 : 400.0;
        double cy = getHeight() > 0 ? getHeight() / 2.0 : 250.0;
        aplicarZoomEnPunto(nuevaZoom, cx, cy);
    }

    private void aplicarZoomEnPunto(double nuevaZoom, double sx, double sy) {
        double clamped = clampZoom(nuevaZoom);
        Point2D.Double antes = pantallaAMundo(sx, sy);
        zoom = clamped;
        offsetX = sx - antes.x * zoom;
        offsetY = sy - antes.y * zoom;
        ajusteInicialPendiente = false;
        notificarVista();
        repaint();
    }

    private void notificarSeleccion() {
        if (listener != null) {
            listener.alCambiarSeleccion(nodoSeleccionado);
        }
    }

    private void notificarVista() {
        if (listener != null) {
            listener.alCambiarVista(zoom, grafo);
        }
    }

    private static double clampZoom(double z) {
        return Math.max(MIN_ZOOM, Math.min(MAX_ZOOM, z));
    }

    private void registrarEventos() {
        addComponentListener(new ComponentAdapter() {
            @Override
            public void componentResized(ComponentEvent e) {
                if (ajusteInicialPendiente && grafo.estaDisponible() && getWidth() > 40 && getHeight() > 40) {
                    ajustarAPantalla();
                }
            }
        });

        MouseAdapter adapter = new MouseAdapter() {
            @Override
            public void mousePressed(MouseEvent e) {
                requestFocusInWindow();
                if (!grafo.estaDisponible()) {
                    return;
                }
                Point2D.Double mundo = pantallaAMundo(e.getX(), e.getY());
                NodoGrafoAst toggleHit = buscarToggleEn(mundo.x, mundo.y);
                if (toggleHit != null) {
                    alternarColapso(toggleHit);
                    return;
                }

                NodoGrafoAst hit = buscarNodoEn(mundo.x, mundo.y);
                inicioPantallaX = e.getX();
                inicioPantallaY = e.getY();
                huboArrastre = false;

                if (hit != null) {
                    nodoArrastrado = hit;
                    paneando = false;
                    inicioMundoX = mundo.x;
                    inicioMundoY = mundo.y;
                    inicioNodoX = hit.getX();
                    inicioNodoY = hit.getY();
                    seleccionarNodo(hit);
                    setCursor(Cursor.getPredefinedCursor(Cursor.MOVE_CURSOR));
                    if (e.getClickCount() == 2 && hit.tieneHijos()) {
                        nodoArrastrado = null;
                        alternarColapso(hit);
                        setCursor(Cursor.getDefaultCursor());
                    }
                } else {
                    nodoArrastrado = null;
                    paneando = true;
                    inicioOffsetX = offsetX;
                    inicioOffsetY = offsetY;
                    setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
                }
            }

            @Override
            public void mouseDragged(MouseEvent e) {
                if (!grafo.estaDisponible()) {
                    return;
                }
                if (Math.abs(e.getX() - inicioPantallaX) > 2 || Math.abs(e.getY() - inicioPantallaY) > 2) {
                    huboArrastre = true;
                }
                if (nodoArrastrado != null) {
                    Point2D.Double mundo = pantallaAMundo(e.getX(), e.getY());
                    double dx = mundo.x - inicioMundoX;
                    double dy = mundo.y - inicioMundoY;
                    nodoArrastrado.setPosicion(inicioNodoX + dx, inicioNodoY + dy);
                    repaint();
                } else if (paneando) {
                    offsetX = inicioOffsetX + (e.getX() - inicioPantallaX);
                    offsetY = inicioOffsetY + (e.getY() - inicioPantallaY);
                    ajusteInicialPendiente = false;
                    repaint();
                }
            }

            @Override
            public void mouseReleased(MouseEvent e) {
                if (paneando && !huboArrastre) {
                    seleccionarNodo(null);
                }
                nodoArrastrado = null;
                paneando = false;
                actualizarCursorEn(e.getX(), e.getY());
            }

            @Override
            public void mouseMoved(MouseEvent e) {
                actualizarCursorEn(e.getX(), e.getY());
            }

            @Override
            public void mouseExited(MouseEvent e) {
                if (nodoHover != null) {
                    nodoHover = null;
                    repaint();
                }
            }

            @Override
            public void mouseWheelMoved(MouseWheelEvent e) {
                if (!grafo.estaDisponible()) {
                    return;
                }
                double factor = e.getPreciseWheelRotation() < 0 ? 1.12 : (1.0 / 1.12);
                aplicarZoomEnPunto(zoom * factor, e.getX(), e.getY());
            }
        };
        addMouseListener(adapter);
        addMouseMotionListener(adapter);
        addMouseWheelListener(adapter);
    }

    private void actualizarCursorEn(int sx, int sy) {
        if (!grafo.estaDisponible()) {
            setCursor(Cursor.getDefaultCursor());
            return;
        }
        Point2D.Double mundo = pantallaAMundo(sx, sy);
        NodoGrafoAst toggle = buscarToggleEn(mundo.x, mundo.y);
        NodoGrafoAst hover = toggle != null ? toggle : buscarNodoEn(mundo.x, mundo.y);
        if (hover != nodoHover) {
            nodoHover = hover;
            repaint();
        }
        if (toggle != null) {
            setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        } else if (hover != null) {
            setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        } else {
            setCursor(Cursor.getDefaultCursor());
        }
    }

    private NodoGrafoAst buscarToggleEn(double wx, double wy) {
        List<NodoGrafoAst> visibles = grafo.getNodosVisibles();
        for (int i = visibles.size() - 1; i >= 0; i--) {
            NodoGrafoAst n = visibles.get(i);
            if (n.tieneHijos() && n.getToggleBounds().contains(wx, wy)) {
                return n;
            }
        }
        return null;
    }

    private NodoGrafoAst buscarNodoEn(double wx, double wy) {
        List<NodoGrafoAst> visibles = grafo.getNodosVisibles();
        for (int i = visibles.size() - 1; i >= 0; i--) {
            NodoGrafoAst n = visibles.get(i);
            if (n.contiene(wx, wy)) {
                return n;
            }
        }
        return null;
    }

    @Override
    public String getToolTipText(MouseEvent event) {
        if (!grafo.estaDisponible() || event == null) {
            return null;
        }
        Point2D.Double mundo = pantallaAMundo(event.getX(), event.getY());
        NodoGrafoAst toggle = buscarToggleEn(mundo.x, mundo.y);
        if (toggle != null) {
            return toggle.isColapsado() ? "Clic para expandir rama" : "Clic para colapsar rama";
        }
        NodoGrafoAst n = buscarNodoEn(mundo.x, mundo.y);
        if (n == null) {
            return null;
        }
        String pos = n.tienePosicion() ? " [L" + n.getLinea1() + ", C" + n.getColumna1() + "]" : "";
        return n.getEtiquetaResumen() + " (" + n.getTipoNodo() + ")" + pos;
    }

    @Override
    protected void paintComponent(Graphics g) {
        super.paintComponent(g);
        Graphics2D g2 = (Graphics2D) g.create();
        try {
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
            g2.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY);

            dibujarCuadricula(g2);

            if (!grafo.estaDisponible()) {
                dibujarEstadoVacio(g2);
                return;
            }

            AffineTransform original = g2.getTransform();
            g2.translate(offsetX, offsetY);
            g2.scale(zoom, zoom);

            dibujarConexiones(g2);
            dibujarNodos(g2);

            g2.setTransform(original);
        } finally {
            g2.dispose();
        }
    }

    private void dibujarCuadricula(Graphics2D g2) {
        int step = (int) Math.max(18, Math.round(28 * zoom));
        if (step < 14) {
            return;
        }
        int startX = ((int) Math.round(offsetX)) % step;
        int startY = ((int) Math.round(offsetY)) % step;
        if (startX < 0) startX += step;
        if (startY < 0) startY += step;

        g2.setColor(GRID_DOT);
        int w = getWidth();
        int h = getHeight();
        for (int x = startX; x < w; x += step) {
            for (int y = startY; y < h; y += step) {
                g2.fillRect(x, y, 2, 2);
            }
        }
    }

    private void dibujarEstadoVacio(Graphics2D g2) {
        String msg = grafo.getMotivoNoDisponible() != null
                ? grafo.getMotivoNoDisponible()
                : "AST no disponible.";
        g2.setFont(new Font("Segoe UI", Font.PLAIN, 14));
        FontMetrics fm = g2.getFontMetrics();
        int textW = fm.stringWidth(msg);
        int boxW = Math.min(Math.max(320, textW + 56), Math.max(320, getWidth() - 40));
        int boxH = 84;
        int x = (getWidth() - boxW) / 2;
        int y = (getHeight() - boxH) / 2;

        g2.setColor(CARD_SHADOW);
        g2.fill(new RoundRectangle2D.Double(x + 3, y + 4, boxW, boxH, 14, 14));
        g2.setColor(CARD_BG);
        g2.fill(new RoundRectangle2D.Double(x, y, boxW, boxH, 14, 14));
        g2.setColor(CARD_BORDER_BASE);
        g2.setStroke(new BasicStroke(1.2f));
        g2.draw(new RoundRectangle2D.Double(x, y, boxW, boxH, 14, 14));

        g2.setColor(BLUE_ACCENT);
        g2.setFont(new Font("Segoe UI", Font.BOLD, 12));
        g2.drawString("AST (Árbol de Sintaxis Abstracta)", x + 22, y + 28);

        g2.setColor(TEXT_SECONDARY);
        g2.setFont(new Font("Segoe UI", Font.PLAIN, 13));
        g2.drawString(truncar(msg, g2.getFontMetrics(), boxW - 44), x + 22, y + 54);
    }

    private void dibujarConexiones(Graphics2D g2) {
        List<GrafoAst.Conexion> conexiones = grafo.getConexionesVisibles();
        for (GrafoAst.Conexion c : conexiones) {
            NodoGrafoAst origen = c.getOrigen();
            NodoGrafoAst destino = c.getDestino();
            Point2D.Double p1 = origen.getPuertoSalida();
            Point2D.Double p2 = destino.getPuertoEntrada();
            boolean destacada = (origen == nodoSeleccionado || destino == nodoSeleccionado);

            double dy = Math.max(26.0, Math.abs(p2.y - p1.y) * 0.52);
            CubicCurve2D.Double curva = new CubicCurve2D.Double(
                    p1.x, p1.y,
                    p1.x, p1.y + dy,
                    p2.x, p2.y - dy,
                    p2.x, p2.y - 6.0);

            g2.setColor(destacada ? EDGE_HIGHLIGHT : EDGE_COLOR);
            g2.setStroke(new BasicStroke(destacada ? 2.2f : 1.5f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            g2.draw(curva);

            // Puerto origen
            g2.fill(new Ellipse2D.Double(p1.x - 3.0, p1.y - 3.0, 6.0, 6.0));

            // Punta de flecha dirigida hacia el nodo hijo
            Path2D.Double flecha = new Path2D.Double();
            flecha.moveTo(p2.x, p2.y);
            flecha.lineTo(p2.x - 4.5, p2.y - 8.0);
            flecha.lineTo(p2.x + 4.5, p2.y - 8.0);
            flecha.closePath();
            g2.fill(flecha);
        }
    }

    private void dibujarNodos(Graphics2D g2) {
        List<NodoGrafoAst> visibles = grafo.getNodosVisibles();
        Font fontCat = new Font("Segoe UI", Font.BOLD, 9);
        Font fontTitulo = new Font("Segoe UI", Font.BOLD, 12);
        Font fontSub = new Font("Segoe UI", Font.PLAIN, 11);

        for (NodoGrafoAst n : visibles) {
            boolean seleccionado = (n == nodoSeleccionado);
            boolean hover = (n == nodoHover);
            Color acento = colorCategoria(n.getCategoria());

            double x = n.getX();
            double y = n.getY();
            double w = n.getWidth();
            double h = n.getHeight();
            RoundRectangle2D.Double tarjeta = new RoundRectangle2D.Double(x, y, w, h, 14, 14);

            // Sombra
            g2.setColor(CARD_SHADOW);
            g2.fill(new RoundRectangle2D.Double(x + 2.5, y + 4.0, w, h, 14, 14));

            // Halo si está seleccionado
            if (seleccionado) {
                g2.setColor(new Color(acento.getRed(), acento.getGreen(), acento.getBlue(), 60));
                g2.setStroke(new BasicStroke(6.0f));
                g2.draw(new RoundRectangle2D.Double(x - 2, y - 2, w + 4, h + 4, 16, 16));
            }

            // Fondo de tarjeta
            g2.setColor(seleccionado ? CARD_BG_SELECTED : (hover ? CARD_BG_HOVER : CARD_BG));
            g2.fill(tarjeta);

            // Franja superior de categoría recortada al borde redondeado
            Shape clipAnt = g2.getClip();
            g2.clip(tarjeta);
            g2.setColor(acento);
            g2.fillRect((int) Math.floor(x), (int) Math.floor(y), (int) Math.ceil(w), 5);
            g2.setClip(clipAnt);

            // Borde
            g2.setColor(seleccionado ? SELECTED_RING : (hover ? acento : acento.darker()));
            g2.setStroke(new BasicStroke(seleccionado ? 2.2f : 1.3f));
            g2.draw(tarjeta);

            // Etiqueta de categoría y posición
            g2.setFont(fontCat);
            g2.setColor(acento);
            String cat = n.getCategoria().getEtiqueta().toUpperCase();
            g2.drawString(cat, (float) (x + 12), (float) (y + 19));

            if (n.tienePosicion()) {
                String pos = "L" + n.getLinea1() + ":C" + n.getColumna1();
                FontMetrics fmCat = g2.getFontMetrics(fontCat);
                g2.setColor(TEXT_SECONDARY);
                g2.drawString(pos, (float) (x + w - 12 - fmCat.stringWidth(pos)), (float) (y + 19));
            }

            // Título principal
            g2.setFont(fontTitulo);
            g2.setColor(TEXT_PRIMARY);
            FontMetrics fmTit = g2.getFontMetrics(fontTitulo);
            String titulo = truncar(n.getTitulo(), fmTit, (int) (w - 24));
            g2.drawString(titulo, (float) (x + 12), (float) (y + 36));

            // Subtítulo / valor AST
            if (n.getSubtitulo() != null && !n.getSubtitulo().isEmpty()) {
                g2.setFont(fontSub);
                g2.setColor(TEXT_SECONDARY);
                FontMetrics fmSub = g2.getFontMetrics(fontSub);
                int espacioDer = n.tieneHijos() ? 42 : 24;
                String sub = truncar(n.getSubtitulo(), fmSub, (int) (w - espacioDer));
                g2.drawString(sub, (float) (x + 12), (float) (y + 52));
            }

            // Botón expandir / colapsar rama
            if (n.tieneHijos()) {
                Rectangle2D.Double tb = n.getToggleBounds();
                RoundRectangle2D.Double pill = new RoundRectangle2D.Double(tb.x, tb.y, tb.width, tb.height, 8, 8);
                g2.setColor(n.isColapsado() ? acento : new Color(0x24384A));
                g2.fill(pill);
                g2.setColor(acento);
                g2.setStroke(new BasicStroke(1.0f));
                g2.draw(pill);

                g2.setFont(fontCat);
                g2.setColor(n.isColapsado() ? new Color(0x0B131B) : TEXT_PRIMARY);
                String lbl = n.isColapsado() ? "+" + n.getHijos().size() : "−";
                FontMetrics fm = g2.getFontMetrics();
                float tx = (float) (tb.x + (tb.width - fm.stringWidth(lbl)) / 2.0);
                float ty = (float) (tb.y + (tb.height + fm.getAscent() - fm.getDescent()) / 2.0);
                g2.drawString(lbl, tx, ty);
            }
        }
    }

    public static Color colorCategoria(NodoGrafoAst.Categoria cat) {
        if (cat == null) return BLUE_ACCENT;
        switch (cat) {
            case DECLARACION: return GREEN_ACCENT;
            case REGLA_CONDICION: return PURPLE_ACCENT;
            case ACCION: return ORANGE_ACCENT;
            case ESTRUCTURAL:
            default: return BLUE_ACCENT;
        }
    }

    private static String truncar(String texto, FontMetrics fm, int maxAncho) {
        if (texto == null) return "";
        if (fm.stringWidth(texto) <= maxAncho) return texto;
        String ell = "…";
        int limit = Math.max(0, maxAncho - fm.stringWidth(ell));
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < texto.length(); i++) {
            char c = texto.charAt(i);
            if (fm.stringWidth(sb.toString() + c) > limit) {
                break;
            }
            sb.append(c);
        }
        return sb.append(ell).toString();
    }
}
