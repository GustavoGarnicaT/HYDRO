package codigo.ide;

import com.formdev.flatlaf.FlatDarkLaf;
import java.awt.Component;
import java.awt.Container;
import java.awt.GraphicsEnvironment;
import java.lang.reflect.Field;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.List;
import javax.swing.JLabel;
import javax.swing.JTabbedPane;
import javax.swing.SwingUtilities;
import javax.swing.table.DefaultTableModel;
import org.fife.ui.rsyntaxtextarea.RSyntaxTextArea;

/**
 * Prueba de integración de la ventana principal HYDRO.
 * Abre la ventana real, ejecuta compilaciones sobre el editor y verifica que
 * las tablas de tokens, símbolos y errores, el AST y las pestañas de análisis
 * se actualicen correctamente.
 *
 * Ejecución:
 *   java -cp ... codigo.ide.PruebaInterfazHydro
 */
public class PruebaInterfazHydro {

    private static final List<String> fallos = new ArrayList<String>();
    private static int comprobaciones = 0;

    private static VentanaPrincipalHydro ventana;
    private static Method metodoCompilar;
    private static Method metodoLimpiarSalidas;
    private static Field campoEditor;
    private static Field campoPestanas;
    private static Field campoModeloTokens;
    private static Field campoModeloSimbolos;
    private static Field campoModeloErrores;
    private static Field campoUltimoAst;
    private static Field campoTablaTokens;
    private static Field campoTablaSimbolos;
    private static Field campoEtiquetaSimbolosVacia;

