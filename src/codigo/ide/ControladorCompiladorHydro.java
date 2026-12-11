package codigo.ide;

import codigo.ErrorHYDRO;
import codigo.LexerCup;
import codigo.Principal;
import codigo.Sintax;
import codigo.Tokens;
import codigo.ast.Programa;
import java.io.Reader;
import java.io.StringReader;
import java.lang.reflect.Constructor;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Controlador que conecta la IDE con el compilador HYDRO existente.
 * Ejecuta el análisis léxico y sintáctico reutilizando Lexer/LexerCup/Sintax
 * sin modificar la lógica del compilador.
 */
public class ControladorCompiladorHydro {

    /**
     * Mensaje de diagnóstico (léxico o sintáctico) adaptado para la tabla de errores de la UI.
     */
    public static class MensajeDiagnostico {
        /** Tipo de diagnóstico (por ejemplo, Léxico o Sintáctico). */
        private final String tipo;
        /** Código del error reportado. */
        private final String codigo;
        /** Línea del error (base 0 interna del compilador). */
        private final int linea;
        /** Columna del error (base 0 interna del compilador). */
        private final int columna;
        /** Descripción del error. */
        private final String mensaje;
        /** Lexema relacionado con el error. */
        private final String lexema;

        /**
         * Crea un mensaje de diagnóstico para la interfaz.
         */
        public MensajeDiagnostico(String tipo, String codigo, int linea, int columna, String mensaje, String lexema) {
            this.tipo = tipo;
            this.codigo = codigo;
            this.linea = linea;
            this.columna = columna;
            this.mensaje = mensaje;
            this.lexema = lexema;
        }

        /** @return tipo de diagnóstico */
        public String getTipo() { return tipo; }
        /** @return código del error */
        public String getCodigo() { return codigo; }
        /** @return línea del error (base 0 interna) */
        public int getLinea() { return linea; }
        /** @return columna del error (base 0 interna) */
        public int getColumna() { return columna; }
        /** @return mensaje descriptivo */
        public String getMensaje() { return mensaje; }
        /** @return lexema asociado */
        public String getLexema() { return lexema; }
    }

    /**
     * Resultado del análisis léxico.
     * Contiene el texto mostrado en consola/pestaña, errores y mensajes para la tabla.
     */
    public static class ResultadoLexico {
        private final String outputText;
        private final List<ErrorHYDRO> errors;
        private final List<MensajeDiagnostico> messages;
        private final boolean hasErrors;

        /**
         * Crea el resultado del análisis léxico.
         */
        public ResultadoLexico(String outputText, List<ErrorHYDRO> errors, List<MensajeDiagnostico> messages, boolean hasErrors) {
            this.outputText = outputText;
            this.errors = errors;
            this.messages = messages;
            this.hasErrors = hasErrors;
        }

        /** @return texto formateado del análisis léxico */
        public String getOutputText() { return outputText; }
        /** @return lista de errores léxicos */
        public List<ErrorHYDRO> getErrors() { return errors; }
        /** @return mensajes adaptados para la UI */
        public List<MensajeDiagnostico> getMessages() { return messages; }
        /** @return {@code true} si hubo errores léxicos */
        public boolean hasErrors() { return hasErrors; }
    }

    /**
     * Resultado del análisis sintáctico.
     * Indica ?xito, bloqueo por errores léxicos, mensaje, error y AST.
     */
    public static class ResultadoSintactico {
        private final boolean success;
        private final boolean blockedByLexicalErrors;
        private final String message;
        private final ErrorHYDRO error;
        private final Programa ast;
        private final List<MensajeDiagnostico> messages;

        /**
         * Crea el resultado del análisis sintáctico.
         */
        public ResultadoSintactico(boolean success, boolean blockedByLexicalErrors, String message,
                ErrorHYDRO error, Programa ast, List<MensajeDiagnostico> messages) {
            this.success = success;
            this.blockedByLexicalErrors = blockedByLexicalErrors;
            this.message = message;
            this.error = error;
            this.ast = ast;
            this.messages = messages;
        }

