package codigo.ide.derivacion;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.event.TreeSelectionEvent;
import javax.swing.event.TreeSelectionListener;
import javax.swing.tree.DefaultMutableTreeNode;
import javax.swing.tree.DefaultTreeCellRenderer;
import javax.swing.tree.DefaultTreeModel;
import javax.swing.tree.TreePath;
import java.awt.*;

/**
 * Panel Swing para mostrar el árbol de derivación real (separado del AST).
 */
public class PanelDerivacion extends JPanel {

    private final JTree arbol = new JTree(new DefaultTreeModel(new DefaultMutableTreeNode("Sin derivación")));
    private final JTextArea detalle = new JTextArea();
    private final JLabel estado = new JLabel("Sin derivación.");
    private final JLabel resumen = new JLabel(" ");
    private ArbolDerivacion arbolActual;

    private static final Color BG_PANEL = new Color(0x172B36);
    private static final Color BG_OUTPUT = new Color(0x14212B);
    private static final Color BG_HEADER = new Color(0x203340);
    private static final Color FG_PRIMARY = new Color(0xD7DEE8);
    private static final Color FG_SECOND = new Color(0x91A4B0);
    private static final Color ACCENT = new Color(0x35B8C5);
    private static final Color SUCCESS = new Color(0x66C995);
    private static final Color WARNING = new Color(0xD9B06A);
    private static final Color ERROR = new Color(0xE06C75);
    private static final Color BORDER = new Color(0x2B414D);
    private static final Color SELECTION = new Color(0x254A59);

    public PanelDerivacion() {
        super(new BorderLayout());
        setBackground(BG_PANEL);

        JPanel top = new JPanel(new BorderLayout(8, 0));
        top.setBackground(BG_PANEL);
        top.setBorder(new EmptyBorder(6, 8, 6, 8));

        JPanel leftTop = new JPanel(new GridLayout(2, 1));
        leftTop.setOpaque(false);
        estado.setForeground(FG_SECOND);
        estado.setFont(new Font("Segoe UI", Font.BOLD, 12));
        resumen.setForeground(FG_SECOND);
        resumen.setFont(new Font("Segoe UI", Font.PLAIN, 11));
        leftTop.add(estado);
        leftTop.add(resumen);
        top.add(leftTop, BorderLayout.CENTER);

        JPanel botones = new JPanel(new FlowLayout(FlowLayout.RIGHT, 6, 0));
        botones.setOpaque(false);
        botones.add(crearBoton("Expandir", new Runnable() { public void run() { expandirTodo(); } }));
        botones.add(crearBoton("Colapsar", new Runnable() { public void run() { colapsarTodo(); } }));
        top.add(botones, BorderLayout.EAST);

        configurarArbol();
        configurarDetalle();

        JScrollPane scrollArbol = new JScrollPane(arbol);
        scrollArbol.getViewport().setBackground(BG_OUTPUT);
        scrollArbol.setBorder(BorderFactory.createLineBorder(BORDER));

        JScrollPane scrollDetalle = new JScrollPane(detalle);
        scrollDetalle.getViewport().setBackground(BG_OUTPUT);
        scrollDetalle.setBorder(BorderFactory.createLineBorder(BORDER));
        scrollDetalle.setPreferredSize(new Dimension(360, 200));

        JPanel detallePanel = new JPanel(new BorderLayout());
        detallePanel.setBackground(BG_PANEL);
        JLabel lbl = new JLabel("Detalle del nodo seleccionado");
        lbl.setForeground(FG_PRIMARY);
        lbl.setFont(new Font("Segoe UI", Font.BOLD, 12));
        lbl.setBorder(new EmptyBorder(6, 8, 6, 8));
        detallePanel.add(lbl, BorderLayout.NORTH);
        detallePanel.add(scrollDetalle, BorderLayout.CENTER);

        JSplitPane split = new JSplitPane(JSplitPane.HORIZONTAL_SPLIT, scrollArbol, detallePanel);
        split.setResizeWeight(0.72);
        split.setBorder(BorderFactory.createEmptyBorder());
        split.setBackground(BG_PANEL);
        split.setDividerSize(6);

        add(top, BorderLayout.NORTH);
        add(split, BorderLayout.CENTER);

        arbol.addTreeSelectionListener(new TreeSelectionListener() {
            @Override
            public void valueChanged(TreeSelectionEvent e) {
                mostrarDetalleNodoSeleccionado();
            }
        });
    }

    private JButton crearBoton(String texto, final Runnable accion) {
        JButton b = new JButton(texto);
        b.setFocusPainted(false);
        b.setBackground(BG_HEADER);
        b.setForeground(FG_PRIMARY);
        b.setBorder(BorderFactory.createCompoundBorder(BorderFactory.createLineBorder(BORDER), new EmptyBorder(4, 10, 4, 10)));
        b.addActionListener(e -> accion.run());
        return b;
    }

