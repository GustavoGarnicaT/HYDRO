package codigo.ide;

import codigo.ErrorHYDRO;
import codigo.ast.Programa;
import codigo.ide.astgrafo.PanelGrafoAst;
import codigo.ide.derivacion.ArbolDerivacion;
import codigo.ide.derivacion.PanelDerivacion;
import com.formdev.flatlaf.FlatDarkLaf;
import java.awt.BorderLayout;
import java.awt.CardLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.EventQueue;
import java.awt.Font;
import java.awt.GridBagLayout;
import java.awt.event.ActionEvent;
import java.awt.event.InputEvent;
import java.awt.event.KeyEvent;
import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.List;
import javax.swing.AbstractAction;
import javax.swing.Action;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JFileChooser;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JMenu;
import javax.swing.JMenuBar;
import javax.swing.JMenuItem;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JSplitPane;
import javax.swing.JTabbedPane;
import javax.swing.JTable;
import javax.swing.JTextArea;
import javax.swing.JToolBar;
import javax.swing.JTree;
import javax.swing.KeyStroke;
import javax.swing.SwingConstants;
import javax.swing.ToolTipManager;
import javax.swing.UIManager;
import javax.swing.event.CaretEvent;
import javax.swing.event.CaretListener;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import javax.swing.filechooser.FileNameExtensionFilter;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.DefaultTableModel;
import javax.swing.text.DefaultHighlighter;
import javax.swing.text.Highlighter;
import javax.swing.tree.DefaultMutableTreeNode;
import javax.swing.tree.DefaultTreeCellRenderer;
import javax.swing.tree.DefaultTreeModel;
import javax.swing.tree.TreePath;
import org.fife.ui.rsyntaxtextarea.AbstractTokenMakerFactory;
import org.fife.ui.rsyntaxtextarea.TokenMakerFactory;
import org.fife.ui.rtextarea.RTextScrollPane;

public class VentanaPrincipalHydro extends JFrame {

    private static final Color BG_APP = new Color(0x101820);
    private static final Color BG_PANEL = new Color(0x172B36);
    private static final Color BG_EDITOR = new Color(0x111820);
    private static final Color BG_OUTPUT = new Color(0x14212B);
    private static final Color BG_HEADER = new Color(0x203340);
    private static final Color BG_ROW_ALT = new Color(0x192A35);
    private static final Color BORDER = new Color(0x2B414D);
    private static final Color BORDER_STRONG = new Color(0x355362);
    private static final Color GRID = new Color(0x2B414D);
    private static final Color FG_PRIMARY = new Color(0xD7DEE8);
    private static final Color FG_SECOND = new Color(0x91A4B0);
    private static final Color ACCENT = new Color(0x35B8C5);
    private static final Color ACCENT_FUERTE = new Color(0x237D87);
    private static final Color SUCCESS = new Color(0x66C995);
    private static final Color ERROR = new Color(0xE06C75);
    private static final Color WARNING = new Color(0xD9B06A);
    private static final Color SELECTION = new Color(0x254A59);
    private static final Color CURRENT_LINE = new Color(0x192A35);
    private static final Color ROW_ALTERNATIVA = BG_ROW_ALT;

    /** Aliases conservados para el resto de la clase. */
    private static final Color BG_MAIN = BG_APP;
    private static final Color FG_MAIN = FG_PRIMARY;

    private final ControladorCompiladorHydro controlador = new ControladorCompiladorHydro();
    private final ExtractorSimbolos extractorSimbolos = new ExtractorSimbolos();

    private org.fife.ui.rsyntaxtextarea.RSyntaxTextArea editor;
    private JTextArea salidaSintaxis;

    private JTable tablaTokens;
    private DefaultTableModel modeloTokens;
    private JPanel panelTokens;
    private CardLayout tarjetasTokens;
    private JLabel etiquetaTokensVacia;

    private JTable tablaSimbolos;
    private DefaultTableModel modeloSimbolos;
    private JPanel panelSimbolos;
    private CardLayout tarjetasSimbolos;
    private JLabel etiquetaSimbolosVacia;

    private JTable tablaErrores;
    private DefaultTableModel modeloErrores;
    private JPanel panelErrores;
    private CardLayout tarjetasErrores;
    private JLabel etiquetaErroresVacia;
    private PanelGrafoAst panelGrafoAst;
    private PanelDerivacion panelDerivacion;
    private JTree arbolExplorador;
    private JTabbedPane pestanasSalida;

    private JLabel etiquetaEstado;
    private JLabel etiquetaArchivo;
    private JLabel etiquetaCursor;
    private JLabel etiquetaAnalisis;
    /** Marcas visuales correspondientes únicamente a diagnósticos ya emitidos. */
    private final List<Object> marcadoresDiagnostico = new ArrayList<Object>();

    private File archivoActual;
    /** Carpeta raíz mostrada en el explorador de archivos. */
    private File directorioActual;
    /** Último AST generado por una compilación sintáctica exitosa. */
    private Programa ultimoAst;

    /** Inicializa la ventana principal y su estado inicial. */
    public VentanaPrincipalHydro() {
        super("HYDRO IDE - Compilador");
        inicializarInterfaz();
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setSize(1440, 900);
        setMinimumSize(new Dimension(1100, 700));
        setLocationRelativeTo(null);
        establecerDirectorioActual(new File(System.getProperty("user.dir")));
        refrescarExplorador();
        actualizarTitulo();
        actualizarEstadoCursor();
        limpiarSalidas(false);
        cargarCatalogoTokens();
        establecerEstado("Listo", FG_SECOND);
    }

    /** Construye y organiza todos los componentes de la interfaz. */
    private void inicializarInterfaz() {
        JPanel root = new JPanel(new BorderLayout());
        root.setBackground(BG_APP);
        setContentPane(root);

        setJMenuBar(crearBarraMenus());
        root.add(crearBarraHerramientas(), BorderLayout.NORTH);

        JSplitPane mainSplit = new JSplitPane(JSplitPane.HORIZONTAL_SPLIT);
        mainSplit.setBorder(BorderFactory.createEmptyBorder());
        mainSplit.setBackground(BG_APP);
        mainSplit.setDividerSize(8);
        mainSplit.setContinuousLayout(true);
        mainSplit.setOneTouchExpandable(false);
        mainSplit.setLeftComponent(crearPanelExplorador());
        mainSplit.setRightComponent(crearDivisionEditorSalida());
        mainSplit.setDividerLocation(280);
        root.add(mainSplit, BorderLayout.CENTER);

        root.add(crearBarraEstado(), BorderLayout.SOUTH);
    }

    /** Crea y configura la barra de menús. */
    private JMenuBar crearBarraMenus() {
        JMenuBar bar = new JMenuBar();
        bar.setBackground(new Color(0x1A1D23));
        bar.setBorder(BorderFactory.createMatteBorder(0, 0, 1, 0, BORDER));

        JMenu fileMenu = new JMenu("Archivo");
        fileMenu.setFont(new Font("Segoe UI", Font.PLAIN, 13));
        fileMenu.setForeground(FG_PRIMARY);
        fileMenu.add(menuItem("Abrir...", KeyStroke.getKeyStroke(KeyEvent.VK_O, InputEvent.CTRL_DOWN_MASK), e -> abrirArchivo()));
        fileMenu.add(menuItem("Guardar", KeyStroke.getKeyStroke(KeyEvent.VK_S, InputEvent.CTRL_DOWN_MASK), e -> guardarArchivo(false)));
        fileMenu.add(menuItem("Guardar como...", null, e -> guardarArchivo(true)));
        fileMenu.addSeparator();
        fileMenu.add(menuItem("Salir", null, e -> dispose()));

        JMenu analysisMenu = new JMenu("Análisis");
        analysisMenu.add(menuItem("Compilar", KeyStroke.getKeyStroke(KeyEvent.VK_F5, 0), e -> ejecutarCompilacion()));
        analysisMenu.addSeparator();
        analysisMenu.add(menuItem("Limpiar salidas", KeyStroke.getKeyStroke(KeyEvent.VK_L, InputEvent.CTRL_DOWN_MASK), e -> limpiarSalidas(true)));

        JMenu viewMenu = new JMenu("Ver");
        viewMenu.add(menuItem("Refrescar explorador", KeyStroke.getKeyStroke(KeyEvent.VK_F5, InputEvent.SHIFT_DOWN_MASK), e -> refrescarExplorador()));
        viewMenu.addSeparator();
        viewMenu.add(menuItem("Ir a pestaña Tokens", null, e -> pestanasSalida.setSelectedIndex(0)));
        viewMenu.add(menuItem("Ir a pestaña Símbolos", null, e -> pestanasSalida.setSelectedIndex(1)));
        viewMenu.add(menuItem("Ir a pestaña Errores", null, e -> pestanasSalida.setSelectedIndex(2)));
        viewMenu.add(menuItem("Ir a pestaña AST", null, e -> pestanasSalida.setSelectedIndex(3)));
        viewMenu.add(menuItem("Ir a pestaña Derivación", null, e -> pestanasSalida.setSelectedIndex(4)));
        viewMenu.add(menuItem("Ir a pestaña Análisis Sintáctico", null, e -> pestanasSalida.setSelectedIndex(5)));

        JMenu helpMenu = new JMenu("Ayuda");
        helpMenu.add(menuItem("Acerca de HYDRO IDE", null, e -> mostrarAcercaDe()));

        bar.add(fileMenu);
        bar.add(analysisMenu);
        bar.add(viewMenu);
        bar.add(helpMenu);
        return bar;
    }

