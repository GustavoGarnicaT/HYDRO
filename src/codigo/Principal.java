package codigo;

import java.io.IOException;
import java.net.URI;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.security.CodeSource;

/**
 * Utilidad de mantenimiento para regenerar componentes del compilador HYDRO.
 * Genera el parser CUP (Sintax.java/sym.java) y el lexer CUP (LexerCup.java) con JFlex.
 * Nota: este proceso NO regenera Lexer.java (lexer usado por la interfaz de análisis léxico).
 */
public class Principal {

    private static final String PROJECT_DIR_PROPERTY = "hydro.projectDir";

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
        Path projectDir = resolveProjectDir();
        Path sourceDir = projectDir.resolve("src").resolve("codigo");
        String rutaCup = sourceDir.resolve("LexerCup.flex").toString();
        String[] rutaS = {
            "-parser", "Sintax",
            "-symbols", "sym",
            "-destdir", sourceDir.toString(),
            sourceDir.resolve("Sintax.cup").toString()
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
        Path sourceDir = resolveProjectDir().resolve("src").resolve("codigo");
        System.out.println("Generando parser CUP...");
        java_cup.Main.main(rutaS);

        System.out.println("Generando lexer CUP (JFlex)...");
        jflex.Main.generate(new String[]{"--nobak", "-d", sourceDir.toString(), rutaCup});

        System.out.println("Generaci?n terminada. Lexer.java NO fue regenerado.");
    }

    private static Path resolveProjectDir() throws Exception {
        String configuredDir = System.getProperty(PROJECT_DIR_PROPERTY);
        if (configuredDir != null && !configuredDir.trim().isEmpty()) {
            Path projectDir = Paths.get(configuredDir).toAbsolutePath().normalize();
            if (isProjectDir(projectDir)) {
                return projectDir;
            }
            throw new IOException("La ruta configurada en -D" + PROJECT_DIR_PROPERTY
                    + " no contiene src/codigo/LexerCup.flex y Sintax.cup: " + projectDir);
        }

        Path workingDir = Paths.get(System.getProperty("user.dir"));
        Path projectDir = findProjectDir(workingDir);
        if (projectDir != null) {
            return projectDir;
        }

        CodeSource codeSource = Principal.class.getProtectionDomain().getCodeSource();
        if (codeSource != null) {
            URI location = codeSource.getLocation().toURI();
            projectDir = findProjectDir(Paths.get(location));
            if (projectDir != null) {
                return projectDir;
            }
        }

        throw new IOException("No se pudo localizar la raíz del proyecto HYDRO. "
                + "Ejecute desde el proyecto o configure -D" + PROJECT_DIR_PROPERTY + "=<ruta>");
    }

    private static Path findProjectDir(Path candidate) {
        Path current = Files.isDirectory(candidate) ? candidate : candidate.getParent();
        while (current != null) {
            if (isProjectDir(current)) {
                return current.toAbsolutePath().normalize();
            }
            current = current.getParent();
        }
        return null;
    }

    private static boolean isProjectDir(Path directory) {
        Path sourceDir = directory.resolve("src").resolve("codigo");
        return Files.isRegularFile(sourceDir.resolve("LexerCup.flex"))
                && Files.isRegularFile(sourceDir.resolve("Sintax.cup"));
    }
}
