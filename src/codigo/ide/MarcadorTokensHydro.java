package codigo.ide;

import java.awt.Color;
import java.awt.Font;
import javax.swing.text.Segment;
import org.fife.ui.rsyntaxtextarea.AbstractTokenMaker;
import org.fife.ui.rsyntaxtextarea.RSyntaxTextArea;
import org.fife.ui.rsyntaxtextarea.SyntaxScheme;
import org.fife.ui.rsyntaxtextarea.Style;
import org.fife.ui.rsyntaxtextarea.Token;
import org.fife.ui.rsyntaxtextarea.TokenMap;

/**
 * TokenMaker de RSyntaxTextArea para resaltar sintaxis HYDRO en el editor.
 * Es solo apoyo visual (colores); no participa en la compilación ni valida el lenguaje.
 *
 * <p>El escáner replica las reglas de {@code Lexer.flex} para que el color de cada
 * lexema coincida con la categoría real del compilador, incluyendo los casos de
 * error léxico. No se reconocen comentarios porque el lenguaje HYDRO no los admite.</p>
 */
public class MarcadorTokensHydro extends AbstractTokenMaker {

    /** Color de las palabras reservadas. */
    private static final Color COLOR_RESERVADA = new Color(0xC792EA);
    /** Color de los tipos de sensor. */
    private static final Color COLOR_TIPO = new Color(0x5FB8C9);
    /** Color de los identificadores. */
    private static final Color COLOR_IDENTIFICADOR = new Color(0xD8DEE9);
    /** Color de los literales numéricos. */
    private static final Color COLOR_NUMERO = new Color(0xE5A46B);
    /** Color de las cadenas. */
    private static final Color COLOR_CADENA = new Color(0x9CCF8B);
    /** Color de los operadores. */
    private static final Color COLOR_OPERADOR = new Color(0xF28BA8);
    /** Color de los separadores y delimitadores. */
    private static final Color COLOR_SEPARADOR = new Color(0xA9A2C0);
    /** Color del texto de error léxico. */
    private static final Color COLOR_ERROR = new Color(0xFF6B81);
    /** Fondo tenue para las secuencias inválidas. */
    private static final Color COLOR_ERROR_FONDO = new Color(0x3A1F26);

    /**
     * Define palabras reservadas, tipos y operadores lógicos reconocidos para el resaltado.
     * El mapa es sensible a mayúsculas/minúsculas, igual que el lexer real de HYDRO.
     *
     * @return mapa de palabras a tipos de token visual
     */
    @Override
    public TokenMap getWordsToHighlight() {
        TokenMap tm = new TokenMap(false);

        // Palabras reservadas del lenguaje HYDRO.
        String[] reserved = {
            "HYDRO", "ZONA", "TUBERIA", "NODO", "SENSOR", "VALVULA", "COMPUERTA",
            "REGLA", "CUANDO", "ENTONCES", "ALERTA", "INCIDENTE", "ACTIVAR",
            "DESACTIVAR", "REPORTE", "FIN"
        };
        for (String w : reserved) {
            tm.put(w, Token.RESERVED_WORD);
        }

        // Tipos de sensor.
        String[] types = {
            "PRESION", "CAUDAL", "TURBIDEZ", "GAS", "ACUSTICO", "PIEZOELECTRICO"
        };
        for (String w : types) {
            tm.put(w, Token.DATA_TYPE);
        }

        // Operadores lógicos en palabra.
        tm.put("Y", Token.OPERATOR);
        tm.put("O", Token.OPERATOR);
        tm.put("NO", Token.OPERATOR);

        return tm;
    }

    /**
     * Agrega un token al resultado, ajustando identificadores si son palabras reservadas/tipos.
     */
    @Override
    public void addToken(Segment segment, int start, int end, int tokenType, int startOffset) {
        if (tokenType == Token.IDENTIFIER) {
            int value = wordsToHighlight.get(segment, start, end);
            if (value != -1) {
                tokenType = value;
            }
        }
        super.addToken(segment, start, end, tokenType, startOffset);
    }

