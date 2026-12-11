package codigo.ide;

import javax.swing.text.Segment;
import org.fife.ui.rsyntaxtextarea.AbstractTokenMaker;
import org.fife.ui.rsyntaxtextarea.RSyntaxUtilities;
import org.fife.ui.rsyntaxtextarea.Token;
import org.fife.ui.rsyntaxtextarea.TokenMap;

/**
 * TokenMaker de RSyntaxTextArea para resaltar sintaxis HYDRO en el editor.
 * Es solo apoyo visual (colores); no participa en la compilación ni valida el lenguaje.
 */
public class MarcadorTokensHydro extends AbstractTokenMaker {

    /**
     * Define palabras reservadas, tipos y operadores lógicos reconocidos para el resaltado.
     *
     * @return mapa de palabras a tipos de token visual
     */
    @Override
    public TokenMap getWordsToHighlight() {
        TokenMap tm = new TokenMap(true); // true = ignora may?sculas/min?sculas

        // Palabras reservadas del lenguaje HYDRO
        String[] reserved = {
            "HYDRO", "ZONA", "TUBERIA", "NODO", "SENSOR", "VALVULA", "COMPUERTA",
            "REGLA", "CUANDO", "ENTONCES", "ALERTA", "INCIDENTE", "ACTIVAR",
            "DESACTIVAR", "REPORTE", "FIN"
        };
        for (String w : reserved) {
            tm.put(w, Token.RESERVED_WORD);
        }

        // Tipos de sensor
        String[] types = {
            "PRESION", "CAUDAL", "TURBIDEZ", "GAS", "ACUSTICO", "PIEZOELECTRICO"
        };
        for (String w : types) {
            tm.put(w, Token.DATA_TYPE);
        }

        // Operadores lógicos en palabra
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
     * Reconoce espacios, comentarios, cadenas, números, operadores, separadores e identificadores.
     */
    @Override
    public Token getTokenList(Segment text, int initialTokenType, int startOffset) {
        resetTokenList();

        char[] array = text.array;
        int offset = text.offset;
        int count = text.count;
        int end = offset + count;

        int newStartOffset = startOffset - offset;
        int currentTokenStart = offset;
        int currentTokenType = initialTokenType;

        for (int i = offset; i < end; i++) {
            char c = array[i];

            switch (currentTokenType) {
                case Token.NULL:
                    currentTokenStart = i;
                    switch (c) {
                        case ' ':
                        case '\t':
                            currentTokenType = Token.WHITESPACE;
                            break;
                        case '"':
                            currentTokenType = Token.LITERAL_STRING_DOUBLE_QUOTE;
                            break;
                        case '#':
                            // Comentario de línea: el resto de la línea se marca como comentario.
                            addToken(text, currentTokenStart, i - 1, Token.NULL, newStartOffset + currentTokenStart);
                            addToken(text, i, end - 1, Token.COMMENT_EOL, newStartOffset + i);
                            addNullToken();
                            return firstToken;
                        case '{':
                        case '}':
                        case '(':
                        case ')':
                        case ':':
                        case ';':
                        case ',':
                            addToken(text, i, i, Token.SEPARATOR, newStartOffset + i);
                            currentTokenType = Token.NULL;
                            break;
                        case '+':
                        case '-':
                        case '*':
                        case '/':
                        case '%':
                        case '^':
                            addToken(text, i, i, Token.OPERATOR, newStartOffset + i);
                            currentTokenType = Token.NULL;
                            break;
                        case '=':
                            if (i + 1 < end && array[i + 1] == '=') {
                                addToken(text, i, i + 1, Token.OPERATOR, newStartOffset + i);
                                i++;
                            } else {
                                addToken(text, i, i, Token.OPERATOR, newStartOffset + i);
                            }
                            currentTokenType = Token.NULL;
                            break;
                        case '!':
                            if (i + 1 < end && array[i + 1] == '=') {
                                addToken(text, i, i + 1, Token.OPERATOR, newStartOffset + i);
                                i++;
                            } else {
                                addToken(text, i, i, Token.OPERATOR, newStartOffset + i);
                            }
                            currentTokenType = Token.NULL;
                            break;
                        case '<':
                        case '>':
                            if (i + 1 < end && array[i + 1] == '=') {
                                addToken(text, i, i + 1, Token.OPERATOR, newStartOffset + i);
                                i++;
                            } else {
                                addToken(text, i, i, Token.OPERATOR, newStartOffset + i);
                            }
                            currentTokenType = Token.NULL;
                            break;
                        default:
                            if (RSyntaxUtilities.isDigit(c)) {
                                currentTokenType = Token.LITERAL_NUMBER_DECIMAL_INT;
                                break;
                            }
                            if (RSyntaxUtilities.isLetter(c) || c == '_') {
                                currentTokenType = Token.IDENTIFIER;
                                break;
                            }
                            // Carácter no reconocido: se marca como identificador para no romper el pintado.
                            currentTokenType = Token.IDENTIFIER;
                            break;
                    }
                    break;

                case Token.WHITESPACE:
                    switch (c) {
                        case ' ':
                        case '\t':
                            break;
                        case '"':
                            addToken(text, currentTokenStart, i - 1, Token.WHITESPACE, newStartOffset + currentTokenStart);
                            currentTokenStart = i;
                            currentTokenType = Token.LITERAL_STRING_DOUBLE_QUOTE;
                            break;
                        case '#':
                            addToken(text, currentTokenStart, i - 1, Token.WHITESPACE, newStartOffset + currentTokenStart);
                            addToken(text, i, end - 1, Token.COMMENT_EOL, newStartOffset + i);
                            addNullToken();
                            return firstToken;
                        case '{':
                        case '}':
                        case '(':
                        case ')':
                        case ':':
                        case ';':
                        case ',':
                            addToken(text, currentTokenStart, i - 1, Token.WHITESPACE, newStartOffset + currentTokenStart);
                            addToken(text, i, i, Token.SEPARATOR, newStartOffset + i);
                            currentTokenType = Token.NULL;
                            break;
                        case '+':
                        case '-':
                        case '*':
                        case '/':
                        case '%':
                        case '^':
                        case '=':
                        case '!':
                        case '<':
                        case '>':
                            addToken(text, currentTokenStart, i - 1, Token.WHITESPACE, newStartOffset + currentTokenStart);
                            i--;
                            currentTokenType = Token.NULL;
                            break;
                        default:
                            addToken(text, currentTokenStart, i - 1, Token.WHITESPACE, newStartOffset + currentTokenStart);
                            currentTokenStart = i;
                            if (RSyntaxUtilities.isDigit(c)) {
                                currentTokenType = Token.LITERAL_NUMBER_DECIMAL_INT;
                            } else if (RSyntaxUtilities.isLetter(c) || c == '_') {
                                currentTokenType = Token.IDENTIFIER;
                            } else {
                                currentTokenType = Token.IDENTIFIER;
                            }
                            break;
                    }
                    break;

                case Token.IDENTIFIER:
                    if (RSyntaxUtilities.isLetterOrDigit(c) || c == '_') {
                        // Sigue siendo parte del identificador.
                        break;
                    }
                    addToken(text, currentTokenStart, i - 1, Token.IDENTIFIER, newStartOffset + currentTokenStart);
                    i--;
                    currentTokenType = Token.NULL;
                    break;

                case Token.LITERAL_NUMBER_DECIMAL_INT:
                    if (RSyntaxUtilities.isDigit(c)) {
                        break;
                    }
                    if (c == '.') {
                        // Cambio de entero a real cuando aparece un punto decimal.
                        currentTokenType = Token.LITERAL_NUMBER_FLOAT;
                        break;
                    }
                    addToken(text, currentTokenStart, i - 1, Token.LITERAL_NUMBER_DECIMAL_INT, newStartOffset + currentTokenStart);
                    i--;
                    currentTokenType = Token.NULL;
                    break;

                case Token.LITERAL_NUMBER_FLOAT:
                    if (RSyntaxUtilities.isDigit(c)) {
                        break;
                    }
                    addToken(text, currentTokenStart, i - 1, Token.LITERAL_NUMBER_FLOAT, newStartOffset + currentTokenStart);
                    i--;
                    currentTokenType = Token.NULL;
                    break;

                case Token.LITERAL_STRING_DOUBLE_QUOTE:
                    if (c == '"') {
                        addToken(text, currentTokenStart, i, Token.LITERAL_STRING_DOUBLE_QUOTE, newStartOffset + currentTokenStart);
                        currentTokenType = Token.NULL;
                    }
                    // Si no se cierra, RSyntaxTextArea contin?a el estado en la siguiente línea.
                    break;

                default:
                    currentTokenType = Token.NULL;
                    break;
            }
        }

        // Cierra el token pendiente al final de la línea.
        if (currentTokenType == Token.LITERAL_STRING_DOUBLE_QUOTE) {
            addToken(text, currentTokenStart, end - 1, currentTokenType, newStartOffset + currentTokenStart);
        } else if (currentTokenType != Token.NULL) {
            addToken(text, currentTokenStart, end - 1, currentTokenType, newStartOffset + currentTokenStart);
        }

        addNullToken();
        return firstToken;
    }
}
