package codigo.ide;

import codigo.ErrorHYDRO;
import codigo.ast.Programa;
import com.formdev.flatlaf.FlatDarkLaf;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.EventQueue;
import java.awt.Font;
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
import javax.swing.UIManager;
import javax.swing.event.CaretEvent;
import javax.swing.event.CaretListener;
import javax.swing.filechooser.FileNameExtensionFilter;
import javax.swing.table.DefaultTableModel;
import javax.swing.tree.DefaultMutableTreeNode;
import javax.swing.tree.DefaultTreeModel;
import javax.swing.tree.TreePath;
import org.fife.ui.rsyntaxtextarea.AbstractTokenMakerFactory;
import org.fife.ui.rsyntaxtextarea.TokenMakerFactory;
import org.fife.ui.rtextarea.RTextScrollPane;

public class VentanaPrincipalHydro extends JFrame {

    private static final Color BG_MAIN = new Color(0x1E1F22);
    private static final Color BG_PANEL = new Color(0x2B2D30);
    private static final Color BG_EDITOR = new Color(0x1E1E1E);
    private static final Color BORDER = new Color(0x3C3F41);
    private static final Color FG_MAIN = new Color(0xD6D6D6);
    private static final Color FG_SECOND = new Color(0x9AA0A6);
    private static final Color ACCENT = new Color(0x2AAED8);
    private static final Color SUCCESS = new Color(0x4CAF7D);
    private static final Color ERROR = new Color(0xE06C75);

    private final ControladorCompiladorHydro controlador = new ControladorCompiladorHydro();
    private final ConstructorArbolAst constructorArbolAst = new ConstructorArbolAst();

    private org.fife.ui.rsyntaxtextarea.RSyntaxTextArea editor;
    private JTextArea salidaLexica;
    private JTextArea salidaSintaxis;
    private JTable tablaErrores;
    private DefaultTableModel modeloErrores;
    private JTree arbolAst;
    private JTree arbolExplorador;
    private JTabbedPane pestanasSalida;

