package codigo.ide.astgrafo;

import codigo.ast.Programa;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JSplitPane;
import javax.swing.JTextArea;
import javax.swing.border.EmptyBorder;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GridLayout;
import java.util.List;

/**
 * Panel completo de la pestaña AST con editor de grafo interactivo, barra de controles,
 * leyenda de categorías y panel de detalle del nodo AST seleccionado.
 */
public class PanelGrafoAst extends JPanel {

    private static final Color BG_PANEL = new Color(0x172B36);
    private static final Color BG_OUTPUT = new Color(0x14212B);
    private static final Color BG_HEADER = new Color(0x203340);
    private static final Color FG_PRIMARY = new Color(0xD7DEE8);
    private static final Color FG_SECOND = new Color(0x91A4B0);
    private static final Color BORDER = new Color(0x2B414D);
    private static final Color ACCENT = new Color(0x35B8C5);

    private final ConstructorGrafoAst constructorGrafo = new ConstructorGrafoAst();
    private final LienzoGrafoAst lienzo = new LienzoGrafoAst();
    private final JLabel etiquetaEstado = new JLabel("AST no disponible: sin análisis");
    private final JLabel etiquetaZoom = new JLabel("100%");
    private final JTextArea areaDetalle = new JTextArea();
    private final JButton botonAlternarRama = crearBoton("Expandir / colapsar rama");

    public PanelGrafoAst() {
        super(new BorderLayout());
        setBackground(BG_PANEL);

        add(crearBarraSuperior(), BorderLayout.NORTH);
        add(crearCuerpoCentral(), BorderLayout.CENTER);

        lienzo.setListener(new LienzoGrafoAst.Listener() {
            @Override
            public void alCambiarSeleccion(NodoGrafoAst seleccionado) {
                actualizarDetalle(seleccionado);
            }

            @Override
            public void alCambiarVista(double zoom, GrafoAst grafo) {
                etiquetaZoom.setText(Math.round(zoom * 100.0) + "%");
                actualizarResumen(grafo);
            }
        });

        mostrarNoDisponible("sin análisis");
    }