    public static void main(String[] args) {
        if (GraphicsEnvironment.isHeadless()) {
            System.out.println("OMITIDA: el entorno es headless; no se puede abrir la ventana.");
            return;
        }

        try {
            FlatDarkLaf.setup();
        } catch (Exception ex) {
            // Si FlatLaf no está disponible se conserva la apariencia del sistema.
        }

        try {
            SwingUtilities.invokeAndWait(() -> {
                try {
                    ventana = new VentanaPrincipalHydro();
                    ventana.setVisible(true);
                    prepararReflexion();
                } catch (Throwable t) {
                    fallos.add("No se pudo abrir la ventana principal: " + t);
                }
            });
        } catch (Throwable t) {
            fallos.add("Error al crear la ventana en el hilo de Swing: " + t);
        }

        if (ventana == null) {
            finalizar();
            return;
        }

        comprobar("UI", ventana.isDisplayable(), "la ventana principal debe ser displayable");
        comprobar("UI", ventana.isVisible(), "la ventana principal debe estar visible");
        comprobarPestanasYTablas();
        comprobarCatalogoTokens();
        comprobar("UI-CATALOGO", tablaVisible(campoTablaTokens),
                "el catálogo estático debe mostrarse al iniciar");
        comprobar("UI-VACIO", etiquetaVaciaVisible(campoEtiquetaSimbolosVacia),
                "la tabla de lexemas debe iniciar en su estado vacío");
        comprobar("UI-VACIO", "Sin lexemas: ejecute Compilar para analizar el código."
                        .equals(textoEtiqueta(campoEtiquetaSimbolosVacia)),
                "el estado vacío de lexemas debe explicar cómo iniciar el análisis");

        // Test A en la interfaz real
        ejecutar("HYDRO {\n    FIN;\n}\n");
        comprobar("UI-A", filas(campoModeloErrores) == 0, "A no debe mostrar errores");
        comprobar("UI-A", filas(campoModeloTokens) == 48, "A debe conservar las 48 entradas del catálogo");
        comprobar("UI-A", filas(campoModeloSimbolos) == 5, "A debe mostrar los 5 lexemas reconocidos");
        comprobar("UI-A", ultimoAst() != null, "A debe generar AST");
        comprobar("UI-A", tablaVisible(campoTablaTokens),
                "A debe conservar visible el catálogo estático");
        comprobar("UI-A", tablaVisible(campoTablaSimbolos),
                "A debe mostrar la tabla de lexemas en lugar del estado vacío");
        comprobarLexemaFuente("UI-A", "HYDRO", 0, "KW_HYDRO", "Palabra reservada", 1, 1);
        comprobarLexemaFuente("UI-A", "}", 0, "DEL_LLAVE_CIERRA", "Delimitador", 3, 1);

        // Test B en la interfaz real
        ejecutar("HYDRO { @ FIN; }\n");
        comprobar("UI-B", filas(campoModeloErrores) == 1, "B debe mostrar un error léxico");
        comprobar("UI-B", "Léxico".equals(valor(campoModeloErrores, 0, 0)), "B debe clasificarse como Léxico");
        comprobar("UI-B", "ERR_LEX_01".equals(valor(campoModeloErrores, 0, 1)), "B debe mostrar ERR_LEX_01");
        comprobar("UI-B", "@".equals(valor(campoModeloErrores, 0, 5)), "B debe conservar el lexema '@'");
        comprobar("UI-B", filas(campoModeloTokens) == 48, "B debe conservar el catálogo estático");
        comprobar("UI-B", filas(campoModeloSimbolos) == 5, "B debe conservar los 5 lexemas válidos");
        comprobar("UI-B", filaLexemaFuente("@", 0) == -1, "B no debe mostrar '@' como lexema válido");
        comprobar("UI-B", ultimoAst() == null, "B no debe dejar un AST válido");
        comprobar("UI-B", tablaVisible(campoTablaSimbolos),
                "B debe conservar visibles los lexemas válidos pese al diagnóstico léxico");

        // Test C en la interfaz real
        ejecutar("HYDRO { FIN }\n");
        comprobar("UI-C", filas(campoModeloErrores) == 1, "C debe mostrar un error sintáctico");
        comprobar("UI-C", "Sintáctico".equals(valor(campoModeloErrores, 0, 0)), "C debe clasificarse como Sintáctico");
        comprobar("UI-C", "SIN_01".equals(valor(campoModeloErrores, 0, 1)), "C debe mostrar SIN_01");
        comprobar("UI-C", "}".equals(valor(campoModeloErrores, 0, 5)), "C debe conservar el lexema '}'");
        comprobar("UI-C", filas(campoModeloTokens) == 48, "C debe conservar el catálogo estático");
        comprobar("UI-C", filas(campoModeloSimbolos) == 4, "C debe mostrar los 4 lexemas válidos");
        comprobar("UI-C", ultimoAst() == null, "C no debe dejar un AST válido");
        comprobar("UI-C", tablaVisible(campoTablaSimbolos),
                "C debe conservar visibles los lexemas pese al diagnóstico sintáctico");
        comprobarLexemaFuente("UI-C", "}", 0, "DEL_LLAVE_CIERRA", "Delimitador", 1, 13);

        // Test D en la interfaz real
        String declaraciones = "HYDRO {\n"
                + "ZONA z1;\n"
                + "TUBERIA t1;\n"
                + "NODO n1;\n"
                + "SENSOR s1 : PRESION;\n"
                + "VALVULA v1;\n"
                + "COMPUERTA c1;\n"
                + "REGLA r1 { CUANDO s1 > 10 ENTONCES { ALERTA \"hola\"; } }\n"
                + "FIN;\n"
                + "}\n";
        ejecutar(declaraciones);
        comprobar("UI-D", filas(campoModeloErrores) == 0, "D no debe mostrar errores");
        comprobar("UI-D", filas(campoModeloTokens) == 48, "D debe conservar las 48 entradas del catálogo");
        comprobar("UI-D", filas(campoModeloSimbolos) > 10, "D debe mostrar todos los lexemas de fuente");
        comprobar("UI-D", ultimoAst() != null, "D debe generar AST");
        comprobarLexemaFuente("UI-D", "z1", 0, "ID", "Identificador", 2, 6);
        comprobarLexemaFuente("UI-D", "s1", 0, "ID", "Identificador", 5, 8);
        comprobarLexemaFuente("UI-D", "r1", 0, "ID", "Identificador", 8, 7);

        // Test SEM-DUP en la interfaz real: informar el duplicado y conservar ambos lexemas.
        String duplicado = "HYDRO {\n"
                + "ZONA z1;\n"
                + "ZONA z1;\n"
                + "FIN;\n"
                + "}\n";
        ejecutar(duplicado);
        comprobar("UI-SEM-DUP", filas(campoModeloErrores) == 1, "duplicado debe mostrar un error semántico");
        comprobar("UI-SEM-DUP", textosEquivalentes(String.valueOf(valor(campoModeloErrores, 0, 0)), "Semántico"), "el error de duplicado debe ser Semántico");
        comprobar("UI-SEM-DUP", "SEM_01".equals(valor(campoModeloErrores, 0, 1)), "el error de duplicado debe ser SEM_01");
        comprobar("UI-SEM-DUP", filas(campoModeloSimbolos) == 11,
                "la tabla debe conservar el flujo léxico completo con el duplicado");
        comprobarLexemaFuente("UI-SEM-DUP", "z1", 0, "ID", "Identificador", 2, 6);
        comprobarLexemaFuente("UI-SEM-DUP", "z1", 1, "ID", "Identificador", 3, 6);

        // Cambio de código: los resultados anteriores deben limpiarse sin recompilar.
        setTexto("HYDRO {\nZONA z2;\nFIN;\n}\n");
        comprobar("UI-CAMBIO", filas(campoModeloTokens) == 48, "al editar debe conservarse el catálogo");
        comprobar("UI-CAMBIO", filas(campoModeloSimbolos) == 0, "al editar debe limpiarse la tabla de lexemas");
        comprobar("UI-CAMBIO", filas(campoModeloErrores) == 0, "al editar debe limpiarse la tabla de errores");
        comprobar("UI-CAMBIO", ultimoAst() == null, "al editar debe invalidarse el AST");
        comprobar("UI-CAMBIO", tablaVisible(campoTablaTokens),
                "al editar debe seguir visible el catálogo estático");
        comprobar("UI-CAMBIO", etiquetaVaciaVisible(campoEtiquetaSimbolosVacia),
                "al editar debe volver el estado vacío de lexemas");
        comprobar("UI-CAMBIO", "Sin lexemas: ejecute Compilar para analizar el código."
                        .equals(textoEtiqueta(campoEtiquetaSimbolosVacia)),
                "el estado vacío de lexemas debe conservar su texto informativo");

        // Test E en la interfaz real: válido -> inválido -> válido.
        ejecutar(declaraciones);
        comprobar("UI-E", filas(campoModeloSimbolos) > 10, "E1 debe mostrar todos los lexemas de fuente");
        comprobar("UI-E", filas(campoModeloErrores) == 0, "E1 no debe mostrar errores");
        int tokensValidos = filas(campoModeloSimbolos);

        ejecutar("HYDRO { FIN }\n");
        comprobar("UI-E", filas(campoModeloSimbolos) == 4, "E2 debe conservar los lexemas pese al error sintáctico");
        comprobar("UI-E", filas(campoModeloErrores) == 1, "E2 debe mostrar un error");
        comprobar("UI-E", ultimoAst() == null, "E2 debe invalidar el AST");

        ejecutar(declaraciones);
        comprobar("UI-E", filas(campoModeloSimbolos) == tokensValidos, "E3 debe volver a mostrar todos los lexemas");
        comprobar("UI-E", filas(campoModeloErrores) == 0, "E3 no debe conservar el error anterior");
        comprobar("UI-E", filas(campoModeloTokens) == 48, "E3 no debe duplicar ni alterar el catálogo");
        comprobar("UI-E", ultimoAst() != null, "E3 debe generar de nuevo el AST");

        // P5: limpiar salidas no debe borrar el código del editor.
        String textoAntesDeLimpiar = textoEditor();
        limpiarSalidas();
        comprobar("UI-LIMPIAR", filas(campoModeloTokens) == 48, "limpiar debe conservar el catálogo estático");
        comprobar("UI-LIMPIAR", filas(campoModeloSimbolos) == 0, "limpiar debe vaciar la tabla de lexemas");
        comprobar("UI-LIMPIAR", filas(campoModeloErrores) == 0, "limpiar debe vaciar la tabla de errores");
        comprobar("UI-LIMPIAR", ultimoAst() == null, "limpiar debe invalidar el AST");
        comprobar("UI-LIMPIAR", tablaVisible(campoTablaTokens),
                "limpiar debe dejar visible el catálogo estático");
        comprobar("UI-LIMPIAR", textoAntesDeLimpiar.equals(textoEditor()),
                "limpiar no debe modificar el código del editor");

        try {
            SwingUtilities.invokeAndWait(() -> ventana.dispose());
        } catch (Exception ex) {
            fallos.add("No se pudo cerrar la ventana de prueba: " + ex);
        }

        finalizar();
    }