        /** @return {@code true} si el análisis sintáctico fue correcto */
        public boolean isSuccess() { return success; }
        /** @return {@code true} si se bloque? por errores léxicos previos */
        public boolean isBlockedByLexicalErrors() { return blockedByLexicalErrors; }
        /** @return mensaje de resultado para la UI */
        public String getMessage() { return message; }
        /** @return error sintáctico (si existe) */
        public ErrorHYDRO getError() { return error; }
        /** @return AST generado (si hubo ?xito) */
        public Programa getAst() { return ast; }
        /** @return mensajes adaptados para la UI */
        public List<MensajeDiagnostico> getMessages() { return messages; }
    }

    /**
     * Ejecuta el análisis léxico del código fuente.
     * Usa reflexi?n para invocar el lexer existente y conservar su comportamiento.
     *
     * @param source código fuente HYDRO
     * @return resultado léxico con tokens y errores
     */
    public ResultadoLexico analizarLexico(String source) {
        Principal.erroresLexicos = false;
        int cont = 1;
        ArrayList<ErrorHYDRO> errores = new ArrayList<ErrorHYDRO>();
        ArrayList<MensajeDiagnostico> messages = new ArrayList<MensajeDiagnostico>();
        String resultado = "L?NEA " + cont + "\t\tS?MBOLO\n";

        try {
            // Carga y ejecución del lexer por reflexi?n para mantener compatibilidad con la clase existente.
            Class<?> lexerClass = Class.forName("codigo.Lexer");
            Constructor<?> ctor = lexerClass.getDeclaredConstructor(Reader.class);
            ctor.setAccessible(true);
            Object lexer = ctor.newInstance(new StringReader(source));
            Method yylex = lexerClass.getDeclaredMethod("yylex");
            yylex.setAccessible(true);
            Field lexemeField = lexerClass.getDeclaredField("lexeme");
            Field errorLexicoField = lexerClass.getDeclaredField("errorLexico");
            lexemeField.setAccessible(true);
            errorLexicoField.setAccessible(true);

            while (true) {
                Tokens token;
                try {
                    token = (Tokens) yylex.invoke(lexer);
                } catch (Exception ex) {
                    Throwable cause = (ex.getCause() != null) ? ex.getCause() : ex;
                    ErrorHYDRO err = new ErrorHYDRO("ERR_LEX_01", "Error al leer la entrada léxica", 0, 0, "");
                    errores.add(err);
                    messages.add(aMensajeDiagnostico("Léxico", err));
                    Principal.erroresLexicos = true;
                    resultado += "  <Error léxico>\t\t" + textoSeguro(cause.getMessage() != null ? cause.getMessage() : cause.toString()) + "\n";
                    String output = resultado + construirTextoErroresLexicos(errores);
                    return new ResultadoLexico(output, Collections.unmodifiableList(errores), Collections.unmodifiableList(messages), true);
                }

                // Fin de archivo: no hay más tokens.
                if (token == null) {
                    String output = resultado;
                    if (!errores.isEmpty()) {
                        Principal.erroresLexicos = true;
                        output = resultado + construirTextoErroresLexicos(errores);
                    }
                    return new ResultadoLexico(output, Collections.unmodifiableList(errores), Collections.unmodifiableList(messages), !errores.isEmpty());
                }

                String lexeme = (String) lexemeField.get(lexer);
                ErrorHYDRO errorLexico = (ErrorHYDRO) errorLexicoField.get(lexer);

                // Mapeo de tokens a texto legible para la pestaña de análisis léxico.
                switch (token) {
                    case KW_HYDRO:
                        resultado += "  <Reservada hydro>\t" + lexeme + "\n";
                        break;
                    case KW_ZONA:
                        resultado += "  <Reservada zona>\t" + lexeme + "\n";
                        break;
                    case KW_TUBERIA:
                        resultado += "  <Reservada tuberia>\t" + lexeme + "\n";
                        break;
                    case KW_NODO:
                        resultado += "  <Reservada nodo>\t" + lexeme + "\n";
                        break;
                    case KW_SENSOR:
                        resultado += "  <Reservada sensor>\t" + lexeme + "\n";
                        break;
                    case KW_VALVULA:
                        resultado += "  <Reservada valvula>\t" + lexeme + "\n";
                        break;
                    case KW_COMPUERTA:
                        resultado += "  <Reservada compuerta>\t" + lexeme + "\n";
                        break;
                    case KW_REGLA:
                        resultado += "  <Reservada regla>\t" + lexeme + "\n";
                        break;
                    case KW_CUANDO:
                        resultado += "  <Reservada cuando>\t" + lexeme + "\n";
                        break;
                    case KW_ENTONCES:
                        resultado += "  <Reservada entonces>\t" + lexeme + "\n";
                        break;
                    case KW_ALERTA:
                        resultado += "  <Reservada alerta>\t" + lexeme + "\n";
                        break;
                    case KW_INCIDENTE:
                        resultado += "  <Reservada incidente>\t" + lexeme + "\n";
                        break;
                    case KW_ACTIVAR:
                        resultado += "  <Reservada activar>\t" + lexeme + "\n";
                        break;
                    case KW_DESACTIVAR:
                        resultado += "  <Reservada desactivar>\t" + lexeme + "\n";
                        break;
                    case KW_REPORTE:
                        resultado += "  <Reservada reporte>\t" + lexeme + "\n";
                        break;
                    case KW_FIN:
                        resultado += "  <Reservada fin>\t" + lexeme + "\n";
                        break;
                    case TIPO_PRESION:
                        resultado += "  <Tipo presi?n>\t\t" + lexeme + "\n";
                        break;
                    case TIPO_CAUDAL:
                        resultado += "  <Tipo caudal>\t\t" + lexeme + "\n";
                        break;
                    case TIPO_TURBIDEZ:
                        resultado += "  <Tipo turbidez>\t\t" + lexeme + "\n";
                        break;
                    case TIPO_GAS:
                        resultado += "  <Tipo gas>\t\t" + lexeme + "\n";
                        break;
                    case TIPO_ACUSTICO:
                        resultado += "  <Tipo ac?stico>\t\t" + lexeme + "\n";
                        break;
                    case TIPO_PIEZOELECTRICO:
                        resultado += "  <Tipo piezoel?ctrico>\t" + lexeme + "\n";
                        break;
                    case OP_LOGICO_Y:
                        resultado += "  <Operador l?gico Y>\t" + lexeme + "\n";
                        break;
                    case OP_LOGICO_O:
                        resultado += "  <Operador l?gico O>\t" + lexeme + "\n";
                        break;
                    case OP_LOGICO_NO:
                        resultado += "  <Operador l?gico NO>\t" + lexeme + "\n";
                        break;
                    case ID:
                        resultado += "  <Identificador>\t\t" + lexeme + "\n";
                        break;
                    case NUM_ENTERO:
                        resultado += "  <Entero>\t\t" + lexeme + "\n";
                        break;
                    case NUM_REAL:
                        resultado += "  <Real>\t\t" + lexeme + "\n";
                        break;
                    case CADENA:
                        resultado += "  <Cadena>\t\t" + lexeme + "\n";
                        break;
                    case OP_ASIGNACION:
                        resultado += "  <Operador asignación>\t" + lexeme + "\n";
                        break;
                    case OP_MAYOR:
                        resultado += "  <Operador mayor>\t" + lexeme + "\n";
                        break;
                    case OP_MENOR:
                        resultado += "  <Operador menor>\t" + lexeme + "\n";
                        break;
                    case OP_MAYOR_IGUAL:
                        resultado += "  <Operador mayor o igual>\t" + lexeme + "\n";
                        break;
                    case OP_MENOR_IGUAL:
                        resultado += "  <Operador menor o igual>\t" + lexeme + "\n";
                        break;
                    case OP_IGUAL:
                        resultado += "  <Operador igual>\t" + lexeme + "\n";
                        break;
                    case OP_DIFERENTE:
                        resultado += "  <Operador diferente>\t" + lexeme + "\n";
                        break;
                    case OP_SUMA:
                        resultado += "  <Operador suma>\t" + lexeme + "\n";
                        break;
                    case OP_RESTA:
                        resultado += "  <Operador resta>\t" + lexeme + "\n";
                        break;
                    case OP_MULTIPLICACION:
                        resultado += "  <Operador multiplicaci?n>\t" + lexeme + "\n";
                        break;
                    case OP_DIVISION:
                        resultado += "  <Operador divisi?n>\t" + lexeme + "\n";
                        break;
                    case DEL_LLAVE_ABRE:
                        resultado += "  <Llave de apertura>\t" + lexeme + "\n";
                        break;
                    case DEL_LLAVE_CIERRA:
                        resultado += "  <Llave de cierre>\t" + lexeme + "\n";
                        break;
                    case DEL_PARENTESIS_ABRE:
                        resultado += "  <Par?ntesis de apertura>\t" + lexeme + "\n";
                        break;
                    case DEL_PARENTESIS_CIERRA:
                        resultado += "  <Par?ntesis de cierre>\t" + lexeme + "\n";
                        break;
                    case DEL_PUNTO_COMA:
                        resultado += "  <Punto y coma>\t" + lexeme + "\n";
                        break;
                    case DEL_DOS_PUNTOS:
                        resultado += "  <Dos puntos>\t\t" + lexeme + "\n";
                        break;
                    case DEL_COMA:
                        resultado += "  <Coma>\t\t" + lexeme + "\n";
                        break;
                    case ERROR:
                        // El lexer puede devolver ERROR con o sin objeto ErrorHYDRO detallado.
                        if (errorLexico != null) {
                            errores.add(errorLexico);
                            messages.add(aMensajeDiagnostico("Léxico", errorLexico));
                            resultado += "  <Error léxico>\t\t" + lexeme + " (" + errorLexico.getCodigo() + ")\n";
                        } else {
                            ErrorHYDRO err = new ErrorHYDRO("ERR_LEX_01", "Carácter no reconocido", 0, 0, lexeme);
                            errores.add(err);
                            messages.add(aMensajeDiagnostico("Léxico", err));
                            resultado += "  <Error léxico>\t\t" + lexeme + "\n";
                        }
                        break;
                    default:
                        resultado += "  <" + token + ">\t\t" + lexeme + "\n";
                        break;
                }
            }
        } catch (Exception ex) {
            // Error al inicializar/reflejar el lexer: se reporta como error léxico.
            Throwable cause = (ex.getCause() != null) ? ex.getCause() : ex;
            ErrorHYDRO err = new ErrorHYDRO("ERR_LEX_01", "Error al inicializar analizador léxico", 0, 0, "");
            errores.add(err);
            messages.add(aMensajeDiagnostico("Léxico", err));
            Principal.erroresLexicos = true;
            String output = "L?NEA 1\t\tS?MBOLO\n  <Error léxico>\t\t" + textoSeguro(cause.getMessage() != null ? cause.getMessage() : cause.toString()) + "\n" + construirTextoErroresLexicos(errores);
            return new ResultadoLexico(output, Collections.unmodifiableList(errores), Collections.unmodifiableList(messages), true);
        }
    }