    private void configurarArbol() {
        arbol.setBackground(BG_OUTPUT);
        arbol.setForeground(FG_PRIMARY);
        arbol.setFont(new Font("Segoe UI", Font.PLAIN, 13));
        arbol.setRowHeight(24);
        arbol.setRootVisible(true);
        arbol.setShowsRootHandles(true);
        arbol.setCellRenderer(new Renderizador());
        ToolTipManager.sharedInstance().registerComponent(arbol);
    }

    private void configurarDetalle() {
        detalle.setEditable(false);
        detalle.setLineWrap(true);
        detalle.setWrapStyleWord(true);
        detalle.setBackground(BG_OUTPUT);
        detalle.setForeground(FG_PRIMARY);
        detalle.setCaretColor(FG_PRIMARY);
        detalle.setFont(new Font("Consolas", Font.PLAIN, 12));
        detalle.setBorder(new EmptyBorder(8, 8, 8, 8));
        detalle.setText("Selecciona un nodo del árbol para ver su detalle.");
    }

    public void mostrarArbol(ArbolDerivacion derivacion) {
        if (derivacion == null || !derivacion.tieneRaiz()) {
            mostrarNoDisponible("No hay derivación disponible.", false);
            return;
        }
        this.arbolActual = derivacion;
        DefaultMutableTreeNode raiz = new ConstructorArbolDerivacion().construir(derivacion);
        arbol.setModel(new DefaultTreeModel(raiz));
        arbol.setRootVisible(true);
        expandirNiveles(2);

        if (derivacion.esExitosa()) {
            estado.setText("Derivación completa (sin errores).");
            estado.setForeground(SUCCESS);
        } else if (derivacion.isCompleta() && derivacion.isErrorLexico() && derivacion.isErrorSintactico()) {
            estado.setText("Derivación con errores léxicos y sintácticos recuperados (compilación fallida).");
            estado.setForeground(ERROR);
        } else if (derivacion.isCompleta() && derivacion.isErrorLexico()) {
            estado.setText("Derivación con errores léxicos (compilación fallida).");
            estado.setForeground(ERROR);
        } else if (derivacion.isRecuperada()) {
            estado.setText("Derivación completa con errores sintácticos recuperados.");
            estado.setForeground(WARNING);
        } else if (derivacion.isCompleta()) {
            estado.setText("Derivación completa en parseo, pero con diagnósticos.");
            estado.setForeground(WARNING);
        } else if (derivacion.isErrorIrrecuperable()) {
            estado.setText(derivacion.isErrorLexico()
                    ? "Derivación parcial por error léxico y sintáctico irrecuperable."
                    : "Derivación parcial por error sintáctico irrecuperable.");
            estado.setForeground(ERROR);
        } else if (derivacion.isErrorLexico()) {
            estado.setText("Derivación parcial con error léxico.");
            estado.setForeground(ERROR);
        } else {
            estado.setText("Derivación parcial/incompleta.");
            estado.setForeground(ERROR);
        }
        String msg = derivacion.getMensajeEstado();
        int nodos = derivacion.contarNodos();
        resumen.setText("Nodos: " + nodos + (msg == null || msg.isEmpty() ? "" : " | " + msg));
        mostrarDetalleNodoSeleccionado();
    }

    public void mostrarVacio(String mensaje) {
        mostrarNoDisponible(mensaje, false);
    }

    public void mostrarNoDisponible(String mensaje, boolean esError) {
        this.arbolActual = null;
        String texto = (mensaje == null || mensaje.trim().isEmpty())
                ? "Sin derivación."
                : mensaje;
        DefaultMutableTreeNode root = new DefaultMutableTreeNode(new ConstructorArbolDerivacion.InfoNodo(
                texto,
                "SIN_DERIVACIÓN", NodoDerivacion.Tipo.ERROR, -1, null, null, -1, -1));
        arbol.setModel(new DefaultTreeModel(root));
        arbol.clearSelection();
        estado.setText(texto);
        estado.setForeground(esError ? ERROR : FG_SECOND);
        resumen.setText(" ");
        detalle.setText(texto);
        detalle.setCaretPosition(0);
    }

    public ArbolDerivacion getArbolActual() {
        return arbolActual;
    }

    public boolean tieneArbolMostrado() {
        return arbolActual != null;
    }