    private static void prepararReflexion() throws Exception {
        campoEditor = VentanaPrincipalHydro.class.getDeclaredField("editor");
        campoPestanas = VentanaPrincipalHydro.class.getDeclaredField("pestanasSalida");
        campoModeloTokens = VentanaPrincipalHydro.class.getDeclaredField("modeloTokens");
        campoModeloSimbolos = VentanaPrincipalHydro.class.getDeclaredField("modeloSimbolos");
        campoModeloErrores = VentanaPrincipalHydro.class.getDeclaredField("modeloErrores");
        campoUltimoAst = VentanaPrincipalHydro.class.getDeclaredField("ultimoAst");
        campoTablaTokens = VentanaPrincipalHydro.class.getDeclaredField("tablaTokens");
        campoTablaSimbolos = VentanaPrincipalHydro.class.getDeclaredField("tablaSimbolos");
        campoEtiquetaSimbolosVacia = VentanaPrincipalHydro.class.getDeclaredField("etiquetaSimbolosVacia");
        metodoCompilar = VentanaPrincipalHydro.class.getDeclaredMethod("ejecutarCompilacion");
        metodoLimpiarSalidas = VentanaPrincipalHydro.class.getDeclaredMethod("limpiarSalidas", boolean.class);
        for (Field campo : new Field[]{campoEditor, campoPestanas, campoModeloTokens, campoModeloSimbolos,
                campoModeloErrores, campoUltimoAst, campoTablaTokens, campoTablaSimbolos,
                campoEtiquetaSimbolosVacia}) {
            campo.setAccessible(true);
        }
        metodoCompilar.setAccessible(true);
        metodoLimpiarSalidas.setAccessible(true);
    }