    /**
     * Ejecuta el análisis sintáctico si no hay errores léxicos.
     * Reutiliza el parser CUP existente y devuelve el AST o el error detectado.
     *
     * @param source código fuente HYDRO
     * @param lexicalResult resultado léxico previo
     * @return resultado sintáctico
     */
    public ResultadoSintactico analizarSintactico(String source, ResultadoLexico lexicalResult) {
        if (lexicalResult != null && lexicalResult.hasErrors()) {
            String msg = "Errores léxicos detectados; análisis sintáctico no ejecutado.\n" + construirTextoErroresLexicos(lexicalResult.getErrors());
            return new ResultadoSintactico(false, true, msg, null, null, Collections.<MensajeDiagnostico>emptyList());
        }

        Sintax s = new Sintax(new LexerCup(new StringReader(source)));
        try {
            s.parse();
            if (s.errorSintactico == null) {
                return new ResultadoSintactico(true, false, "Análisis sintáctico realizado correctamente.", null, s.programaAST, Collections.<MensajeDiagnostico>emptyList());
            }
            ErrorHYDRO e = s.errorSintactico;
            ArrayList<MensajeDiagnostico> messages = new ArrayList<MensajeDiagnostico>();
            messages.add(aMensajeDiagnostico("Sintáctico", e));
            return new ResultadoSintactico(false, false, formatearErrorSintactico(e), e, null, Collections.unmodifiableList(messages));
        } catch (Exception ex) {
            // CUP puede lanzar excepci?n después de registrar el error sintáctico.
            if (s.errorSintactico != null) {
                ErrorHYDRO e = s.errorSintactico;
                ArrayList<MensajeDiagnostico> messages = new ArrayList<MensajeDiagnostico>();
                messages.add(aMensajeDiagnostico("Sintáctico", e));
                return new ResultadoSintactico(false, false, formatearErrorSintactico(e), e, null, Collections.unmodifiableList(messages));
            }
            String detail = (ex.getMessage() != null ? ex.getMessage() : "inesperado");
            String msg = "Error de sintaxis: " + detail;
            ErrorHYDRO e = new ErrorHYDRO("SIN_01", "Error de sintaxis: " + detail, -1, -1, "#");
            ArrayList<MensajeDiagnostico> messages = new ArrayList<MensajeDiagnostico>();
            messages.add(aMensajeDiagnostico("Sintáctico", e));
            return new ResultadoSintactico(false, false, msg, e, null, Collections.unmodifiableList(messages));
        }
    }