    private JLabel etiquetaEstado;
    private JLabel etiquetaArchivo;
    private JLabel etiquetaCursor;
    private JLabel etiquetaAnalisis;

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
        setSize(1366, 768);
        setMinimumSize(new Dimension(1100, 700));
        setLocationRelativeTo(null);
        establecerDirectorioActual(new File(System.getProperty("user.dir")));
        refrescarExplorador();
        actualizarTitulo();
        actualizarEstadoCursor();
        limpiarSalidas(false);
        establecerEstado("Listo", FG_SECOND);
    }

    /** Construye y organiza todos los componentes de la interfaz. */
    private void inicializarInterfaz() {
        JPanel root = new JPanel(new BorderLayout());
        root.setBackground(BG_MAIN);
        setContentPane(root);

        setJMenuBar(crearBarraMenus());
        root.add(crearBarraHerramientas(), BorderLayout.NORTH);

        JSplitPane mainSplit = new JSplitPane(JSplitPane.HORIZONTAL_SPLIT);
        mainSplit.setBorder(BorderFactory.createEmptyBorder());
        mainSplit.setDividerSize(6);
        mainSplit.setDividerLocation(280);
        mainSplit.setLeftComponent(crearPanelExplorador());
        mainSplit.setRightComponent(crearDivisionEditorSalida());
        root.add(mainSplit, BorderLayout.CENTER);

        root.add(crearBarraEstado(), BorderLayout.SOUTH);
    }

    /** Crea y configura la barra de menús. */
    private JMenuBar crearBarraMenus() {
        JMenuBar bar = new JMenuBar();

        JMenu fileMenu = new JMenu("Archivo");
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
        viewMenu.add(menuItem("Ir a pestaña Léxico", null, e -> pestanasSalida.setSelectedIndex(0)));
        viewMenu.add(menuItem("Ir a pestaña Sintaxis", null, e -> pestanasSalida.setSelectedIndex(1)));
        viewMenu.add(menuItem("Ir a pestaña Errores", null, e -> pestanasSalida.setSelectedIndex(2)));
        viewMenu.add(menuItem("Ir a pestaña AST", null, e -> pestanasSalida.setSelectedIndex(3)));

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
        toolBar.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(0, 0, 1, 0, BORDER),
                BorderFactory.createEmptyBorder(4, 6, 4, 6)));

        toolBar.add(crearBotonHerramienta("Abrir", "Abrir archivo fuente", e -> abrirArchivo()));
        toolBar.add(crearBotonHerramienta("Guardar", "Guardar archivo", e -> guardarArchivo(false)));
        toolBar.addSeparator();
        toolBar.add(crearBotonHerramienta("Compilar", "Compilar (análisis léxico y sintáctico)", e -> ejecutarCompilacion()));
        toolBar.addSeparator();
        toolBar.add(crearBotonHerramienta("Limpiar", "Limpiar paneles de salida", e -> limpiarSalidas(true)));
        toolBar.add(crearBotonHerramienta("Explorador", "Refrescar explorador", e -> refrescarExplorador()));

        return toolBar;
    }

    private javax.swing.JButton crearBotonHerramienta(String text, String tooltip, java.awt.event.ActionListener action) {
        javax.swing.JButton b = new javax.swing.JButton(text);
        b.setToolTipText(tooltip);
        b.setFocusable(false);
        b.addActionListener(action);
        return b;
    }

    /** Crea la divisi?n principal entre editor y panel de salidas. */
    private JSplitPane crearDivisionEditorSalida() {
        JSplitPane split = new JSplitPane(JSplitPane.VERTICAL_SPLIT);
        split.setBorder(BorderFactory.createEmptyBorder());
        split.setDividerSize(6);
        split.setResizeWeight(0.72);
        split.setTopComponent(crearPanelEditor());
        split.setBottomComponent(crearPestanasSalida());
        split.setDividerLocation(480);
        return split;
    }

    /** Crea el panel del explorador de archivos. */
    private JPanel crearPanelExplorador() {
        JPanel panel = new JPanel(new BorderLayout());
        panel.setBackground(BG_PANEL);
        panel.setBorder(BorderFactory.createMatteBorder(0, 0, 0, 1, BORDER));

        JLabel title = new JLabel("  Explorador de proyecto");
        title.setFont(title.getFont().deriveFont(Font.BOLD, 12f));
        title.setForeground(FG_MAIN);
        title.setPreferredSize(new Dimension(100, 28));
        title.setBorder(BorderFactory.createMatteBorder(0, 0, 1, 0, BORDER));
        panel.add(title, BorderLayout.NORTH);

        arbolExplorador = new JTree(new DefaultTreeModel(new DefaultMutableTreeNode("(sin directorio)")));
        arbolExplorador.setRootVisible(true);
        arbolExplorador.setShowsRootHandles(true);
        arbolExplorador.setBackground(BG_PANEL);
        arbolExplorador.setForeground(FG_MAIN);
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

    /** Crea el editor de código con resaltado HYDRO y números de línea. */
    private JPanel crearPanelEditor() {
        JPanel panel = new JPanel(new BorderLayout());
        panel.setBackground(BG_MAIN);

        JLabel title = new JLabel("  Editor HYDRO");
        title.setFont(title.getFont().deriveFont(Font.BOLD, 12f));
        title.setForeground(FG_MAIN);
        title.setPreferredSize(new Dimension(100, 28));
        title.setBorder(BorderFactory.createMatteBorder(0, 0, 1, 0, BORDER));
        panel.add(title, BorderLayout.NORTH);

        editor = new org.fife.ui.rsyntaxtextarea.RSyntaxTextArea(20, 60);
        configurarEditor();

        RTextScrollPane sp = new RTextScrollPane(editor);
        sp.setFoldIndicatorEnabled(false);
        sp.setLineNumbersEnabled(true);
        sp.setBorder(BorderFactory.createEmptyBorder());
        sp.getGutter().setBackground(new Color(0x2B2D30));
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
        editor.setCurrentLineHighlightColor(new Color(0x2A2D2E));
        editor.setBackground(BG_EDITOR);
        editor.setForeground(FG_MAIN);
        editor.setCaretColor(Color.WHITE);
        editor.setSelectionColor(new Color(0x214283));
        editor.setSelectedTextColor(Color.WHITE);
        editor.setTabSize(4);
        editor.setTabsEmulated(true);
        editor.setMargin(new java.awt.Insets(5, 5, 5, 5));
        editor.setFont(new Font("Consolas", Font.PLAIN, 14));
        editor.setBracketMatchingEnabled(true);
        editor.setPaintTabLines(false);
        editor.setAutoIndentEnabled(true);

        editor.addCaretListener(new CaretListener() {
            @Override
            public void caretUpdate(CaretEvent e) {
                actualizarEstadoCursor();
            }
        });
    }

    /** Crea las pestañas de salida (léxico, sintaxis, errores y AST). */
    private JTabbedPane crearPestanasSalida() {
        pestanasSalida = new JTabbedPane();
        pestanasSalida.setBorder(BorderFactory.createMatteBorder(1, 0, 0, 0, BORDER));

        salidaLexica = crearAreaSalida();
        salidaSintaxis = crearAreaSalida();

        modeloErrores = new DefaultTableModel(new Object[]{"Tipo", "Código", "Línea", "Columna", "Mensaje", "Lexema"}, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };
        tablaErrores = new JTable(modeloErrores);
        tablaErrores.setFillsViewportHeight(true);
        tablaErrores.setRowHeight(24);
        tablaErrores.setBackground(BG_PANEL);
        tablaErrores.setForeground(FG_MAIN);
        tablaErrores.setGridColor(BORDER);
        tablaErrores.setSelectionBackground(new Color(0x214283));
        tablaErrores.setSelectionForeground(Color.WHITE);
        tablaErrores.getTableHeader().setReorderingAllowed(false);
        tablaErrores.setAutoResizeMode(JTable.AUTO_RESIZE_LAST_COLUMN);
        tablaErrores.getColumnModel().getColumn(0).setPreferredWidth(80);
        tablaErrores.getColumnModel().getColumn(1).setPreferredWidth(90);
        tablaErrores.getColumnModel().getColumn(2).setPreferredWidth(70);
        tablaErrores.getColumnModel().getColumn(3).setPreferredWidth(70);
        tablaErrores.getColumnModel().getColumn(4).setPreferredWidth(520);
        tablaErrores.getColumnModel().getColumn(5).setPreferredWidth(120);

        arbolAst = new JTree(new DefaultTreeModel(constructorArbolAst.construirNoDisponible("sin análisis")));
        arbolAst.setBackground(BG_PANEL);
        arbolAst.setForeground(FG_MAIN);
        arbolAst.setRootVisible(true);
        arbolAst.setShowsRootHandles(true);

        pestanasSalida.addTab("Léxico", envolverConDesplazamiento(salidaLexica));
        pestanasSalida.addTab("Sintaxis", envolverConDesplazamiento(salidaSintaxis));
        pestanasSalida.addTab("Errores", envolverConDesplazamiento(tablaErrores));
        pestanasSalida.addTab("AST", envolverConDesplazamiento(arbolAst));

        return pestanasSalida;
    }

    /** Crea un ?rea de texto de salida en modo solo lectura. */
    private JTextArea crearAreaSalida() {
        JTextArea area = new JTextArea();
        area.setEditable(false);
        area.setLineWrap(false);
        area.setBackground(new Color(0x1B1D20));
        area.setForeground(FG_MAIN);
        area.setCaretColor(Color.WHITE);
        area.setFont(new Font("Consolas", Font.PLAIN, 13));
        area.setBorder(BorderFactory.createEmptyBorder(6, 6, 6, 6));
        return area;
    }

    private JScrollPane envolverConDesplazamiento(java.awt.Component c) {
        JScrollPane sp = new JScrollPane(c);
        sp.setBorder(BorderFactory.createEmptyBorder());
        sp.getViewport().setBackground(BG_PANEL);
        return sp;
    }

    /** Crea la barra de estado inferior. */
    private JPanel crearBarraEstado() {
        JPanel bar = new JPanel(new BorderLayout());
        bar.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(1, 0, 0, 0, BORDER),
                BorderFactory.createEmptyBorder(4, 8, 4, 8)));
        bar.setBackground(BG_PANEL);

        etiquetaEstado = new JLabel("Listo");
        etiquetaEstado.setForeground(FG_SECOND);

        etiquetaArchivo = new JLabel("Sin archivo", SwingConstants.CENTER);
        etiquetaArchivo.setForeground(FG_SECOND);

        JPanel right = new JPanel(new java.awt.FlowLayout(java.awt.FlowLayout.RIGHT, 14, 0));
        right.setOpaque(false);
        etiquetaCursor = new JLabel("Línea 1, Columna 1");
        etiquetaCursor.setForeground(FG_SECOND);
        etiquetaAnalisis = new JLabel("Sin análisis");
        etiquetaAnalisis.setForeground(FG_SECOND);
        right.add(etiquetaCursor);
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
        establecerEstado("Compilando...", ACCENT);

        // 1) Análisis léxico (siempre primero)
        ControladorCompiladorHydro.ResultadoLexico lexResult = controlador.analizarLexico(source);
        showResultadoLexico(lexResult);

        if (lexResult.hasErrors()) {
            // Errores léxicos: mostrar errores, no ejecutar sintaxis, invalidar AST
            salidaSintaxis.setText("Errores lexicos detectados; analisis sintactico no ejecutado.\n"
                    + ControladorCompiladorHydro.construirTextoErroresLexicos(lexResult.getErrors()));
            salidaSintaxis.setForeground(ERROR);
            cargarErrores(lexResult.getMessages());
            invalidarAst("análisis sintáctico no ejecutado por errores léxicos.");
            pestanasSalida.setSelectedIndex(2); // Errores
            establecerEstado("Compilación fallida: errores léxicos", ERROR);
            etiquetaAnalisis.setText("Compilación fallida: " + lexResult.getErrors().size() + " error(es) léxico(s)");
            etiquetaAnalisis.setForeground(ERROR);
            return;
        }

        // 2) Análisis sintáctico (solo si léxico fue correcto)
        ControladorCompiladorHydro.ResultadoSintactico synResult = controlador.analizarSintactico(source, lexResult);
        showResultadoSintactico(synResult);

        if (synResult.isSuccess()) {
            ultimoAst = synResult.getAst();
            refrescarArbolAst();
            limpiarErrores();
            pestanasSalida.setSelectedIndex(3); // AST
            establecerEstado("Compilación correcta", SUCCESS);
            etiquetaAnalisis.setText("Compilación correcta | AST generado");
            etiquetaAnalisis.setForeground(SUCCESS);
        } else {
            invalidarAst("error sintáctico; el AST no es válido.");
            cargarErrores(synResult.getMessages());
            pestanasSalida.setSelectedIndex(2); // Errores
            establecerEstado("Compilación fallida: error sintáctico", ERROR);
            etiquetaAnalisis.setText("Compilación fallida: error sintáctico");
            etiquetaAnalisis.setForeground(ERROR);
        }
    }

    /** Muestra en pantalla el resultado del análisis léxico. */
    private void showResultadoLexico(ControladorCompiladorHydro.ResultadoLexico result) {
        salidaLexica.setText(result.getOutputText());
        salidaLexica.setForeground(result.hasErrors() ? ERROR : FG_MAIN);
        salidaLexica.setCaretPosition(0);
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
        salidaLexica.setText("");
        salidaLexica.setForeground(FG_MAIN);
        salidaSintaxis.setText("");
        salidaSintaxis.setForeground(FG_MAIN);
        limpiarErrores();
        invalidarAst("sin análisis");
        if (notify) {
            establecerEstado("Salidas limpiadas", FG_SECOND);
            etiquetaAnalisis.setText("Sin análisis");
            etiquetaAnalisis.setForeground(FG_SECOND);
        }
    }

    /** Invalida el AST actual y muestra un mensaje explicativo en la pestaña AST. */
    private void invalidarAst(String reason) {
        ultimoAst = null;
        DefaultMutableTreeNode root = constructorArbolAst.construirNoDisponible(reason);
        arbolAst.setModel(new DefaultTreeModel(root));
    }

    /** Refresca el árbol AST según el Último resultado válido. */
    private void refrescarArbolAst() {
        DefaultMutableTreeNode root = constructorArbolAst.construir(ultimoAst);
        arbolAst.setModel(new DefaultTreeModel(root));
        expandirTodoArbol(arbolAst);
    }

    /** Expande todos los nodos de un árbol Swing. */
    private void expandirTodoArbol(JTree tree) {
        for (int i = 0; i < tree.getRowCount(); i++) {
            tree.expandRow(i);
        }
        // expandir nuevamente por si crecen filas
        int rows = tree.getRowCount();
        int i = 0;
        while (i < rows) {
            tree.expandRow(i);
            i++;
            rows = tree.getRowCount();
        }
    }

    /** Limpia la tabla de errores. */
    private void limpiarErrores() {
        modeloErrores.setRowCount(0);
    }

    /** Carga los diagnósticos en la tabla de errores. */
    private void cargarErrores(List<ControladorCompiladorHydro.MensajeDiagnostico> messages) {
        limpiarErrores();
        if (messages == null) return;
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
    }

    // ---------- Explorer ----------

    private void establecerDirectorioActual(File dir) {
        if (dir != null && dir.exists() && dir.isDirectory()) {
            directorioActual = dir;
        } else if (directorioActual == null) {
            directorioActual = new File(System.getProperty("user.dir"));
        }
        etiquetaArchivo.setText((archivoActual != null ? archivoActual.getAbsolutePath() : "Sin archivo")
                + "    |    Dir: " + (directorioActual != null ? directorioActual.getAbsolutePath() : "-"));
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
    }

    private String textoSeguro(String s) {
        return s == null ? "" : s;
    }

    /** Muestra el cuadro de diálogo "Acerca de". */
    private void mostrarAcercaDe() {
        JOptionPane.showMessageDialog(this,
                "HYDRO IDE\n\n"
                        + "Entorno de desarrollo para el compilador HYDRO.\n"
                        + "Análisis léxico, sintáctico y visualización de AST.\n\n"
                        + "Interfaz: Swing + FlatLaf + RSyntaxTextArea\n"
                        + "Compilador: Lexer / LexerCup / CUP (Sintax) existentes.",
                "Acerca de HYDRO IDE",
                JOptionPane.INFORMATION_MESSAGE);
    }

    public static void main(String[] args) {
        try {
            FlatDarkLaf.setup();
            UIManager.put("Component.arc", 8);
            UIManager.put("Button.arc", 8);
            UIManager.put("TextComponent.arc", 6);
            UIManager.put("ScrollBar.showButtons", false);
            UIManager.put("TabbedPane.selectedBackground", BG_PANEL);
            UIManager.put("TableHeader.background", new Color(0x2B2D30));
            UIManager.put("TableHeader.foreground", new Color(0xD6D6D6));
            UIManager.put("defaultFont", new Font("Segoe UI", Font.PLAIN, 13));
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