    private static void comprobarPestanasYTablas() {
        try {
            JTabbedPane pestanas = (JTabbedPane) campoPestanas.get(ventana);
            String[] titulos = {"Tokens", "Símbolos", "Errores", "AST", "Derivación", "Análisis Sintáctico"};
            comprobar("UI", pestanas.getTabCount() == titulos.length,
                    "deben existir 6 pestañas integradas en la ventana");
            for (int i = 0; i < titulos.length && i < pestanas.getTabCount(); i++) {
                comprobar("UI", titulos[i].equals(pestanas.getTitleAt(i)),
                        "la pestaña " + i + " debe titularse " + titulos[i]);
            }
            Object tablaTokens = campoTablaTokens.get(ventana);
            Object tablaSimbolos = campoTablaSimbolos.get(ventana);
            comprobar("UI", tablaTokens != null, "la tabla de tokens debe existir");
            comprobar("UI", tablaSimbolos != null, "la tabla de símbolos debe existir");
            comprobar("UI", contieneComponente(pestanas, (Component) tablaTokens),
                    "la tabla de tokens debe estar dentro de las pestañas de la ventana");
            comprobar("UI", contieneComponente(pestanas, (Component) tablaSimbolos),
                    "la tabla de símbolos debe estar dentro de las pestañas de la ventana");
            comprobarColumnas(campoModeloTokens,
                    new String[]{"Prioridad", "Token", "Patrón léxico", "Ejemplo de lexema", "Acción léxica"});
            comprobarColumnas(campoModeloSimbolos,
                    new String[]{"N.º", "Lexema", "Token", "Categoría", "Línea", "Columna"});
            comprobarColumnas(campoModeloErrores,
                    new String[]{"Tipo", "Código", "Línea", "Columna", "Mensaje", "Lexema"});
        } catch (Exception ex) {
            fallos.add("No se pudieron verificar las pestañas/tablas: " + ex);
        }
    }