    /**
     * Escanea una línea de texto y produce tokens visuales.
     *
     * <p>Como HYDRO no admite cadenas multilínea ni comentarios de bloque, el
     * análisis puede ser local a cada línea. Se ignoran deliberadamente estados
     * de continuación para no inventar construcciones que el lexer no acepta.</p>
     *
     * @param text segmento con la línea actual
     * @param initialTokenType estado inicial (no se usa en HYDRO)
     * @param startOffset desplazamiento absoluto del inicio del segmento
     * @return primer token visual de la línea
     */
    @Override
    public Token getTokenList(Segment text, int initialTokenType, int startOffset) {
        resetTokenList();

        char[] array = text.array;
        int offset = text.offset;
        int end = offset + text.count;
        int baseOffset = startOffset - offset;
        int i = offset;

        while (i < end) {
            char c = array[i];
            int start = i;

            if (esEspacio(c)) {
                while (i < end && esEspacio(array[i])) {
                    i++;
                }
                addToken(text, start, i - 1, Token.WHITESPACE, baseOffset + start);
            } else if (c == '"') {
                int cierre = i + 1;
                while (cierre < end && array[cierre] != '"'
                        && array[cierre] != '\n' && array[cierre] != '\r') {
                    cierre++;
                }
                if (cierre < end && array[cierre] == '"') {
                    addToken(text, i, cierre, Token.LITERAL_STRING_DOUBLE_QUOTE, baseOffset + i);
                    i = cierre + 1;
                } else {
                    // Cadena sin cerrar: el lexer reporta ERR_LEX_06.
                    // El token de error no debe incluir el salto de línea.
                    int finError = cierre < end ? cierre - 1 : end - 1;
                    if (finError >= i) {
                        addToken(text, i, finError, Token.ERROR_STRING_DOUBLE, baseOffset + i);
                    }
                    i = cierre < end ? cierre : end;
                }
            } else if (c == '\'') {
                // Delimitador de cadena inválido: el lexer reporta ERR_LEX_07.
                addToken(text, i, i, Token.ERROR_CHAR, baseOffset + i);
                i++;
            } else if (esDigito(c)) {
                i = agregarNumero(text, array, i, end, baseOffset);
            } else if (esLetra(c)) {
                int fin = i + 1;
                while (fin < end && esLetraODigito(array[fin])) {
                    fin++;
                }
                // addToken consulta el TokenMap para reservadas/tipos/operadores.
                addToken(text, i, fin - 1, Token.IDENTIFIER, baseOffset + i);
                i = fin;
            } else if (c == '!') {
                if (i + 1 < end && array[i + 1] == '=') {
                    addToken(text, i, i + 1, Token.OPERATOR, baseOffset + i);
                    i += 2;
                } else {
                    // Operador relacional incompleto: el lexer reporta ERR_LEX_08.
                    addToken(text, i, i, Token.ERROR_IDENTIFIER, baseOffset + i);
                    i++;
                }
            } else if (c == '=') {
                if (i + 1 < end && array[i + 1] == '=') {
                    addToken(text, i, i + 1, Token.OPERATOR, baseOffset + i);
                    i += 2;
                } else {
                    addToken(text, i, i, Token.OPERATOR, baseOffset + i);
                    i++;
                }
            } else if (c == '<' || c == '>') {
                if (i + 1 < end && array[i + 1] == '=') {
                    addToken(text, i, i + 1, Token.OPERATOR, baseOffset + i);
                    i += 2;
                } else {
                    addToken(text, i, i, Token.OPERATOR, baseOffset + i);
                    i++;
                }
            } else if (c == '+' || c == '-' || c == '*' || c == '/') {
                addToken(text, i, i, Token.OPERATOR, baseOffset + i);
                i++;
            } else if (c == '{' || c == '}' || c == '(' || c == ')'
                    || c == ';' || c == ':' || c == ',') {
                addToken(text, i, i, Token.SEPARATOR, baseOffset + i);
                i++;
            } else {
                // Carácter no reconocido: el lexer reporta ERR_LEX_01.
                addToken(text, i, i, Token.ERROR_IDENTIFIER, baseOffset + i);
                i++;
            }
        }

        addNullToken();
        return firstToken;
    }