    private JPanel crearBarraSuperior() {
        JPanel barra = new JPanel(new BorderLayout(8, 4));
        barra.setBackground(BG_PANEL);
        barra.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(0, 0, 1, 0, BORDER),
                new EmptyBorder(6, 10, 6, 10)));

        JPanel izquierda = new JPanel(new GridLayout(2, 1, 0, 2));
        izquierda.setOpaque(false);
        etiquetaEstado.setForeground(FG_PRIMARY);
        etiquetaEstado.setFont(new Font("Segoe UI", Font.BOLD, 12));
        izquierda.add(etiquetaEstado);
        izquierda.add(crearLeyenda());
        barra.add(izquierda, BorderLayout.CENTER);

        JPanel controles = new JPanel(new FlowLayout(FlowLayout.RIGHT, 5, 2));
        controles.setOpaque(false);

        JButton btnZoomMenos = crearBoton("−");
        btnZoomMenos.setToolTipText("Alejar (rueda del ratón)");
        btnZoomMenos.addActionListener(e -> lienzo.zoomOut());

        etiquetaZoom.setForeground(FG_SECOND);
        etiquetaZoom.setFont(new Font("Segoe UI", Font.BOLD, 11));
        etiquetaZoom.setBorder(new EmptyBorder(0, 4, 0, 4));

        JButton btnZoomMas = crearBoton("+");
        btnZoomMas.setToolTipText("Acercar (rueda del ratón)");
        btnZoomMas.addActionListener(e -> lienzo.zoomIn());

        JButton btnCentrar = crearBoton("Centrar");
        btnCentrar.addActionListener(e -> lienzo.centrarGrafo());

        JButton btnAjustar = crearBoton("Ajustar");
        btnAjustar.setToolTipText("Ajustar grafo completo a la pantalla");
        btnAjustar.addActionListener(e -> lienzo.ajustarAPantalla());

        JButton btnLayout = crearBoton("Restaurar diseño");
        btnLayout.addActionListener(e -> lienzo.restaurarLayout());

        JButton btnExpandir = crearBoton("Expandir todo");
        btnExpandir.addActionListener(e -> lienzo.expandirTodo());

        JButton btnColapsar = crearBoton("Colapsar ramas");
        btnColapsar.addActionListener(e -> lienzo.colapsarRamas());

        controles.add(btnZoomMenos);
        controles.add(etiquetaZoom);
        controles.add(btnZoomMas);
        controles.add(btnCentrar);
        controles.add(btnAjustar);
        controles.add(btnLayout);
        controles.add(btnExpandir);
        controles.add(btnColapsar);
        barra.add(controles, BorderLayout.EAST);

        return barra;
    }

    private JPanel crearLeyenda() {
        JPanel leyenda = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 0));
        leyenda.setOpaque(false);
        leyenda.add(crearItemLeyenda("Estructura", LienzoGrafoAst.colorCategoria(NodoGrafoAst.Categoria.ESTRUCTURAL)));
        leyenda.add(crearItemLeyenda("Declaración", LienzoGrafoAst.colorCategoria(NodoGrafoAst.Categoria.DECLARACION)));
        leyenda.add(crearItemLeyenda("Regla / Condición", LienzoGrafoAst.colorCategoria(NodoGrafoAst.Categoria.REGLA_CONDICION)));
        leyenda.add(crearItemLeyenda("Acción", LienzoGrafoAst.colorCategoria(NodoGrafoAst.Categoria.ACCION)));
        return leyenda;
    }

    private JLabel crearItemLeyenda(String texto, Color color) {
        JLabel lbl = new JLabel("● " + texto);
        lbl.setForeground(color);
        lbl.setFont(new Font("Segoe UI", Font.PLAIN, 11));
        return lbl;
    }

    private JSplitPane crearCuerpoCentral() {
        areaDetalle.setEditable(false);
        areaDetalle.setLineWrap(true);
        areaDetalle.setWrapStyleWord(true);
        areaDetalle.setBackground(BG_OUTPUT);
        areaDetalle.setForeground(FG_PRIMARY);
        areaDetalle.setCaretColor(FG_PRIMARY);
        areaDetalle.setFont(new Font("Consolas", Font.PLAIN, 12));
        areaDetalle.setBorder(new EmptyBorder(8, 10, 8, 10));

        JScrollPane scrollDetalle = new JScrollPane(areaDetalle);
        scrollDetalle.getViewport().setBackground(BG_OUTPUT);
        scrollDetalle.setBorder(BorderFactory.createLineBorder(BORDER));

        JPanel panelDetalle = new JPanel(new BorderLayout(0, 6));
        panelDetalle.setBackground(BG_PANEL);
        panelDetalle.setBorder(new EmptyBorder(6, 6, 6, 8));
        panelDetalle.setPreferredSize(new Dimension(320, 220));

        JLabel tituloDetalle = new JLabel("Detalle del nodo AST");
        tituloDetalle.setForeground(FG_PRIMARY);
        tituloDetalle.setFont(new Font("Segoe UI", Font.BOLD, 12));
        panelDetalle.add(tituloDetalle, BorderLayout.NORTH);
        panelDetalle.add(scrollDetalle, BorderLayout.CENTER);

        botonAlternarRama.setEnabled(false);
        botonAlternarRama.addActionListener(e -> lienzo.alternarColapso(lienzo.getNodoSeleccionado()));
        JPanel pieDetalle = new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 0));
        pieDetalle.setOpaque(false);
        pieDetalle.add(botonAlternarRama);
        panelDetalle.add(pieDetalle, BorderLayout.SOUTH);

        JSplitPane split = new JSplitPane(JSplitPane.HORIZONTAL_SPLIT, lienzo, panelDetalle);
        split.setResizeWeight(0.76);
        split.setBorder(BorderFactory.createEmptyBorder());
        split.setBackground(BG_PANEL);
        split.setDividerSize(6);
        split.setContinuousLayout(true);
        return split;
    }

    private JButton crearBoton(String texto) {
        JButton b = new JButton(texto);
        b.setFocusPainted(false);
        b.setBackground(BG_HEADER);
        b.setForeground(FG_PRIMARY);
        b.setFont(new Font("Segoe UI", Font.PLAIN, 11));
        b.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(BORDER),
                new EmptyBorder(4, 8, 4, 8)));
        return b;
    }

    public void mostrarPrograma(Programa programa) {
        GrafoAst grafo = constructorGrafo.construir(programa);
        lienzo.setGrafo(grafo);
        actualizarResumen(grafo);
        actualizarDetalle(null);
    }

    public void mostrarNoDisponible(String motivo) {
        GrafoAst grafo = constructorGrafo.construirNoDisponible(motivo);
        lienzo.setGrafo(grafo);
        actualizarResumen(grafo);
        actualizarDetalle(null);
    }

    public LienzoGrafoAst getLienzo() {
        return lienzo;
    }

    public String getTextoDetalle() {
        return areaDetalle.getText();
    }

    public String getTextoEstado() {
        return etiquetaEstado.getText();
    }

    private void actualizarResumen(GrafoAst grafo) {
        if (grafo == null || !grafo.estaDisponible()) {
            etiquetaEstado.setText(grafo != null && grafo.getMotivoNoDisponible() != null
                    ? grafo.getMotivoNoDisponible()
                    : "AST no disponible.");
            etiquetaEstado.setForeground(FG_SECOND);
            return;
        }
        int total = grafo.getTodosNodos().size();
        int visibles = grafo.getNodosVisibles().size();
        int conexiones = grafo.getConexionesVisibles().size();
        etiquetaEstado.setText("AST interactivo | Nodos visibles: " + visibles + "/" + total
                + " | Conexiones: " + conexiones
                + " | Arrastrar nodo: mover, arrastrar fondo: desplazar, rueda: zoom");
        etiquetaEstado.setForeground(ACCENT);
    }

    private void actualizarDetalle(NodoGrafoAst n) {
        if (n == null) {
            botonAlternarRama.setEnabled(false);
            if (!lienzo.getGrafo().estaDisponible()) {
                areaDetalle.setText(lienzo.getGrafo().getMotivoNoDisponible());
            } else {
                areaDetalle.setText("Selecciona un nodo del grafo para inspeccionar su información real del AST.");
            }
            areaDetalle.setCaretPosition(0);
            return;
        }
        botonAlternarRama.setEnabled(n.tieneHijos());

        StringBuilder sb = new StringBuilder();
        sb.append("Tipo de nodo: ").append(n.getTipoNodo()).append('\n');
        sb.append("Categoría: ").append(n.getCategoria().getEtiqueta()).append('\n');
        sb.append("Nombre / símbolo: ").append(n.getEtiquetaResumen()).append('\n');
        if (n.getLexema() != null && !n.getLexema().isEmpty()) {
            sb.append("Lexema asociado: ").append(n.getLexema()).append('\n');
        }
        if (n.getTipoDato() != null && !n.getTipoDato().isEmpty()) {
            sb.append("Tipo de sensor: ").append(n.getTipoDato()).append('\n');
        }
        if (n.tienePosicion()) {
            sb.append("Línea: ").append(n.getLinea1()).append('\n');
            sb.append("Columna: ").append(n.getColumna1()).append('\n');
        } else {
            sb.append("Posición: No disponible (nodo agrupador estructural)\n");
        }
        sb.append("Padre: ")
                .append(n.getPadre() != null ? n.getPadre().getEtiquetaResumen() : "Ninguno (raíz)")
                .append('\n');

        List<NodoGrafoAst> hijos = n.getHijos();
        if (hijos.isEmpty()) {
            sb.append("Hijos: Ninguno (nodo hoja)\n");
        } else {
            sb.append("Hijos (").append(hijos.size()).append("):\n");
            for (NodoGrafoAst h : hijos) {
                sb.append("  • ").append(h.getEtiquetaResumen()).append('\n');
            }
        }
        if (n.tieneHijos()) {
            sb.append("Estado de rama: ").append(n.isColapsado() ? "Colapsada" : "Expandida").append('\n');
        }

        areaDetalle.setText(sb.toString());
        areaDetalle.setCaretPosition(0);
    }
}
