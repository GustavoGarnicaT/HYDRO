package codigo.ide;

import java.util.ArrayList;
import java.util.List;
import javax.swing.text.Segment;
import org.fife.ui.rsyntaxtextarea.Token;

/**
 * Prueba de regresión del resaltador HYDRO.
 * Verifica que los tipos visuales emitidos por {@link MarcadorTokensHydro}
 * coincidan con las reglas reales de {@code Lexer.flex}, incluyendo los casos
 * de error léxico y la sensibilidad a mayúsculas/minúsculas.
 *
 * <p>Es una prueba independiente, sin dependencias de Ant:</p>
 * <pre>
 *   javac -encoding UTF-8 -cp "lib/*;classes" -d test-classes test/codigo/ide/PruebaResaltadoHydro.java
 *   java -cp "lib/*;classes;test-classes" codigo.ide.PruebaResaltadoHydro
 * </pre>
 */
public class PruebaResaltadoHydro {

    private static final MarcadorTokensHydro MARCADOR = new MarcadorTokensHydro();
    private static int comprobaciones = 0;
    private static final List<String> fallos = new ArrayList<String>();

    public static void main(String[] args) {
        comprobarToken("HYDRO", Token.RESERVED_WORD, "HYDRO");
        comprobarToken("ZONA", Token.RESERVED_WORD, "ZONA");
        comprobarToken("PIEZOELECTRICO", Token.DATA_TYPE, "PIEZOELECTRICO");
        comprobarToken("PRESION", Token.DATA_TYPE, "PRESION");
        comprobarToken("Y", Token.OPERATOR, "Y");
        comprobarToken("O", Token.OPERATOR, "O");
        comprobarToken("NO", Token.OPERATOR, "NO");

        // Sensibilidad a mayúsculas: el lexer real no reconoce minúsculas.
        comprobarToken("zona", Token.IDENTIFIER, "zona");
        comprobarToken("presion", Token.IDENTIFIER, "presion");
        comprobarToken("y", Token.IDENTIFIER, "y");
        comprobarToken("no", Token.IDENTIFIER, "no");

        // Números válidos.
        comprobarToken("123", Token.LITERAL_NUMBER_DECIMAL_INT, "123");
        comprobarToken("1.5", Token.LITERAL_NUMBER_FLOAT, "1.5");

        // Operadores de varios caracteres.
        comprobarToken("!=", Token.OPERATOR, "!=");
        comprobarToken("==", Token.OPERATOR, "==");
        comprobarToken(">=", Token.OPERATOR, ">=");
        comprobarToken("<=", Token.OPERATOR, "<=");
        comprobarToken("+", Token.OPERATOR, "+");
        comprobarToken("=", Token.OPERATOR, "=");

        // Separadores.
        for (char c : new char[]{'{', '}', '(', ')', ';', ':', ','}) {
            comprobarToken(String.valueOf(c), Token.SEPARATOR, String.valueOf(c));
        }

        // Cadenas válidas.
        comprobarToken("\"texto\"", Token.LITERAL_STRING_DOUBLE_QUOTE, "\"texto\"");

        // Errores léxicos visibles.
        comprobarToken("#", Token.ERROR_IDENTIFIER, "#");
        comprobarToken("@", Token.ERROR_IDENTIFIER, "@");
        comprobarToken("%", Token.ERROR_IDENTIFIER, "%");
        comprobarToken("^", Token.ERROR_IDENTIFIER, "^");
        comprobarToken("!", Token.ERROR_IDENTIFIER, "!");
        comprobarToken("\"sin cerrar", Token.ERROR_STRING_DOUBLE, "\"sin cerrar");

        // 12. -> entero 12 + punto decimal inválido.
        List<Token> tokens = analizar("12.");
        comprobar("12. produce 2 tokens", tokens.size() == 2, "tokens=" + describir(tokens));
        if (tokens.size() == 2) {
            comprobarToken(tokens.get(0), Token.LITERAL_NUMBER_DECIMAL_INT, "12", "12. entero");
            comprobarToken(tokens.get(1), Token.ERROR_NUMBER_FORMAT, ".", "12. punto inválido");
        }

        // 1.2.3 -> error completo por múltiples puntos.
        tokens = analizar("1.2.3");
        comprobar("1.2.3 produce 1 token", tokens.size() == 1, "tokens=" + describir(tokens));
        if (tokens.size() == 1) {
            comprobarToken(tokens.get(0), Token.ERROR_IDENTIFIER, "1.2.3", "1.2.3 error completo");
        }

        // 12abc -> identificador mal formado completo.
        tokens = analizar("12abc");
        comprobar("12abc produce 1 token", tokens.size() == 1, "tokens=" + describir(tokens));
        if (tokens.size() == 1) {
            comprobarToken(tokens.get(0), Token.ERROR_IDENTIFIER, "12abc", "12abc error completo");
        }

        // 'x' -> comilla inválida, identificador y comilla inválida.
        tokens = analizar("'x'");
        comprobar("'x' produce 3 tokens", tokens.size() == 3, "tokens=" + describir(tokens));
        if (tokens.size() == 3) {
            comprobarToken(tokens.get(0), Token.ERROR_CHAR, "'", "'x' comilla inicial");
            comprobarToken(tokens.get(1), Token.IDENTIFIER, "x", "'x' identificador");
            comprobarToken(tokens.get(2), Token.ERROR_CHAR, "'", "'x' comilla final");
        }

        // Ningún token debe clasificarse como comentario.
        for (String entrada : new String[]{"# comentario", "HYDRO # x", "ZONA z1; // x"}) {
            for (Token t : analizar(entrada)) {
                comprobar("sin comentarios en: " + entrada,
                        !esComentario(t.getType()),
                        "tipo=" + t.getType() + " lexema=" + t.getLexeme());
            }
        }

        finalizar();
    }