    /**
     * Construye el texto de resumen para una lista de errores léxicos.
     */
    public static String construirTextoErroresLexicos(List<ErrorHYDRO> errores) {
        StringBuilder err = new StringBuilder();
        err.append("Errores léxicos detectados:\n");
        for (ErrorHYDRO e : errores) {
            err.append("[")
               .append(e.getCodigo())
               .append("] Línea ")
               .append(e.getLinea() + 1)
               .append(", Columna ")
               .append(e.getColumna() + 1)
               .append(": ")
               .append(e.getMensaje())
               .append(" (lexema: ")
               .append(e.getLexema())
               .append(")\n");
        }
        return err.toString();
    }

    /**
     * Da formato legible a un error sintáctico para la pestaña/mensajes.
     */
    public static String formatearErrorSintactico(ErrorHYDRO e) {
        String linea = (e.getLinea() >= 0) ? String.valueOf(e.getLinea() + 1) : "?";
        String columna = (e.getColumna() >= 0) ? String.valueOf(e.getColumna() + 1) : "?";
        String lexema = (e.getLexema() == null || e.getLexema().isEmpty()) ? "EOF" : e.getLexema();
        return "[" + e.getCodigo() + "] Línea " + linea + ", Columna " + columna
                + ": " + e.getMensaje() + " (lexema: " + lexema + ")";
    }

    /**
     * Convierte un {@link ErrorHYDRO} al modelo de mensaje usado por la UI.
     */
    public static MensajeDiagnostico aMensajeDiagnostico(String tipo, ErrorHYDRO e) {
        String lexema = e.getLexema();
        if (lexema == null) {
            lexema = "";
        }
        return new MensajeDiagnostico(tipo, textoSeguro(e.getCodigo()), e.getLinea(), e.getColumna(), textoSeguro(e.getMensaje()), lexema);
    }

    /** Devuelve cadena vac?a cuando el valor es nulo (evita null en la UI). */
    private static String textoSeguro(String s) {
        return s == null ? "" : s;
    }
}