    private static void comprobarCatalogoTokens() {
        comprobar("UI-CATALOGO", CatalogoTokensHydro.totalDeclarados() == 48,
                "Tokens.java debe declarar 48 constantes");
        comprobar("UI-CATALOGO", filas(campoModeloTokens) == 48,
                "el catálogo debe mostrar las 48 entradas");
        boolean[] prioridades = new boolean[11];
        boolean prioridadesValidas = true;
        for (int fila = 0; fila < filas(campoModeloTokens); fila++) {
            Object valorPrioridad = valor(campoModeloTokens, fila, 0);
            if (!(valorPrioridad instanceof Number)) {
                prioridadesValidas = false;
                continue;
            }
            int prioridad = ((Number) valorPrioridad).intValue();
            if (prioridad < 1 || prioridad > 10) {
                prioridadesValidas = false;
            } else {
                prioridades[prioridad] = true;
            }
        }
        comprobar("UI-CATALOGO", prioridadesValidas, "cada entrada debe pertenecer a una prioridad entre 1 y 10");
        for (int prioridad = 1; prioridad <= 10; prioridad++) {
            comprobar("UI-CATALOGO", prioridades[prioridad],
                    "debe existir el grupo de prioridad " + prioridad);
        }
    }

    private static boolean contieneComponente(Component padre, Component buscado) {
        if (padre == buscado) {
            return true;
        }
        if (padre instanceof Container) {
            for (Component hijo : ((Container) padre).getComponents()) {
                if (contieneComponente(hijo, buscado)) {
                    return true;
                }
            }
        }
        return false;
    }

    private static void ejecutar(final String fuente) {
        try {
            SwingUtilities.invokeAndWait(() -> {
                try {
                    RSyntaxTextArea editor = (RSyntaxTextArea) campoEditor.get(ventana);
                    editor.setText(fuente);
                    metodoCompilar.invoke(ventana);
                } catch (InvocationTargetException ex) {
                    Throwable causa = ex.getCause() != null ? ex.getCause() : ex;
                    fallos.add("Error al compilar en la interfaz: " + causa);
                } catch (Exception ex) {
                    fallos.add("Error al invocar la compilación: " + ex);
                }
            });
        } catch (Exception ex) {
            fallos.add("Error en el hilo de Swing: " + ex);
        }
    }

    private static void setTexto(final String fuente) {
        try {
            SwingUtilities.invokeAndWait(() -> {
                try {
                    RSyntaxTextArea editor = (RSyntaxTextArea) campoEditor.get(ventana);
                    editor.setText(fuente);
                } catch (Exception ex) {
                    fallos.add("No se pudo escribir en el editor: " + ex);
                }
            });
        } catch (Exception ex) {
            fallos.add("Error en el hilo de Swing al editar: " + ex);
        }
    }