    /**
     * Analiza una secuencia numérica y agrega los tokens visuales correspondientes.
     * Replica los casos de error de {@code Lexer.flex}: número incompleto,
     * múltiples puntos decimales e identificador mal formado.
     *
     * @return índice del primer carácter no consumido
     */
    private int agregarNumero(Segment text, char[] array, int inicio, int end, int baseOffset) {
        int finDigitos = inicio;
        while (finDigitos < end && esDigito(array[finDigitos])) {
            finDigitos++;
        }

        if (finDigitos < end && array[finDigitos] == '.') {
            int finNumero = finDigitos;
            int puntos = 0;
            while (finNumero < end && (esDigito(array[finNumero]) || array[finNumero] == '.')) {
                if (array[finNumero] == '.') {
                    puntos++;
                }
                finNumero++;
            }

            if (puntos >= 2) {
                // Número con múltiples puntos decimales: ERR_LEX_05.
                addToken(text, inicio, finNumero - 1, Token.ERROR_IDENTIFIER, baseOffset + inicio);
                return finNumero;
            }

            if (finDigitos + 1 < end && esDigito(array[finDigitos + 1])) {
                addToken(text, inicio, finNumero - 1, Token.LITERAL_NUMBER_FLOAT, baseOffset + inicio);
                return finNumero;
            }

            // Número real incompleto (por ejemplo "12."): ERR_LEX_04.
            addToken(text, inicio, finDigitos - 1, Token.LITERAL_NUMBER_DECIMAL_INT, baseOffset + inicio);
            addToken(text, finDigitos, finDigitos, Token.ERROR_NUMBER_FORMAT, baseOffset + finDigitos);
            return finDigitos + 1;
        }

        if (finDigitos < end && esLetra(array[finDigitos])) {
            // Identificador mal formado (empieza por dígitos): ERR_LEX_02.
            int fin = finDigitos;
            while (fin < end && esLetraODigito(array[fin])) {
                fin++;
            }
            addToken(text, inicio, fin - 1, Token.ERROR_IDENTIFIER, baseOffset + inicio);
            return fin;
        }

        addToken(text, inicio, finDigitos - 1, Token.LITERAL_NUMBER_DECIMAL_INT, baseOffset + inicio);
        return finDigitos;
    }

    /** Indica si el carácter es un espacio en blanco del lexer. */
    private static boolean esEspacio(char c) {
        return c == ' ' || c == '\t' || c == '\r' || c == '\n';
    }

    /** Indica si el carácter es un dígito ASCII. */
    private static boolean esDigito(char c) {
        return c >= '0' && c <= '9';
    }

    /** Indica si el carácter es una letra ASCII o guion bajo. */
    private static boolean esLetra(char c) {
        return (c >= 'a' && c <= 'z') || (c >= 'A' && c <= 'Z') || c == '_';
    }

    /** Indica si el carácter pertenece a un identificador HYDRO. */
    private static boolean esLetraODigito(char c) {
        return esLetra(c) || esDigito(c);
    }

    /**
     * Aplica el esquema de colores HYDRO al editor.
     * Debe invocarse después de fijar la fuente y el estilo de sintaxis.
     *
     * @param editor editor de código de la interfaz
     */
    public static void aplicarEsquema(RSyntaxTextArea editor) {
        Font base = editor.getFont();
        Font negrita = base.deriveFont(Font.BOLD);
        SyntaxScheme esquema = new SyntaxScheme(base);

        esquema.setStyle(Token.NULL, new Style(COLOR_IDENTIFICADOR));
        Style vacio = new Style();
        vacio.foreground = null;
        vacio.background = null;
        esquema.setStyle(Token.WHITESPACE, vacio);

        esquema.setStyle(Token.IDENTIFIER, new Style(COLOR_IDENTIFICADOR));
        esquema.setStyle(Token.RESERVED_WORD, new Style(COLOR_RESERVADA, null, negrita));
        esquema.setStyle(Token.DATA_TYPE, new Style(COLOR_TIPO, null, base));
        esquema.setStyle(Token.OPERATOR, new Style(COLOR_OPERADOR));
        esquema.setStyle(Token.SEPARATOR, new Style(COLOR_SEPARADOR));
        esquema.setStyle(Token.LITERAL_NUMBER_DECIMAL_INT, new Style(COLOR_NUMERO));
        esquema.setStyle(Token.LITERAL_NUMBER_FLOAT, new Style(COLOR_NUMERO));
        esquema.setStyle(Token.LITERAL_STRING_DOUBLE_QUOTE, new Style(COLOR_CADENA));

        Style error = new Style(COLOR_ERROR, COLOR_ERROR_FONDO, base, true);
        int[] tiposError = {
            Token.ERROR_IDENTIFIER,
            Token.ERROR_NUMBER_FORMAT,
            Token.ERROR_STRING_DOUBLE,
            Token.ERROR_CHAR
        };
        for (int tipo : tiposError) {
            esquema.setStyle(tipo, error);
        }

        editor.setSyntaxScheme(esquema);
    }
}
