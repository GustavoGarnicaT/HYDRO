package codigo;

import java.io.File;
import java.io.IOException;

/**
 * Utilidad de mantenimiento para regenerar componentes del compilador HYDRO.
 * Genera el parser CUP (Sintax.java/sym.java) y el lexer CUP (LexerCup.java) con JFlex.
 * Nota: este proceso NO regenera Lexer.java (lexer usado por la interfaz de análisis léxico).
 */
public class Principal {

    /** Ruta base del proyecto usada por la utilidad de generación (configuración existente). */
    private static final String BASE_DIR = "C:/Users/garni/OneDrive/Documentos/Proy_HYDRO/AnalizadorLexico_HYDRO";

    /**
     * Bandera compartida para compatibilidad con el flujo léxico/sintáctico.
     * Indica si se detectaron errores léxicos durante el análisis.
     */
    public static boolean erroresLexicos = false;

    /**
     * Punto de entrada de la utilidad de generación.
     * Configura rutas y ejecuta la generación de parser/lexer.
     *
     * @param args argumentos de línea de comandos (no utilizados)
     * @throws Exception si ocurre un error durante la generación
     */
    public static void main(String[] args) throws Exception {
        String rutaCup = BASE_DIR + "/src/codigo/LexerCup.flex";
        String[] rutaS = {
            "-parser", "Sintax",
            "-symbols", "sym",
            "-destdir", BASE_DIR + "/src/codigo",
            BASE_DIR + "/src/codigo/Sintax.cup"
        };
        generar(rutaCup, rutaS);
    }

    /**
     * Ejecuta la generación de archivos con CUP y JFlex.
     *
     * @param rutaCup ruta del archivo .flex para el lexer del parser
     * @param rutaS parámetros de CUP para generar parser y símbolos
     * @throws Exception si alguna herramienta de generación falla
     */
    public static void generar(String rutaCup, String[] rutaS) throws Exception {
        System.out.println("Generando parser CUP...");
        java_cup.Main.main(rutaS);

        System.out.println("Generando lexer CUP (JFlex)...");
        jflex.Main.generate(new String[]{"--nobak", "-d", BASE_DIR + "/src/codigo", rutaCup});

        System.out.println("Generaci?n terminada. Lexer.java NO fue regenerado.");
    }
}