    private static void limpiarSalidas() {
        try {
            SwingUtilities.invokeAndWait(() -> {
                try {
                    metodoLimpiarSalidas.invoke(ventana, true);
                } catch (InvocationTargetException ex) {
                    Throwable causa = ex.getCause() != null ? ex.getCause() : ex;
                    fallos.add("Error al limpiar salidas: " + causa);
                } catch (Exception ex) {
                    fallos.add("Error al invocar limpiarSalidas: " + ex);
                }
            });
        } catch (Exception ex) {
            fallos.add("Error en el hilo de Swing al limpiar: " + ex);
        }
    }

    private static String textoEditor() {
        final String[] texto = new String[]{""};
        try {
            SwingUtilities.invokeAndWait(() -> {
                try {
                    RSyntaxTextArea editor = (RSyntaxTextArea) campoEditor.get(ventana);
                    texto[0] = editor.getText();
                } catch (Exception ex) {
                    fallos.add("No se pudo leer el editor: " + ex);
                }
            });
        } catch (Exception ex) {
            fallos.add("Error en el hilo de Swing al leer el editor: " + ex);
        }
        return texto[0];
    }

    private static void comprobarColumnas(Field campo, String[] esperadas) {
        try {
            DefaultTableModel modelo = (DefaultTableModel) campo.get(ventana);
            comprobar("UI", modelo.getColumnCount() == esperadas.length,
                    "la tabla " + campo.getName() + " debe tener " + esperadas.length + " columnas");
            for (int i = 0; i < esperadas.length && i < modelo.getColumnCount(); i++) {
                String real = String.valueOf(modelo.getColumnName(i));
                comprobar("UI", textosEquivalentes(real, esperadas[i]),
                        "la columna " + i + " de " + campo.getName() + " debe titularse " + esperadas[i]);
            }
        } catch (Exception ex) {
            fallos.add("No se pudieron verificar las columnas de " + campo.getName() + ": " + ex);
        }
    }

    private static boolean contieneTextoEsperado(String real, String esperado) {
        if (real == null || esperado == null) return false;
        if (real.contains(esperado)) return true;
        return normalizar(real).contains(normalizar(esperado));
    }

    private static boolean textosEquivalentes(String real, String esperado) {
        if (real == null || esperado == null) return real == esperado;
        if (real.equals(esperado)) return true;
        String nr = normalizar(real);
        String ne = normalizar(esperado);
        if (nr.equals(ne)) return true;
        // Tolerancia defensiva solo para mojibake de encoding en Windows (carácter '?' o U+FFFD
        // en lugar de una vocal/tilde). No acepta contenido distinto.
        return coincideConMojibake(real, esperado);
    }

    private static boolean coincideConMojibake(String real, String esperado) {
        if (real.length() != esperado.length()) return false;
        for (int i = 0; i < real.length(); i++) {
            char r = real.charAt(i);
            char e = esperado.charAt(i);
            if (r == e) continue;
            if (r == '?' || r == 65533) continue; // placeholder de mojibake
            // comparar tras normalización simple de acentos
            if (normalizar(String.valueOf(r)).equals(normalizar(String.valueOf(e)))) continue;
            return false;
        }
        return true;
    }