    private void mostrarDetalleNodoSeleccionado() {
        TreePath path = arbol.getSelectionPath();
        if (path == null) {
            detalle.setText("Selecciona un nodo del árbol para ver su detalle.");
            return;
        }
        Object last = ((DefaultMutableTreeNode) path.getLastPathComponent()).getUserObject();
        if (!(last instanceof ConstructorArbolDerivacion.InfoNodo)) {
            detalle.setText(String.valueOf(last));
            return;
        }
        ConstructorArbolDerivacion.InfoNodo n = (ConstructorArbolDerivacion.InfoNodo) last;
        StringBuilder sb = new StringBuilder();
        sb.append("Tipo: ").append(n.tipo).append('\n');
        sb.append("Símbolo: ").append(n.simbolo).append('\n');
        if (n.tipo == NodoDerivacion.Tipo.NO_TERMINAL) {
            sb.append("Producción: ").append(n.produccion >= 0 ? "#" + n.produccion : "-").append('\n');
            sb.append("Regla: ").append(n.produccionTexto != null ? n.produccionTexto : "-").append('\n');
        }
        if (n.tipo == NodoDerivacion.Tipo.TERMINAL || n.tipo == NodoDerivacion.Tipo.ERROR) {
            sb.append("Lexema: ").append(n.lexema == null || n.lexema.isEmpty() ? "-" : n.lexema).append('\n');
            sb.append("Línea: ").append(n.tienePosicion() ? n.linea1() : "-").append('\n');
            sb.append("Columna: ").append(n.tienePosicion() ? n.columna1() : "-").append('\n');
        }
        if (n.tipo == NodoDerivacion.Tipo.EPSILON) {
            sb.append("Representa una producción vacía real (ε).\n");
        }
        detalle.setText(sb.toString());
        detalle.setCaretPosition(0);
    }

    private void expandirTodo() {
        for (int i = 0; i < arbol.getRowCount(); i++) {
            arbol.expandRow(i);
        }
    }

    private void colapsarTodo() {
        for (int i = arbol.getRowCount() - 1; i >= 1; i--) {
            arbol.collapseRow(i);
        }
    }

    private void expandirNiveles(int niveles) {
        // Expandir por niveles para árboles grandes.
        for (int nivel = 0; nivel < niveles; nivel++) {
            int rows = arbol.getRowCount();
            for (int i = 0; i < rows; i++) {
                TreePath path = arbol.getPathForRow(i);
                if (path != null && path.getPathCount() <= niveles + 1) {
                    arbol.expandRow(i);
                }
            }
        }
    }

    private static class Renderizador extends DefaultTreeCellRenderer {
        @Override
        public Component getTreeCellRendererComponent(JTree tree, Object value, boolean sel, boolean expanded,
                                                      boolean leaf, int row, boolean hasFocus) {
            super.getTreeCellRendererComponent(tree, value, sel, expanded, leaf, row, hasFocus);
            setOpaque(true);
            setBackgroundNonSelectionColor(BG_OUTPUT);
            setBackgroundSelectionColor(SELECTION);
            setTextNonSelectionColor(FG_PRIMARY);
            setTextSelectionColor(Color.WHITE);
            setBorderSelectionColor(SELECTION);
            setFont(new Font("Segoe UI", Font.PLAIN, 13));

            if (value instanceof DefaultMutableTreeNode) {
                Object uo = ((DefaultMutableTreeNode) value).getUserObject();
                if (uo instanceof ConstructorArbolDerivacion.InfoNodo) {
                    ConstructorArbolDerivacion.InfoNodo n = (ConstructorArbolDerivacion.InfoNodo) uo;
                    switch (n.tipo) {
                        case NO_TERMINAL:
                            setForeground(sel ? Color.WHITE : ACCENT);
                            setText("<html><b>" + escape(n.simbolo) + "</b> <span style='color:#91A4B0;'>"
                                    + (n.produccion >= 0 ? "(p" + n.produccion + ")" : "") + "</span></html>");
                            setToolTipText(n.produccionTexto);
                            break;
                        case TERMINAL:
                            setForeground(sel ? Color.WHITE : SUCCESS);
                            setText("<html>" + escape(n.simbolo) + " <span style='color:#D7DEE8;'>→ " + escape(n.lexema) + "</span>"
                                    + (n.tienePosicion() ? " <span style='color:#91A4B0;'>[" + n.linea1() + ":" + n.columna1() + "]</span>" : "")
                                    + "</html>");
                            setToolTipText("Terminal " + n.simbolo + " lexema=" + n.lexema);
                            break;
                        case EPSILON:
                            setForeground(sel ? Color.WHITE : FG_SECOND);
                            setText("ε (vacío)");
                            setToolTipText("Producción vacía");
                            break;
                        case ERROR:
                            setForeground(sel ? Color.WHITE : PanelDerivacion.ERROR);
                            setText("error" + (n.lexema != null && !n.lexema.isEmpty() ? " (" + n.lexema + ")" : ""));
                            setToolTipText("Nodo de recuperación/error sintáctico");
                            break;
                    }
                } else {
                    setForeground(sel ? Color.WHITE : FG_PRIMARY);
                    setToolTipText(String.valueOf(uo));
                }
            }
            return this;
        }

        private String escape(String s) {
            if (s == null) return "";
            return s.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;");
        }
    }
}