    private JMenuItem menuItem(String text, KeyStroke keyStroke, java.awt.event.ActionListener action) {
        JMenuItem item = new JMenuItem(text);
        if (keyStroke != null) item.setAccelerator(keyStroke);
        item.addActionListener(action);
        return item;
    }

    /** Crea y configura la barra de herramientas. */
    private JToolBar crearBarraHerramientas() {
        JToolBar toolBar = new JToolBar();
        toolBar.setFloatable(false);
        toolBar.setOpaque(true);
        toolBar.setBackground(BG_PANEL);
        toolBar.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(0, 0, 1, 0, BORDER),
                BorderFactory.createEmptyBorder(6, 8, 6, 8)));

        toolBar.add(crearBotonHerramienta("Abrir", "Abrir archivo fuente", e -> abrirArchivo()));
        toolBar.add(crearBotonHerramienta("Guardar", "Guardar archivo", e -> guardarArchivo(false)));
        toolBar.addSeparator();
        JButton compilar = crearBotonHerramienta("Compilar", "Compilar (análisis léxico y sintáctico)", e -> ejecutarCompilacion());
        compilar.putClientProperty("JButton.buttonType", "roundRect");
        compilar.setBackground(ACCENT_FUERTE);
        compilar.setForeground(Color.WHITE);
        compilar.setFont(compilar.getFont().deriveFont(Font.BOLD));
        toolBar.add(compilar);
        toolBar.addSeparator();
        toolBar.add(crearBotonHerramienta("Limpiar", "Limpiar paneles de salida", e -> limpiarSalidas(true)));
        toolBar.add(crearBotonHerramienta("Explorador", "Refrescar explorador", e -> refrescarExplorador()));

        return toolBar;
    }

    private JButton crearBotonHerramienta(String text, String tooltip, java.awt.event.ActionListener action) {
        JButton b = new JButton(text);
        b.setToolTipText(tooltip);
        b.setFocusable(false);
        b.putClientProperty("JButton.buttonType", "toolBar");
        b.setFont(new Font("Segoe UI", Font.PLAIN, 13));
        b.setForeground(FG_PRIMARY);
        b.addActionListener(action);
        return b;
    }

    /** Crea la división principal entre editor y panel de salidas. */
    private JSplitPane crearDivisionEditorSalida() {
        JSplitPane split = new JSplitPane(JSplitPane.VERTICAL_SPLIT);
        split.setBorder(BorderFactory.createEmptyBorder());
        split.setBackground(BG_APP);
        split.setDividerSize(8);
        split.setContinuousLayout(true);
        split.setOneTouchExpandable(false);
        split.setResizeWeight(0.66);
        split.setTopComponent(crearPanelEditor());
        split.setBottomComponent(crearPestanasSalida());
        split.setDividerLocation(500);
        return split;
    }

    /** Crea el panel del explorador de archivos. */
    private JPanel crearPanelExplorador() {
        JPanel panel = new JPanel(new BorderLayout());
        panel.setBackground(BG_PANEL);
        panel.setBorder(BorderFactory.createMatteBorder(0, 0, 0, 1, BORDER));

        JLabel title = crearTituloSeccion("Explorador de proyecto");
        panel.add(title, BorderLayout.NORTH);

        arbolExplorador = new JTree(new DefaultTreeModel(new DefaultMutableTreeNode("(sin directorio)")));
        arbolExplorador.setRootVisible(true);
        arbolExplorador.setShowsRootHandles(true);
        arbolExplorador.setBackground(BG_PANEL);
        arbolExplorador.setForeground(FG_PRIMARY);
        arbolExplorador.setRowHeight(24);
        arbolExplorador.setBorder(BorderFactory.createEmptyBorder(4, 4, 4, 4));
        arbolExplorador.setCellRenderer(new RenderizadorExplorador());
        ToolTipManager.sharedInstance().registerComponent(arbolExplorador);
        arbolExplorador.addMouseListener(new java.awt.event.MouseAdapter() {
            @Override
            public void mouseClicked(java.awt.event.MouseEvent e) {
                if (e.getClickCount() == 2) {
                    abrirArchivoSeleccionadoExplorador();
                }
            }
        });

        JScrollPane scroll = new JScrollPane(arbolExplorador);
        scroll.setBorder(BorderFactory.createEmptyBorder());
        scroll.getViewport().setBackground(BG_PANEL);
        panel.add(scroll, BorderLayout.CENTER);
        return panel;
    }

    /** Crea una cabecera de sección coherente con el resto de paneles. */
    private JLabel crearTituloSeccion(String texto) {
        JLabel title = new JLabel(texto);
        title.setOpaque(true);
        title.setBackground(BG_HEADER);
        title.setForeground(FG_PRIMARY);
        title.setFont(new Font("Segoe UI", Font.BOLD, 12));
        title.setPreferredSize(new Dimension(100, 30));
        title.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(0, 0, 1, 0, BORDER),
                BorderFactory.createEmptyBorder(0, 10, 0, 10)));
        return title;
    }

    /** Crea el editor de código con resaltado HYDRO y números de línea. */
    private JPanel crearPanelEditor() {
        JPanel panel = new JPanel(new BorderLayout());
        panel.setBackground(BG_APP);

        JLabel title = crearTituloSeccion("Editor HYDRO");
        panel.add(title, BorderLayout.NORTH);

        editor = new org.fife.ui.rsyntaxtextarea.RSyntaxTextArea(20, 60);
        configurarEditor();

        RTextScrollPane sp = new RTextScrollPane(editor);
        sp.setFoldIndicatorEnabled(false);
        sp.setLineNumbersEnabled(true);
        sp.setBorder(BorderFactory.createEmptyBorder());
        sp.setBackground(BG_EDITOR);
        sp.getViewport().setBackground(BG_EDITOR);
        sp.getGutter().setBackground(BG_PANEL);
        sp.getGutter().setLineNumberColor(FG_SECOND);
        sp.getGutter().setBorderColor(BORDER);
        panel.add(sp, BorderLayout.CENTER);
        return panel;
    }

    /** Aplica configuración visual y de comportamiento al editor. */
    private void configurarEditor() {
        AbstractTokenMakerFactory atmf = (AbstractTokenMakerFactory) TokenMakerFactory.getDefaultInstance();
        atmf.putMapping("text/hydro", MarcadorTokensHydro.class.getName());
        editor.setSyntaxEditingStyle("text/hydro");
        editor.setCodeFoldingEnabled(false);
        editor.setAntiAliasingEnabled(true);
        editor.setHighlightCurrentLine(true);
        editor.setCurrentLineHighlightColor(CURRENT_LINE);
        editor.setBackground(BG_EDITOR);
        editor.setForeground(FG_PRIMARY);
        editor.setCaretColor(new Color(0xE6EDF3));
        editor.setSelectionColor(SELECTION);
        editor.setSelectedTextColor(Color.WHITE);
        editor.setTabSize(4);
        editor.setTabsEmulated(true);
        editor.setMargin(new java.awt.Insets(6, 8, 6, 8));
        editor.setFont(new Font("Consolas", Font.PLAIN, 14));
        editor.setBracketMatchingEnabled(true);
        editor.setMatchedBracketBGColor(new Color(0x2E3A4A));
        editor.setMatchedBracketBorderColor(ACCENT);
        editor.setPaintTabLines(false);
        editor.setAutoIndentEnabled(true);

        // El esquema debe aplicarse después de fijar la fuente y el estilo.
        MarcadorTokensHydro.aplicarEsquema(editor);

        editor.addCaretListener(new CaretListener() {
            @Override
            public void caretUpdate(CaretEvent e) {
                actualizarEstadoCursor();
            }
        });

        // Al modificar el código, los resultados de la compilación anterior dejan
        // de ser válidos: se limpian tablas, errores y AST para evitar datos obsoletos.
        editor.getDocument().addDocumentListener(new DocumentListener() {
            @Override
            public void insertUpdate(DocumentEvent e) {
                invalidarResultadosPorCambio();
            }

            @Override
            public void removeUpdate(DocumentEvent e) {
                invalidarResultadosPorCambio();
            }

            @Override
            public void changedUpdate(DocumentEvent e) {
                invalidarResultadosPorCambio();
            }
        });
    }

    /** Crea las pestañas de salida integradas en la ventana principal. */
    private JTabbedPane crearPestanasSalida() {
        pestanasSalida = new JTabbedPane();
        pestanasSalida.setBorder(BorderFactory.createMatteBorder(1, 0, 0, 0, BORDER));
        pestanasSalida.setFont(new Font("Segoe UI", Font.PLAIN, 13));
        pestanasSalida.setBackground(BG_PANEL);
        pestanasSalida.setForeground(FG_SECOND);
        // Seis pestañas caben a los anchos mínimos de la ventana sin controles de desplazamiento.
        pestanasSalida.setTabLayoutPolicy(JTabbedPane.WRAP_TAB_LAYOUT);

        salidaSintaxis = crearAreaSalida();

        modeloErrores = crearModeloNoEditable(new Object[]{"Tipo", "Código", "Línea", "Columna", "Mensaje", "Lexema"});
        tablaErrores = crearTabla(modeloErrores, new int[]{80, 90, 70, 70, 620, 140}, 1, 2, 3);
        boolean[] centrarErrores = (boolean[]) tablaErrores.getClientProperty("hydro.columnasCentradas");
        tablaErrores.setDefaultRenderer(Object.class, new RenderizadorErrores(centrarErrores));
        ToolTipManager.sharedInstance().registerComponent(tablaErrores);

        panelGrafoAst = new PanelGrafoAst();
        panelDerivacion = new PanelDerivacion();

        pestanasSalida.addTab("Tokens", crearPanelTokens());
        pestanasSalida.addTab("Símbolos", crearPanelSimbolos());
        pestanasSalida.addTab("Errores", crearPanelErrores());
        pestanasSalida.addTab("AST", panelGrafoAst);
        pestanasSalida.addTab("Derivación", panelDerivacion);
        pestanasSalida.addTab("Análisis Sintáctico", envolverSalida(salidaSintaxis));

        return pestanasSalida;
    }

    /** Crea la pestaña de errores conservando la tabla y añadiendo un estado vacío. */
    private JPanel crearPanelErrores() {
        tarjetasErrores = new CardLayout();
        panelErrores = new JPanel(tarjetasErrores);
        panelErrores.setBackground(BG_PANEL);

        etiquetaErroresVacia = crearEtiquetaVacia("Sin errores: la compilación no reportó diagnósticos.");
        panelErrores.add(envolverConDesplazamiento(tablaErrores), "tabla");
        panelErrores.add(crearPanelVacio(etiquetaErroresVacia), "vacio");
        tarjetasErrores.show(panelErrores, "vacio");
        return panelErrores;
    }

    /** Crea la pestaña de catálogo de tokens declarados (catálogo estático de Tokens.java). */
    private JPanel crearPanelTokens() {
        tarjetasTokens = new CardLayout();
        panelTokens = new JPanel(tarjetasTokens);
        panelTokens.setBackground(BG_PANEL);

        modeloTokens = crearModeloNoEditable(new Object[]{"Prioridad", "Token", "Patrón léxico", "Ejemplo de lexema", "Acción léxica"});
        tablaTokens = crearTabla(modeloTokens, new int[]{70, 170, 260, 170, 400}, 0);

        JLabel nota = new JLabel("Catálogo estático de Tokens.java (48 constantes). Espacios en blanco [ \\t\\r\\n]+ se ignoran; EOF marca fin de entrada (no son constantes de Tokens.java).");
        nota.setForeground(FG_SECOND);
        nota.setFont(new Font("Segoe UI", Font.PLAIN, 11));
        nota.setBorder(BorderFactory.createEmptyBorder(4, 8, 4, 8));

        JPanel tablaConNota = new JPanel(new BorderLayout());
        tablaConNota.setBackground(BG_PANEL);
        tablaConNota.add(envolverConDesplazamiento(tablaTokens), BorderLayout.CENTER);
        tablaConNota.add(nota, BorderLayout.SOUTH);

        etiquetaTokensVacia = crearEtiquetaVacia("No se pudo cargar el catálogo de tokens.");
        panelTokens.add(tablaConNota, "tabla");
        panelTokens.add(crearPanelVacio(etiquetaTokensVacia), "vacio");
        tarjetasTokens.show(panelTokens, "vacio");
        return panelTokens;
    }

    /** Crea la pestaña de lexemas reconocidos del código fuente (registro léxico completo). */
    private JPanel crearPanelSimbolos() {
        tarjetasSimbolos = new CardLayout();
        panelSimbolos = new JPanel(tarjetasSimbolos);
        panelSimbolos.setBackground(BG_PANEL);

        modeloSimbolos = crearModeloNoEditable(new Object[]{"N.\u00BA", "Lexema", "Token", "Categor\u00EDa", "L\u00EDnea", "Columna"});
        tablaSimbolos = crearTabla(modeloSimbolos, new int[]{55, 220, 170, 170, 70, 70}, 0, 4, 5);

        etiquetaSimbolosVacia = crearEtiquetaVacia("Sin lexemas: ejecute Compilar para analizar el código.");
        panelSimbolos.add(envolverConDesplazamiento(tablaSimbolos), "tabla");
        panelSimbolos.add(crearPanelVacio(etiquetaSimbolosVacia), "vacio");
        tarjetasSimbolos.show(panelSimbolos, "vacio");
        return panelSimbolos;
    }

    /** Crea un modelo de tabla no editable. */
    private DefaultTableModel crearModeloNoEditable(Object[] columnas) {
        return new DefaultTableModel(columnas, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };
    }

    /** Crea una tabla con el estilo visual común del IDE. */
    private JTable crearTabla(DefaultTableModel modelo, int[] anchos, int... columnasCentradas) {
        JTable tabla = new JTable(modelo);
        tabla.setFillsViewportHeight(true);
        tabla.setRowHeight(28);
        tabla.setBackground(BG_PANEL);
        tabla.setForeground(FG_PRIMARY);
        tabla.setGridColor(GRID);
        tabla.setShowHorizontalLines(true);
        tabla.setShowVerticalLines(false);
        tabla.setIntercellSpacing(new Dimension(0, 1));
        tabla.setSelectionBackground(SELECTION);
        tabla.setSelectionForeground(Color.WHITE);
        tabla.getTableHeader().setReorderingAllowed(false);
        tabla.getTableHeader().setBackground(BG_HEADER);
        tabla.getTableHeader().setForeground(FG_PRIMARY);
        tabla.getTableHeader().setFont(new Font("Segoe UI", Font.BOLD, 12));
        tabla.getTableHeader().setPreferredSize(new Dimension(0, 30));
        tabla.setAutoResizeMode(JTable.AUTO_RESIZE_LAST_COLUMN);
        for (int i = 0; i < anchos.length && i < tabla.getColumnModel().getColumnCount(); i++) {
            tabla.getColumnModel().getColumn(i).setPreferredWidth(anchos[i]);
        }

        boolean[] centrar = new boolean[tabla.getColumnModel().getColumnCount()];
        for (int indice : columnasCentradas) {
            if (indice >= 0 && indice < centrar.length) {
                centrar[indice] = true;
            }
        }
        tabla.putClientProperty("hydro.columnasCentradas", centrar);
        tabla.setDefaultRenderer(Object.class, new RenderizadorFilas(centrar));
        return tabla;
    }

    /** Crea una etiqueta para el estado vacío de una tabla. */
    private JLabel crearEtiquetaVacia(String texto) {
        JLabel etiqueta = new JLabel(texto, SwingConstants.CENTER);
        etiqueta.setForeground(FG_SECOND);
        etiqueta.setFont(new Font("Segoe UI", Font.PLAIN, 13));
        etiqueta.setBorder(BorderFactory.createEmptyBorder(24, 24, 24, 24));
        return etiqueta;
    }

    /** Envuelve una etiqueta en un panel centrado para usarla como estado vacío. */
    private JPanel crearPanelVacio(JLabel etiqueta) {
        JPanel panel = new JPanel(new GridBagLayout());
        panel.setBackground(BG_PANEL);
        panel.add(etiqueta);
        return panel;
    }

    /**
     * Renderizador de filas con fondo alterno, selección y alineación por columna.
     * Conserva la alternancia también en las columnas numéricas centradas.
     */
    private static class RenderizadorFilas extends DefaultTableCellRenderer {
        private final boolean[] centrar;

        RenderizadorFilas(boolean[] centrar) {
            this.centrar = centrar;
        }

        @Override
        public Component getTableCellRendererComponent(JTable table, Object value, boolean isSelected,
                boolean hasFocus, int row, int column) {
            Component c = super.getTableCellRendererComponent(table, value, isSelected, hasFocus, row, column);
            boolean centrada = centrar != null && column >= 0 && column < centrar.length && centrar[column];
            setHorizontalAlignment(centrada ? SwingConstants.CENTER : SwingConstants.LEFT);
            setBorder(BorderFactory.createEmptyBorder(0, 10, 0, 10));
            if (!isSelected) {
                c.setBackground(row % 2 == 0 ? BG_PANEL : ROW_ALTERNATIVA);
                c.setForeground(FG_PRIMARY);
            } else {
                c.setBackground(SELECTION);
                c.setForeground(Color.WHITE);
            }
            return c;
        }
    }

    /**
     * Renderizador de la tabla de errores: distingue visualmente los errores
     * léxicos (ámbar) de los sintácticos (rojo) y conserva la alternancia.
     */
    private static class RenderizadorErrores extends RenderizadorFilas {
        RenderizadorErrores(boolean[] centrar) {
            super(centrar);
        }

        @Override
        public Component getTableCellRendererComponent(JTable table, Object value, boolean isSelected,
                boolean hasFocus, int row, int column) {
            Component c = super.getTableCellRendererComponent(table, value, isSelected, hasFocus, row, column);
            if (!isSelected) {
                Object tipo = table.getModel().getValueAt(row, 0);
                c.setForeground("Léxico".equals(String.valueOf(tipo))
                        ? VentanaPrincipalHydro.WARNING : VentanaPrincipalHydro.ERROR);
            }
            setToolTipText(column == 4 && value != null ? value.toString() : null);
            return c;
        }
    }

    /** Renderizador del explorador: muestra solo el nombre y la ruta en el tooltip. */
    private static class RenderizadorExplorador extends DefaultTreeCellRenderer {
        @Override
        public Component getTreeCellRendererComponent(JTree tree, Object value, boolean sel,
                boolean expanded, boolean leaf, int row, boolean hasFocus) {
            super.getTreeCellRendererComponent(tree, value, sel, expanded, leaf, row, hasFocus);
            Object user = value;
            if (value instanceof DefaultMutableTreeNode) {
                user = ((DefaultMutableTreeNode) value).getUserObject();
            }
            if (user instanceof File) {
                File f = (File) user;
                String name = f.getName();
                setText(name == null || name.isEmpty() ? f.getAbsolutePath() : name);
                setToolTipText(f.getAbsolutePath());
                if (f.isDirectory()) {
                    setIcon(UIManager.getIcon(expanded ? "Tree.openIcon" : "Tree.closedIcon"));
                } else {
                    setIcon(UIManager.getIcon("Tree.leafIcon"));
                }
            } else {
                setText(String.valueOf(user));
                setToolTipText(null);
            }
            if (sel) {
                setBackground(SELECTION);
                setForeground(Color.WHITE);
            } else {
                setBackground(BG_PANEL);
                setForeground(FG_PRIMARY);
            }
            return this;
        }
    }

    /** Crea un área de texto de salida en modo solo lectura. */
    private JTextArea crearAreaSalida() {
        JTextArea area = new JTextArea();
        area.setEditable(false);
        area.setLineWrap(false);
        area.setBackground(BG_OUTPUT);
        area.setForeground(FG_PRIMARY);
        area.setCaretColor(new Color(0xE6EDF3));
        area.setSelectionColor(SELECTION);
        area.setSelectedTextColor(Color.WHITE);
        area.setTabSize(4);
        area.setFont(new Font("Consolas", Font.PLAIN, 13));
        area.setBorder(BorderFactory.createEmptyBorder(8, 10, 8, 10));
        return area;
    }

    private JScrollPane envolverConDesplazamiento(java.awt.Component c) {
        JScrollPane sp = new JScrollPane(c);
        sp.setBorder(BorderFactory.createEmptyBorder());
        sp.getViewport().setBackground(BG_PANEL);
        return sp;
    }

    private JScrollPane envolverSalida(JTextArea area) {
        JScrollPane sp = new JScrollPane(area);
        sp.setBorder(BorderFactory.createEmptyBorder());
        sp.getViewport().setBackground(BG_OUTPUT);
        return sp;
    }

    /** Crea la barra de estado inferior. */
    private JPanel crearBarraEstado() {
        JPanel bar = new JPanel(new BorderLayout());
        bar.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(1, 0, 0, 0, BORDER),
                BorderFactory.createEmptyBorder(6, 10, 6, 10)));
        bar.setBackground(BG_PANEL);

        etiquetaEstado = new JLabel("Listo");
        etiquetaEstado.setForeground(FG_SECOND);
        etiquetaEstado.setFont(new Font("Segoe UI", Font.BOLD, 12));

        etiquetaArchivo = new JLabel("Sin archivo", SwingConstants.CENTER);
        etiquetaArchivo.setForeground(FG_SECOND);
        etiquetaArchivo.setFont(new Font("Segoe UI", Font.PLAIN, 12));

        JPanel right = new JPanel(new java.awt.FlowLayout(java.awt.FlowLayout.RIGHT, 12, 0));
        right.setOpaque(false);
        etiquetaCursor = new JLabel("Línea 1, Columna 1");
        etiquetaCursor.setForeground(FG_SECOND);
        etiquetaCursor.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        etiquetaAnalisis = new JLabel("Sin análisis");
        etiquetaAnalisis.setForeground(FG_SECOND);
        etiquetaAnalisis.setFont(new Font("Segoe UI", Font.PLAIN, 12));

        javax.swing.JSeparator separador = new javax.swing.JSeparator(SwingConstants.VERTICAL);
        separador.setPreferredSize(new Dimension(1, 16));
        separador.setForeground(BORDER_STRONG);

        right.add(etiquetaCursor);
        right.add(separador);
        right.add(etiquetaAnalisis);

        bar.add(etiquetaEstado, BorderLayout.WEST);
        bar.add(etiquetaArchivo, BorderLayout.CENTER);
        bar.add(right, BorderLayout.EAST);
        return bar;
    }

    // ---------- Actions ----------

    /** Abre un archivo de código y lo carga en el editor. */
    private void abrirArchivo() {
        JFileChooser chooser = crearSelectorArchivo("Abrir archivo HYDRO");
        int result = chooser.showOpenDialog(this);
        if (result != JFileChooser.APPROVE_OPTION) {
            establecerEstado("Apertura cancelada", FG_SECOND);
            return;
        }
        File selected = chooser.getSelectedFile();
        if (selected == null) {
            establecerEstado("Apertura cancelada", FG_SECOND);
            return;
        }
        if (!selected.exists() || !selected.isFile()) {
            JOptionPane.showMessageDialog(this, "El archivo seleccionado no existe.", "Abrir archivo", JOptionPane.ERROR_MESSAGE);
            establecerEstado("No se pudo abrir el archivo", ERROR);
            return;
        }
        try {
            String content = new String(Files.readAllBytes(selected.toPath()), StandardCharsets.UTF_8);
            editor.setText(content);
            editor.setCaretPosition(0);
            editor.discardAllEdits();
            archivoActual = selected;
            establecerDirectorioActual(selected.getParentFile());
            refrescarExplorador();
            limpiarSalidas(false);
            actualizarTitulo();
            establecerEstado("Archivo cargado correctamente", SUCCESS);
            etiquetaAnalisis.setText("Sin análisis");
            etiquetaAnalisis.setForeground(FG_SECOND);
        } catch (IOException ex) {
            JOptionPane.showMessageDialog(this, "No se pudo leer el archivo:\n" + ex.getMessage(), "Abrir archivo", JOptionPane.ERROR_MESSAGE);
            establecerEstado("Error al abrir archivo", ERROR);
        }
    }

    /** Guarda el archivo actual; permite "Guardar como" cuando corresponde. */
    private void guardarArchivo(boolean saveAs) {
        File target = archivoActual;
        if (saveAs || target == null) {
            JFileChooser chooser = crearSelectorArchivo("Guardar archivo HYDRO");
            if (target != null) {
                chooser.setSelectedFile(target);
            } else if (directorioActual != null) {
                chooser.setCurrentDirectory(directorioActual);
            }
            int result = chooser.showSaveDialog(this);
            if (result != JFileChooser.APPROVE_OPTION) {
                establecerEstado("Guardado cancelado", FG_SECOND);
                return;
            }
            target = chooser.getSelectedFile();
            if (target == null) {
                establecerEstado("Guardado cancelado", FG_SECOND);
                return;
            }
            if (!target.getName().contains(".")) {
                target = new File(target.getAbsolutePath() + ".txt");
            }
            if (target.exists()) {
                int confirm = JOptionPane.showConfirmDialog(this,
                        "El archivo ya existe. ¿Desea sobrescribirlo?",
                        "Confirmar guardado",
                        JOptionPane.YES_NO_OPTION,
                        JOptionPane.WARNING_MESSAGE);
                if (confirm != JOptionPane.YES_OPTION) {
                    establecerEstado("Guardado cancelado", FG_SECOND);
                    return;
                }
            }
        }

        try {
            Files.write(target.toPath(), editor.getText().getBytes(StandardCharsets.UTF_8));
            archivoActual = target;
            establecerDirectorioActual(target.getParentFile());
            refrescarExplorador();
            actualizarTitulo();
            establecerEstado("Archivo guardado", SUCCESS);
        } catch (IOException ex) {
            JOptionPane.showMessageDialog(this, "No se pudo guardar el archivo:\n" + ex.getMessage(), "Guardar archivo", JOptionPane.ERROR_MESSAGE);
            establecerEstado("Error al guardar archivo", ERROR);
        }
    }

    /**
     * Ejecuta la compilación completa (léxico y luego sintáctico si corresponde)
     * y actualiza la interfaz con los resultados.
     */
    private void ejecutarCompilacion() {
        String source = editor.getText();

        // Se limpian los resultados anteriores al iniciar una nueva compilación.
        limpiarErrores();
        limpiarMarcadoresDiagnostico();
        salidaSintaxis.setText("");
        salidaSintaxis.setForeground(FG_MAIN);
        limpiarSimbolos("Sin lexemas: ejecute Compilar para analizar el código.");
        invalidarAst("sin análisis");
        invalidarDerivacion("Analizando derivación...");
        establecerEstado("Compilando...", ACCENT);
        etiquetaAnalisis.setText("Analizando código...");
        etiquetaAnalisis.setForeground(ACCENT);

        // 1) Catálogo estático de tokens declarados (independiente del código fuente)
        cargarCatalogoTokens();

        // 2) Análisis léxico (siempre primero sobre el código fuente)
        ControladorCompiladorHydro.ResultadoLexico lexResult = controlador.analizarLexico(source);
        cargarLexemasFuente(lexResult.getTokens(), "No se reconocieron lexemas en el código fuente.");

        // 3) Análisis sintáctico con el flujo válido filtrado. Los errores
        // léxicos conservan su clasificación y no bloquean la recuperación CUP.
        ControladorCompiladorHydro.ResultadoSintactico synResult = controlador.analizarSintactico(source, lexResult);
        showResultadoSintactico(synResult);

        if (synResult.isSuccess()) {
            ultimoAst = synResult.getAst();
            refrescarArbolAst();
            ArbolDerivacion derivacion = synResult.getDerivacion();
            if (derivacion != null && derivacion.esExitosa()) {
                refrescarArbolDerivacion(derivacion);
            } else {
                invalidarDerivacionError("Derivación no disponible: no se pudo generar una derivación válida.");
            }

            // 4) Análisis semántico: solo si léxico+sintáctico fueron exitosos y hay AST.
            // La tabla de símbolos semánticos sigue existiendo internamente (no se elimina).
            codigo.semantica.ResultadoSemantico semResult = controlador.analizarSemantico(ultimoAst);
            List<ExtractorSimbolos.Simbolo> simbolosSemanticos = extractorSimbolos.extraer(semResult.getTablaSimbolos());

            if (semResult.tieneErrores()) {
                List<ControladorCompiladorHydro.MensajeDiagnostico> mensajesSem = ControladorCompiladorHydro.aMensajesSemanticos(semResult.getErrores());
                cargarErrores(mensajesSem);
                marcarDiagnosticos(mensajesSem);
                pestanasSalida.setSelectedIndex(2); // Errores
                establecerEstado("Compilaci\u00F3n fallida: se detectaron errores sem\u00E1nticos", ERROR);
                etiquetaAnalisis.setText("Compilaci\u00F3n fallida: " + mensajesSem.size() + " error(es) sem\u00E1ntico(s)");
                etiquetaAnalisis.setForeground(ERROR);
                salidaSintaxis.setText("An\u00E1lisis sint\u00E1ctico correcto. Se detectaron errores sem\u00E1nticos.");
                salidaSintaxis.setForeground(ERROR);
            } else {
                limpiarErrores();
                pestanasSalida.setSelectedIndex(3); // AST
                establecerEstado("Compilaci\u00F3n correcta", SUCCESS);
                                etiquetaAnalisis.setText("Compilación correcta | " + lexResult.getTokens().size()
                        + " lexemas | " + simbolosSemanticos.size() + " símbolos semánticos | " + CatalogoTokensHydro.totalDeclarados() + " tokens en catálogo | AST generado");
                etiquetaAnalisis.setForeground(SUCCESS);
            }
        } else {
                        invalidarAst("la compilación contiene diagnósticos; el AST no es válido.");
            String motivoDerivacion = (lexResult != null && lexResult.hasErrors())
                    ? "Derivación no disponible: la compilación contiene errores léxicos."
                    : "Derivación no disponible: la compilación contiene errores sintácticos.";
            invalidarDerivacionError(motivoDerivacion);
            // Se conserva la tabla de lexemas reconocidos (léxico real). Los símbolos semánticos no se muestran en esta pestaña.
            cargarErrores(synResult.getMessages());
            marcarDiagnosticos(synResult.getMessages());
            pestanasSalida.setSelectedIndex(2); // Errores
            establecerEstado("Compilaci\u00F3n fallida: se detectaron errores", ERROR);
            etiquetaAnalisis.setText("Compilaci\u00F3n fallida: " + synResult.getMessages().size() + " diagn\u00F3stico(s)");
            etiquetaAnalisis.setForeground(ERROR);
        }
    }

    /** Carga el catálogo estático de tokens declarados en Tokens.java (48 constantes). */
    private void cargarCatalogoTokens() {
        if (modeloTokens == null) {
            return;
        }
        modeloTokens.setRowCount(0);
        List<CatalogoTokensHydro.Entrada> entradas = CatalogoTokensHydro.obtenerEntradas();
        if (entradas == null || entradas.isEmpty()) {
            mostrarTokensVacios("No se pudo cargar el catálogo de tokens.");
            return;
        }
        for (CatalogoTokensHydro.Entrada e : entradas) {
            modeloTokens.addRow(new Object[]{
                e.getPrioridad(),
                textoSeguro(e.getToken()),
                textoSeguro(e.getPatron()),
                textoSeguro(e.getEjemplo()),
                textoSeguro(e.getAccion())
            });
        }
        mostrarTokens();
    }

    /**
     * Carga la tabla completa de lexemas reconocidos del código fuente.
     * Incluye todos los tokens reconocidos por el analizador léxico, en orden de aparición.
     * Los lexemas inválidos no se fabrican como tokens válidos; se reportan en la pestaña de errores.
     */
    private void cargarLexemasFuente(List<ControladorCompiladorHydro.TokenAnalizado> tokens, String motivoVacio) {
        if (modeloSimbolos == null) {
            return;
        }
        modeloSimbolos.setRowCount(0);
        if (tokens == null || tokens.isEmpty()) {
            mostrarSimbolosVacios(motivoVacio != null ? motivoVacio : "No se reconocieron lexemas en el código fuente.");
            return;
        }
        int numero = 1;
        for (ControladorCompiladorHydro.TokenAnalizado token : tokens) {
            modeloSimbolos.addRow(new Object[]{
                numero++,
                textoSeguro(token.getLexema()),
                textoSeguro(token.getTipo()),
                textoSeguro(categoriaLexica(token.getToken())),
                token.getLinea() + 1,
                token.getColumna() + 1
            });
        }
        mostrarSimbolos();
    }

    /** Devuelve la categoría léxica visible para un token reconocido. */
    private String categoriaLexica(codigo.Tokens token) {
        if (token == null) return "";
        switch (token) {
            case KW_HYDRO: case KW_ZONA: case KW_TUBERIA: case KW_NODO: case KW_SENSOR:
            case KW_VALVULA: case KW_COMPUERTA: case KW_REGLA: case KW_CUANDO: case KW_ENTONCES:
            case KW_ALERTA: case KW_INCIDENTE: case KW_ACTIVAR: case KW_DESACTIVAR:
            case KW_REPORTE: case KW_FIN:
                return "Palabra reservada";
            case TIPO_PRESION: case TIPO_CAUDAL: case TIPO_TURBIDEZ: case TIPO_GAS:
            case TIPO_ACUSTICO: case TIPO_PIEZOELECTRICO:
                return "Tipo de sensor";
            case ID:
                return "Identificador";
            case NUM_ENTERO:
                return "Literal numérico entero";
            case NUM_REAL:
                return "Literal numérico real";
            case CADENA:
                return "Literal de cadena";
            case OP_SUMA: case OP_RESTA: case OP_MULTIPLICACION: case OP_DIVISION:
                return "Operador aritmético";
            case OP_ASIGNACION:
                return "Operador de asignación";
            case OP_MAYOR: case OP_MENOR: case OP_MAYOR_IGUAL: case OP_MENOR_IGUAL:
            case OP_IGUAL: case OP_DIFERENTE:
                return "Operador relacional";
            case OP_LOGICO_Y: case OP_LOGICO_O: case OP_LOGICO_NO:
                return "Operador lógico";
            case DEL_LLAVE_ABRE: case DEL_LLAVE_CIERRA: case DEL_PARENTESIS_ABRE:
            case DEL_PARENTESIS_CIERRA: case DEL_PUNTO_COMA: case DEL_DOS_PUNTOS: case DEL_COMA:
                return "Delimitador";
            case ERROR:
                return "Error léxico";
            default:
                return token.name();
        }
    }

    /** Muestra en pantalla el resultado del análisis sintáctico. */
    private void showResultadoSintactico(ControladorCompiladorHydro.ResultadoSintactico result) {
        salidaSintaxis.setText(result.getMessage());
        if (result.isSuccess()) {
            salidaSintaxis.setForeground(SUCCESS);
        } else {
            salidaSintaxis.setForeground(ERROR);
        }
        salidaSintaxis.setCaretPosition(0);
    }

    /** Limpia las salidas visibles y opcionalmente actualiza el estado. */
    private void limpiarSalidas(boolean notify) {
        salidaSintaxis.setText("");
        salidaSintaxis.setForeground(FG_MAIN);
        limpiarMarcadoresDiagnostico();
        limpiarErrores();
        cargarCatalogoTokens();
        limpiarSimbolos("Sin lexemas: ejecute Compilar para analizar el código.");
        invalidarAst("sin análisis");
        invalidarDerivacion("Sin derivación: ejecute Compilar para analizar el código.");
        if (notify) {
            establecerEstado("Salidas limpiadas", FG_SECOND);
            etiquetaAnalisis.setText("Sin análisis");
            etiquetaAnalisis.setForeground(FG_SECOND);
        }
    }

    /** Limpia la vista del catálogo de tokens. */
    private void limpiarTokens() {
        if (modeloTokens == null) {
            return;
        }
        modeloTokens.setRowCount(0);
        mostrarTokensVacios("Catálogo de tokens no cargado.");
    }

    /** Limpia la tabla de lexemas del código fuente y muestra el motivo indicado. */
    private void limpiarSimbolos(String motivo) {
        if (modeloSimbolos == null) {
            return;
        }
        modeloSimbolos.setRowCount(0);
        mostrarSimbolosVacios(motivo != null ? motivo : "Sin lexemas: ejecute Compilar para analizar el código.");
    }

    /** Muestra el estado vacío de la tabla de tokens. */
    private void mostrarTokensVacios(String motivo) {
        if (etiquetaTokensVacia != null) {
            etiquetaTokensVacia.setText(motivo);
        }
        if (tarjetasTokens != null && panelTokens != null) {
            tarjetasTokens.show(panelTokens, "vacio");
        }
    }

    /** Muestra la tabla de tokens cuando contiene filas. */
    private void mostrarTokens() {
        if (tarjetasTokens != null && panelTokens != null) {
            tarjetasTokens.show(panelTokens, "tabla");
        }
    }

    /** Muestra el estado vacío de la tabla de lexemas. */
    private void mostrarSimbolosVacios(String motivo) {
        if (etiquetaSimbolosVacia != null) {
            etiquetaSimbolosVacia.setText(motivo);
        }
        if (tarjetasSimbolos != null && panelSimbolos != null) {
            tarjetasSimbolos.show(panelSimbolos, "vacio");
        }
    }

    /** Muestra la tabla de lexemas cuando contiene filas. */
    private void mostrarSimbolos() {
        if (tarjetasSimbolos != null && panelSimbolos != null) {
            tarjetasSimbolos.show(panelSimbolos, "tabla");
        }
    }

    /**
     * Invalida los resultados cuando el documento cambia.
     * Evita que la interfaz muestre tokens, símbolos, errores o AST de una
     * compilación anterior que ya no corresponde al código actual.
     */
    private void invalidarResultadosPorCambio() {
        if (modeloTokens == null || modeloSimbolos == null) {
            return;
        }
        // El catálogo de tokens declarados es estático: se conserva.
        // Se limpian resultados dependientes del código fuente.
        salidaSintaxis.setText("");
        salidaSintaxis.setForeground(FG_MAIN);
        limpiarMarcadoresDiagnostico();
        limpiarErrores();
        limpiarSimbolos("Sin lexemas: ejecute Compilar para analizar el código.");
        invalidarAst("sin análisis");
        invalidarDerivacion("Sin derivación: ejecute Compilar para analizar el código.");
        cargarCatalogoTokens();
        if (etiquetaAnalisis != null) {
            etiquetaAnalisis.setText("Sin análisis");
            etiquetaAnalisis.setForeground(FG_SECOND);
        }
    }

    /** Invalida el AST actual y muestra un mensaje explicativo en la pestaña AST. */
    private void invalidarAst(String reason) {
        ultimoAst = null;
        if (panelGrafoAst != null) {
            panelGrafoAst.mostrarNoDisponible(reason);
        }
    }

    /** Refresca el grafo interactivo del AST según el último resultado válido. */
    private void refrescarArbolAst() {
        if (panelGrafoAst != null) {
            panelGrafoAst.mostrarPrograma(ultimoAst);
        }
    }

    /** Invalida la vista del árbol de derivación cuando no hay compilación vigente. */
    private void invalidarDerivacion(String motivo) {
        if (panelDerivacion != null) {
            panelDerivacion.mostrarNoDisponible(motivo, false);
        }
    }

    /** Invalida la vista del árbol de derivación por error de compilación. */
    private void invalidarDerivacionError(String motivo) {
        if (panelDerivacion != null) {
            panelDerivacion.mostrarNoDisponible(motivo, true);
        }
    }

    /** Refresca el árbol de derivación real capturado desde CUP (independiente del AST). */
    private void refrescarArbolDerivacion(ArbolDerivacion derivacion) {
        if (panelDerivacion != null) {
            if (derivacion == null || !derivacion.esExitosa()) {
                panelDerivacion.mostrarNoDisponible("Derivación no disponible.", true);
            } else {
                panelDerivacion.mostrarArbol(derivacion);
            }
        }
    }

    /** Limpia la tabla de errores y muestra su estado vacío. */
    private void limpiarErrores() {
        if (modeloErrores == null) {
            return;
        }
        modeloErrores.setRowCount(0);
        mostrarErroresVacios("Sin errores: la compilación no reportó diagnósticos.");
    }

    /** Elimina marcas previas cuando el documento o la compilación cambia. */
    private void limpiarMarcadoresDiagnostico() {
        if (editor == null) {
            return;
        }
        Highlighter highlighter = editor.getHighlighter();
        for (Object marca : marcadoresDiagnostico) {
            highlighter.removeHighlight(marca);
        }
        marcadoresDiagnostico.clear();
    }

    /**
     * Subraya el lexema diagnosticado cuando línea y columna son válidas. No
     * intenta inferir posiciones ni colorear texto que el compilador no marcó.
     */
    private void marcarDiagnosticos(List<ControladorCompiladorHydro.MensajeDiagnostico> messages) {
        limpiarMarcadoresDiagnostico();
        if (messages == null || editor == null) {
            return;
        }
        for (ControladorCompiladorHydro.MensajeDiagnostico mensaje : messages) {
            if (mensaje.getLinea() < 0 || mensaje.getColumna() < 0) {
                continue;
            }
            try {
                int inicioLinea = editor.getLineStartOffset(mensaje.getLinea());
                int inicio = inicioLinea + mensaje.getColumna();
                if (inicio < 0 || inicio >= editor.getDocument().getLength()) {
                    continue;
                }
                String lexema = textoSeguro(mensaje.getLexema());
                int fin = Math.min(editor.getDocument().getLength(), inicio + Math.max(1, lexema.length()));
                Color color = "Léxico".equals(mensaje.getTipo()) ? WARNING : ERROR;
                Object marca = editor.getHighlighter().addHighlight(inicio, fin,
                        new DefaultHighlighter.DefaultHighlightPainter(new Color(color.getRed(), color.getGreen(), color.getBlue(), 72)));
                marcadoresDiagnostico.add(marca);
            } catch (Exception ignored) {
                // Una posición fuera del documento nunca debe afectar la compilación.
            }
        }
    }

    /** Carga los diagnósticos en la tabla de errores. */
    private void cargarErrores(List<ControladorCompiladorHydro.MensajeDiagnostico> messages) {
        if (modeloErrores == null) {
            return;
        }
        modeloErrores.setRowCount(0);
        if (messages == null || messages.isEmpty()) {
            mostrarErroresVacios("Sin errores: la compilación no reportó diagnósticos.");
            return;
        }
        for (ControladorCompiladorHydro.MensajeDiagnostico m : messages) {
            modeloErrores.addRow(new Object[]{
                    textoSeguro(m.getTipo()),
                    textoSeguro(m.getCodigo()),
                    m.getLinea() >= 0 ? String.valueOf(m.getLinea() + 1) : "?",
                    m.getColumna() >= 0 ? String.valueOf(m.getColumna() + 1) : "?",
                    textoSeguro(m.getMensaje()),
                    textoSeguro(m.getLexema())
            });
        }
        mostrarErrores();
    }

    /** Muestra el estado vacío de la tabla de errores. */
    private void mostrarErroresVacios(String motivo) {
        if (etiquetaErroresVacia != null) {
            etiquetaErroresVacia.setText(motivo);
        }
        if (tarjetasErrores != null && panelErrores != null) {
            tarjetasErrores.show(panelErrores, "vacio");
        }
    }

    /** Muestra la tabla de errores cuando contiene diagnósticos. */
    private void mostrarErrores() {
        if (tarjetasErrores != null && panelErrores != null) {
            tarjetasErrores.show(panelErrores, "tabla");
        }
    }

    // ---------- Explorer ----------

    private void establecerDirectorioActual(File dir) {
        if (dir != null && dir.exists() && dir.isDirectory()) {
            directorioActual = dir;
        } else if (directorioActual == null) {
            directorioActual = new File(System.getProperty("user.dir"));
        }
        String texto = (archivoActual != null ? archivoActual.getAbsolutePath() : "Sin archivo")
                + "    |    Dir: " + (directorioActual != null ? directorioActual.getAbsolutePath() : "-");
        etiquetaArchivo.setText(abreviarRuta(texto));
        etiquetaArchivo.setToolTipText(texto);
    }

    /** Abrevia rutas largas manteniendo visible el nombre del archivo o carpeta. */
    private String abreviarRuta(String ruta) {
        if (ruta == null) {
            return "";
        }
        if (ruta.length() <= 84) {
            return ruta;
        }
        return ruta.substring(0, 32) + " ... " + ruta.substring(ruta.length() - 48);
    }

    /** Reconstruye el árbol del explorador para la carpeta actual. */
    private void refrescarExplorador() {
        File dir = directorioActual != null ? directorioActual : new File(System.getProperty("user.dir"));
        DefaultMutableTreeNode root = new DefaultMutableTreeNode(dir);
        construirArbolArchivos(root, dir, 2);
        arbolExplorador.setModel(new DefaultTreeModel(root));
        // expandir raíz
        arbolExplorador.expandRow(0);
    }

    private void construirArbolArchivos(DefaultMutableTreeNode node, File dir, int depth) {
        if (dir == null || !dir.isDirectory() || depth < 0) return;
        File[] files = dir.listFiles();
        if (files == null) return;
        // directorios primero, luego archivos
        java.util.Arrays.sort(files, (a, b) -> {
            if (a.isDirectory() && !b.isDirectory()) return -1;
            if (!a.isDirectory() && b.isDirectory()) return 1;
            return a.getName().compareToIgnoreCase(b.getName());
        });
        for (File f : files) {
            String name = f.getName();
            if (name.equals(".git") || name.equals("build") || name.equals("nbproject") || name.equals("dist") || name.equals("test")) {
                // omitir carpetas internas para mantener explorador útil pero limpio
                // mostrar solo src y lib y archivos relevantes; se puede ajustar
            }
            // Mostrar solo elementos relevantes para el usuario del proyecto
            if (f.isDirectory()) {
                // mostrar directorios clave
                if (name.equals("src") || name.equals("lib") || name.equals("_backup_ast_20261206_115249") 
                        || name.startsWith("_backup_") ) {
                    // para backups/src/lib mostrar árbol
                }
                // limitar ruido: mostrar src, lib y subdirectorios de src
                if (!(name.equals("src") || name.equals("lib") || esDescendienteDeSrc(dir) || dir.equals(directorioActual))) {
                    // permitir solo dirs seleccionados en raíz
                    if (dir.equals(directorioActual) && (name.equals("src") || name.equals("lib"))) {
                        // ok
                    } else if (esDescendienteDeSrc(dir)) {
                        // ok
                    } else {
                        continue;
                    }
                }
                if (dir.equals(directorioActual) && !(name.equals("src") || name.equals("lib"))) {
                    continue;
                }
                DefaultMutableTreeNode child = new DefaultMutableTreeNode(f);
                node.add(child);
                construirArbolArchivos(child, f, depth - 1);
            } else {
                if (esArchivoRelevante(name)) {
                    node.add(new DefaultMutableTreeNode(f));
                }
            }
        }
    }

    private boolean esDescendienteDeSrc(File dir) {
        if (dir == null) return false;
        File cursor = dir;
        while (cursor != null) {
            if ("src".equals(cursor.getName())) return true;
            cursor = cursor.getParentFile();
        }
        return false;
    }

    private boolean esArchivoRelevante(String name) {
        String lower = name.toLowerCase();
        return lower.endsWith(".java") || lower.endsWith(".txt") || lower.endsWith(".form")
                || lower.endsWith(".cup") || lower.endsWith(".flex") || lower.endsWith(".md")
                || lower.endsWith(".xml") || lower.endsWith(".properties") || lower.endsWith(".mf");
    }

    /** Abre el archivo seleccionado en el explorador (si es un archivo compatible). */
    private void abrirArchivoSeleccionadoExplorador() {
        TreePath path = arbolExplorador.getSelectionPath();
        if (path == null) return;
        Object last = ((DefaultMutableTreeNode) path.getLastPathComponent()).getUserObject();
        if (!(last instanceof File)) return;
        File f = (File) last;
        if (!f.isFile()) return;
        if (!esArchivoTexto(f.getName())) {
            establecerEstado("Tipo de archivo no soportado para edición", FG_SECOND);
            return;
        }
        // Confirmar si hay cambios no guardados (simple: abrir directamente)
        try {
            String content = new String(Files.readAllBytes(f.toPath()), StandardCharsets.UTF_8);
            editor.setText(content);
            editor.setCaretPosition(0);
            editor.discardAllEdits();
            archivoActual = f;
            establecerDirectorioActual(f.getParentFile());
            limpiarSalidas(false);
            actualizarTitulo();
            refrescarExplorador();
            establecerEstado("Archivo cargado desde explorador", SUCCESS);
            etiquetaAnalisis.setText("Sin análisis");
            etiquetaAnalisis.setForeground(FG_SECOND);
        } catch (IOException ex) {
            JOptionPane.showMessageDialog(this, "No se pudo abrir el archivo:\n" + ex.getMessage(), "Explorador", JOptionPane.ERROR_MESSAGE);
            establecerEstado("Error al abrir archivo", ERROR);
        }
    }

    private boolean esArchivoTexto(String name) {
        String lower = name.toLowerCase();
        return lower.endsWith(".java") || lower.endsWith(".txt") || lower.endsWith(".cup")
                || lower.endsWith(".flex") || lower.endsWith(".md") || lower.endsWith(".xml")
                || lower.endsWith(".properties") || lower.endsWith(".mf") || lower.endsWith(".form");
    }

    // ---------- Utils ----------

    private JFileChooser crearSelectorArchivo(String title) {
        JFileChooser chooser = new JFileChooser();
        chooser.setDialogTitle(title);
        if (directorioActual != null && directorioActual.exists()) {
            chooser.setCurrentDirectory(directorioActual);
        } else {
            chooser.setCurrentDirectory(new File(System.getProperty("user.dir")));
        }
        chooser.setFileFilter(new FileNameExtensionFilter("Archivos HYDRO / texto (*.txt, *.hydro, *.java)", "txt", "hydro", "java"));
        chooser.addChoosableFileFilter(new FileNameExtensionFilter("Todos los archivos (*.*)", "*"));
        return chooser;
    }

    /** Actualiza el título de la ventana según el archivo actual. */
    private void actualizarTitulo() {
        String name = archivoActual != null ? archivoActual.getName() : "Sin título";
        setTitle("HYDRO IDE - " + name);
        establecerDirectorioActual(archivoActual != null ? archivoActual.getParentFile() : directorioActual);
    }

    private void actualizarEstadoCursor() {
        if (editor == null) return;
        try {
            int pos = editor.getCaretPosition();
            int line = editor.getLineOfOffset(pos) + 1;
            int col = pos - editor.getLineStartOffset(line - 1) + 1;
            etiquetaCursor.setText("Línea " + line + ", Columna " + col);
        } catch (Exception ex) {
            etiquetaCursor.setText("Línea -, Columna -");
        }
    }

    /** Cambia el texto y color del estado de compilación. */
    private void establecerEstado(String text, Color color) {
        etiquetaEstado.setText(text);
        etiquetaEstado.setForeground(color);
        etiquetaEstado.setToolTipText(text);
    }

    private String textoSeguro(String s) {
        return s == null ? "" : s;
    }

    /** Muestra el cuadro de diálogo "Acerca de". */
    private void mostrarAcercaDe() {
        JOptionPane.showMessageDialog(this,
                "HYDRO IDE\n\n"
                        + "Entorno de desarrollo para el compilador HYDRO.\n"
                        + "Análisis léxico, sintáctico, tabla de tokens, tabla de símbolos y AST.\n\n"
                        + "Interfaz: Swing + FlatLaf + RSyntaxTextArea\n"
                        + "Compilador: Lexer / LexerCup / CUP (Sintax) existentes.",
                "Acerca de HYDRO IDE",
                JOptionPane.INFORMATION_MESSAGE);
    }

    public static void main(String[] args) {
        try {
            FlatDarkLaf.setup();
            UIManager.put("defaultFont", new Font("Segoe UI", Font.PLAIN, 13));

            UIManager.put("Component.arc", 8);
            UIManager.put("Button.arc", 6);
            UIManager.put("TextComponent.arc", 6);
            UIManager.put("Component.borderColor", BORDER);
            UIManager.put("Component.focusColor", ACCENT);
            UIManager.put("Component.focusedBorderColor", ACCENT);

            UIManager.put("ScrollBar.showButtons", false);
            UIManager.put("ScrollBar.width", 12);
            UIManager.put("ScrollBar.thumb", BORDER_STRONG);
            UIManager.put("ScrollBar.track", BG_PANEL);

            UIManager.put("TabbedPane.background", BG_PANEL);
            UIManager.put("TabbedPane.foreground", FG_SECOND);
            UIManager.put("TabbedPane.selectedBackground", BG_PANEL);
            UIManager.put("TabbedPane.selectedForeground", FG_PRIMARY);
            UIManager.put("TabbedPane.hoverColor", BG_HEADER);
            UIManager.put("TabbedPane.underlineColor", ACCENT);
            UIManager.put("TabbedPane.focus", ACCENT);
            UIManager.put("TabbedPane.tabHeight", 34);
            UIManager.put("TabbedPane.showTabSeparators", true);
            UIManager.put("TabbedPane.tabSelectionHeight", 2);

            UIManager.put("Table.background", BG_PANEL);
            UIManager.put("Table.foreground", FG_PRIMARY);
            UIManager.put("Table.selectionBackground", SELECTION);
            UIManager.put("Table.selectionForeground", Color.WHITE);
            UIManager.put("Table.gridColor", GRID);
            UIManager.put("TableHeader.background", BG_HEADER);
            UIManager.put("TableHeader.foreground", FG_PRIMARY);
            UIManager.put("TableHeader.separatorColor", BORDER_STRONG);

            UIManager.put("MenuBar.background", new Color(0x1A1D23));
            UIManager.put("MenuBar.foreground", FG_PRIMARY);
            UIManager.put("Menu.foreground", FG_PRIMARY);
            UIManager.put("MenuItem.foreground", FG_PRIMARY);
            UIManager.put("PopupMenu.background", BG_PANEL);
            UIManager.put("PopupMenu.foreground", FG_PRIMARY);

            UIManager.put("ToolBar.background", BG_PANEL);
            UIManager.put("ToolBar.foreground", FG_PRIMARY);
            UIManager.put("Separator.foreground", BORDER);
            UIManager.put("SplitPane.background", BG_APP);
            UIManager.put("SplitPaneDivider.draggingColor", ACCENT);

            UIManager.put("Tree.background", BG_PANEL);
            UIManager.put("Tree.foreground", FG_PRIMARY);
            UIManager.put("Tree.selectionBackground", SELECTION);
            UIManager.put("Tree.selectionForeground", Color.WHITE);
            UIManager.put("Tree.rowHeight", 24);

            UIManager.put("ToolTip.background", BG_HEADER);
            UIManager.put("ToolTip.foreground", FG_PRIMARY);
        } catch (Exception ex) {
            // alternativa: usar la apariencia del sistema si FlatLaf no está disponible
            try {
                UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName());
            } catch (Exception ignored) {
            }
        }

        EventQueue.invokeLater(() -> {
            VentanaPrincipalHydro frame = new VentanaPrincipalHydro();
            frame.setVisible(true);
        });
    }
}