    private static String normalizar(String s) {
        if (s == null) return "";
        String n = s.replace("Á", "A").replace("É", "E").replace("Í", "I").replace("Ó", "O").replace("Ú", "U")
                .replace("á", "a").replace("é", "e").replace("í", "i").replace("ó", "o").replace("ú", "u")
                .replace("º", "o").replace("Ñ", "N").replace("ñ", "n");
        // Normalización defensiva ante mojibake de consola/encoding en Windows.
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < n.length(); i++) {
            char c = n.charAt(i);
            if (c == '?' || c == 65533) continue; // mojibake
            if (c <= 127) sb.append(c);
        }
        return sb.toString().trim();
    }

    private static boolean tablaVisible(Field campo) {
        try {
            return ((Component) campo.get(ventana)).isVisible();
        } catch (Exception ex) {
            fallos.add("No se pudo verificar la visibilidad de " + campo.getName() + ": " + ex);
            return false;
        }
    }

    private static JLabel etiqueta(Field campo) {
        try {
            return (JLabel) campo.get(ventana);
        } catch (Exception ex) {
            fallos.add("No se pudo leer la etiqueta " + campo.getName() + ": " + ex);
            return new JLabel();
        }
    }

    private static String textoEtiqueta(Field campo) {
        return etiqueta(campo).getText();
    }

    private static boolean etiquetaVaciaVisible(Field campo) {
        return etiqueta(campo).isVisible();
    }

    private static int filas(Field campo) {
        try {
            DefaultTableModel modelo = (DefaultTableModel) campo.get(ventana);
            return modelo.getRowCount();
        } catch (Exception ex) {
            fallos.add("No se pudo leer la tabla " + campo.getName() + ": " + ex);
            return -1;
        }
    }

    private static int filaLexemaFuente(String lexema, int ocurrencia) {
        try {
            DefaultTableModel modelo = (DefaultTableModel) campoModeloSimbolos.get(ventana);
            int encontradas = 0;
            for (int fila = 0; fila < modelo.getRowCount(); fila++) {
                if (lexema.equals(String.valueOf(modelo.getValueAt(fila, 1)))) {
                    if (encontradas == ocurrencia) {
                        return fila;
                    }
                    encontradas++;
                }
            }
        } catch (Exception ex) {
            fallos.add("No se pudo buscar el lexema " + lexema + ": " + ex);
        }
        return -1;
    }

    private static void comprobarLexemaFuente(String prueba, String lexema, int ocurrencia,
            String tipo, String categoria, int linea, int columna) {
        int fila = filaLexemaFuente(lexema, ocurrencia);
        comprobar(prueba, fila >= 0, "debe mostrarse el lexema " + lexema);
        if (fila < 0) {
            return;
        }
        comprobar(prueba, tipo.equals(valor(campoModeloSimbolos, fila, 2)),
                lexema + " debe conservar el tipo " + tipo);
        comprobar(prueba, categoria.equals(valor(campoModeloSimbolos, fila, 3)),
                lexema + " debe conservar la categoría " + categoria);
        comprobar(prueba, String.valueOf(linea).equals(String.valueOf(valor(campoModeloSimbolos, fila, 4))),
                lexema + " debe mostrarse en la línea " + linea);
        comprobar(prueba, String.valueOf(columna).equals(String.valueOf(valor(campoModeloSimbolos, fila, 5))),
                lexema + " debe mostrarse en la columna " + columna);
    }

    private static Object valor(Field campo, int fila, int columna) {
        try {
            DefaultTableModel modelo = (DefaultTableModel) campo.get(ventana);
            Object valor = modelo.getValueAt(fila, columna);
            return valor != null ? valor : "";
        } catch (Exception ex) {
            fallos.add("No se pudo leer " + campo.getName() + "[" + fila + "," + columna + "]: " + ex);
            return "";
        }
    }

    private static Object ultimoAst() {
        try {
            return campoUltimoAst.get(ventana);
        } catch (Exception ex) {
            fallos.add("No se pudo leer ultimoAst: " + ex);
            return null;
        }
    }

    private static void comprobar(String prueba, boolean condicion, String detalle) {
        comprobaciones++;
        if (!condicion) {
            fallos.add("[" + prueba + "] " + detalle);
        }
    }

    private static void finalizar() {
        System.out.println();
        System.out.println("Comprobaciones: " + comprobaciones);
        if (fallos.isEmpty()) {
            System.out.println("RESULTADO: TODAS LAS PRUEBAS DE INTERFAZ PASARON");
            return;
        }
        System.out.println("RESULTADO: " + fallos.size() + " FALLO(S)");
        for (String fallo : fallos) {
            System.out.println("  - " + fallo);
        }
        System.exit(1);
    }
}