    private static void comprobarToken(String texto, int tipoEsperado, String lexemaEsperado) {
        List<Token> tokens = analizar(texto);
        comprobar("un token para: " + texto, tokens.size() == 1, "tokens=" + describir(tokens));
        if (tokens.size() == 1) {
            comprobarToken(tokens.get(0), tipoEsperado, lexemaEsperado, texto);
        }
    }

    private static void comprobarToken(Token token, int tipoEsperado, String lexemaEsperado, String contexto) {
        comprobar(contexto + " tipo", token.getType() == tipoEsperado,
                "esperado=" + tipoEsperado + " obtenido=" + token.getType());
        comprobar(contexto + " lexema", lexemaEsperado.equals(token.getLexeme()),
                "esperado='" + lexemaEsperado + "' obtenido='" + token.getLexeme() + "'");
    }

    private static List<Token> analizar(String texto) {
        Segment segmento = new Segment(texto.toCharArray(), 0, texto.length());
        Token primero = MARCADOR.getTokenList(segmento, Token.NULL, 0);
        List<Token> tokens = new ArrayList<Token>();
        for (Token t = primero; t != null && t.getType() != Token.NULL; t = t.getNextToken()) {
            if (t.getType() != Token.WHITESPACE) {
                tokens.add(t);
            }
        }
        return tokens;
    }

    private static boolean esComentario(int tipo) {
        return tipo == Token.COMMENT_DOCUMENTATION
                || tipo == Token.COMMENT_EOL
                || tipo == Token.COMMENT_KEYWORD
                || tipo == Token.COMMENT_MARKUP
                || tipo == Token.COMMENT_MULTILINE;
    }

    private static String describir(List<Token> tokens) {
        StringBuilder sb = new StringBuilder("[");
        for (int i = 0; i < tokens.size(); i++) {
            if (i > 0) {
                sb.append(", ");
            }
            sb.append(tokens.get(i).getType()).append(':').append(tokens.get(i).getLexeme());
        }
        return sb.append(']').toString();
    }

    private static void comprobar(String nombre, boolean condicion, String detalle) {
        comprobaciones++;
        if (!condicion) {
            fallos.add(nombre + " -> " + detalle);
        }
    }

    private static void finalizar() {
        System.out.println();
        System.out.println("Comprobaciones: " + comprobaciones);
        if (fallos.isEmpty()) {
            System.out.println("RESULTADO: TODAS LAS PRUEBAS DE RESALTADO PASARON");
            return;
        }
        System.out.println("RESULTADO: " + fallos.size() + " FALLO(S)");
        for (String fallo : fallos) {
            System.out.println("  - " + fallo);
        }
        System.exit(1);
    }
}
