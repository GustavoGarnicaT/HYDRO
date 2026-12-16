package codigo.ide;

import codigo.ErrorHYDRO;
import codigo.Principal;
import codigo.SintaxConDiagnosticos;
import codigo.Tokens;
import codigo.sym;
import codigo.ast.Programa;
import codigo.ide.derivacion.ArbolDerivacion;
import codigo.ide.derivacion.ParserDerivacionHydro;
import java.io.Reader;
import java.io.StringReader;
import java.lang.reflect.Constructor;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * Controlador que conecta la IDE con el compilador HYDRO existente.
 * Ejecuta el análisis léxico y sintáctico reutilizando Lexer/LexerCup/Sintax
 * sin duplicar la lógica del compilador.
 */
public class ControladorCompiladorHydro {

    /**
     * Token reconocido por el analizador léxico, con su categoría y posición.
     * La línea y la columna se conservan en base 0 (convención interna del
     * compilador); la interfaz las presenta en base 1.
     */
    public static class TokenAnalizado {
        /** Texto exacto reconocido por el lexer. */
        private final String lexema;
        /** Categoría léxica real definida en {@link Tokens}. */
        private final Tokens tipo;
        /** Línea de inicio (base 0 interna). */
        private final int linea;
        /** Columna de inicio (base 0 interna). */
        private final int columna;

        /**
         * Crea un token analizado.
         *
         * @param lexema texto reconocido
         * @param tipo categoría léxica
         * @param linea línea de inicio (base 0)
         * @param columna columna de inicio (base 0)
         */
        public TokenAnalizado(String lexema, Tokens tipo, int linea, int columna) {
            this.lexema = lexema;
            this.tipo = tipo;
            this.linea = linea;
            this.columna = columna;
        }

        /** @return texto reconocido */
        public String getLexema() { return lexema; }
        /** @return categoría léxica */
        public Tokens getToken() { return tipo; }
        /** @return nombre real de la categoría léxica */
        public String getTipo() { return tipo != null ? tipo.name() : ""; }
        /** @return línea de inicio (base 0) */
        public int getLinea() { return linea; }
        /** @return columna de inicio (base 0) */
        public int getColumna() { return columna; }
    }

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
     * Contiene tokens válidos, errores y el texto mostrado en la pestaña de análisis.
     */
    public static class ResultadoLexico {
        private final String outputText;
        private final List<ErrorHYDRO> errors;
        private final List<MensajeDiagnostico> messages;
        private final List<TokenAnalizado> tokens;
        private final boolean hasErrors;

        /**
         * Crea el resultado del análisis léxico.
         */
        public ResultadoLexico(String outputText, List<ErrorHYDRO> errors,
                List<MensajeDiagnostico> messages, List<TokenAnalizado> tokens, boolean hasErrors) {
            this.outputText = outputText;
            this.errors = errors;
            this.messages = messages;
            this.tokens = tokens;
            this.hasErrors = hasErrors;
        }

        /** @return texto formateado del análisis léxico */
        public String getOutputText() { return outputText; }
        /** @return lista de errores léxicos */
        public List<ErrorHYDRO> getErrors() { return errors; }
        /** @return mensajes adaptados para la UI */
        public List<MensajeDiagnostico> getMessages() { return messages; }
        /** @return tokens válidos reconocidos, en orden de aparición */
        public List<TokenAnalizado> getTokens() { return tokens; }
        /** @return {@code true} si hubo errores léxicos */
        public boolean hasErrors() { return hasErrors; }
    }

    /**
     * Resultado del análisis sintáctico.
     * Indica éxito, bloqueo por errores léxicos, mensaje, error y AST.
     */
    public static class ResultadoSintactico {
        private final boolean success;
        private final boolean blockedByLexicalErrors;
        private final String message;
        private final ErrorHYDRO error;
        private final List<ErrorHYDRO> errors;
        private final Programa ast;
        private final List<MensajeDiagnostico> messages;
        private final ArbolDerivacion derivacion;

        /**
         * Crea el resultado del análisis sintáctico.
         */
        public ResultadoSintactico(boolean success, boolean blockedByLexicalErrors, String message,
                ErrorHYDRO error, List<ErrorHYDRO> errors, Programa ast, List<MensajeDiagnostico> messages) {
            this(success, blockedByLexicalErrors, message, error, errors, ast, messages, null);
        }

        /**
         * Crea el resultado del análisis sintáctico incluyendo el árbol de derivación.
         */
        public ResultadoSintactico(boolean success, boolean blockedByLexicalErrors, String message,
                ErrorHYDRO error, List<ErrorHYDRO> errors, Programa ast, List<MensajeDiagnostico> messages,
                ArbolDerivacion derivacion) {
            this.success = success;
            this.blockedByLexicalErrors = blockedByLexicalErrors;
            this.message = message;
            this.error = error;
            this.errors = errors;
            this.ast = ast;
            this.messages = messages;
            this.derivacion = derivacion;
        }

        /** @return {@code true} si el análisis sintáctico fue correcto */
        public boolean isSuccess() { return success; }
        /** @return {@code true} si se bloqueó por errores léxicos previos */
        public boolean isBlockedByLexicalErrors() { return blockedByLexicalErrors; }
        /** @return mensaje de resultado para la UI */
        public String getMessage() { return message; }
        /** @return error sintáctico (si existe) */
        public ErrorHYDRO getError() { return error; }
        /** @return diagnósticos léxicos y sintácticos, ordenados por fuente. */
        public List<ErrorHYDRO> getErrors() { return errors; }
        /** @return AST generado (si hubo éxito) */
        public Programa getAst() { return ast; }
        /** @return mensajes adaptados para la UI */
        public List<MensajeDiagnostico> getMessages() { return messages; }
        /** @return árbol de derivación real capturado desde CUP */
        public ArbolDerivacion getDerivacion() { return derivacion; }
    }

    /**
     * Ejecuta el análisis léxico del código fuente.
     * Reutiliza el lexer existente y recoge tokens válidos y errores por separado.
     *
     * @param source código fuente HYDRO
     * @return resultado léxico con tokens, errores y texto de detalle
     */
    public ResultadoLexico analizarLexico(String source) {
        Principal.erroresLexicos = false;
        ArrayList<ErrorHYDRO> errores = new ArrayList<ErrorHYDRO>();
        ArrayList<MensajeDiagnostico> messages = new ArrayList<MensajeDiagnostico>();
        ArrayList<TokenAnalizado> tokens = new ArrayList<TokenAnalizado>();
        Set<String> clavesError = new HashSet<String>();
        String resultado = "LÍNEA 1\t\tSÍMBOLO\n";

        try {
            // Carga y ejecución del lexer por reflexión para conservar la clase existente.
            Class<?> lexerClass = Class.forName("codigo.Lexer");
            Constructor<?> ctor = lexerClass.getDeclaredConstructor(Reader.class);
            ctor.setAccessible(true);
            Object lexer = ctor.newInstance(new StringReader(source));
            Method yylex = lexerClass.getDeclaredMethod("yylex");
            yylex.setAccessible(true);
            Field lexemeField = lexerClass.getDeclaredField("lexeme");
            Field errorLexicoField = lexerClass.getDeclaredField("errorLexico");
            Field lineaField = lexerClass.getDeclaredField("yyline");
            Field columnaField = lexerClass.getDeclaredField("yycolumn");
            lexemeField.setAccessible(true);
            errorLexicoField.setAccessible(true);
            lineaField.setAccessible(true);
            columnaField.setAccessible(true);

            while (true) {
                Tokens token;
                try {
                    token = (Tokens) yylex.invoke(lexer);
                } catch (Exception ex) {
                    Throwable cause = (ex.getCause() != null) ? ex.getCause() : ex;
                    ErrorHYDRO err = new ErrorHYDRO("ERR_LEX_01", "Error al leer la entrada léxica", 0, 0, "");
                    registrarErrorLexico(err, errores, messages, clavesError);
                    Principal.erroresLexicos = true;
                    resultado += "  <Error léxico>\t\t" + textoSeguro(cause.getMessage() != null ? cause.getMessage() : cause.toString()) + "\n";
                    String output = resultado + construirTextoErroresLexicos(errores);
                    return new ResultadoLexico(output, Collections.unmodifiableList(errores),
                            Collections.unmodifiableList(messages), Collections.unmodifiableList(tokens), true);
                }

                // Fin de archivo: no hay más tokens.
                if (token == null) {
                    String output = resultado;
                    if (!errores.isEmpty()) {
                        Principal.erroresLexicos = true;
                        output = resultado + construirTextoErroresLexicos(errores);
                    }
                    return new ResultadoLexico(output, Collections.unmodifiableList(errores),
                            Collections.unmodifiableList(messages), Collections.unmodifiableList(tokens), !errores.isEmpty());
                }

                String lexeme = textoSeguro((String) lexemeField.get(lexer));
                ErrorHYDRO errorLexico = (ErrorHYDRO) errorLexicoField.get(lexer);
                int linea = lineaField.getInt(lexer);
                int columna = columnaField.getInt(lexer);

                // Un token de error nunca se presenta como token válido.
                if (token == Tokens.ERROR) {
                    ErrorHYDRO err = (errorLexico != null)
                            ? errorLexico
                            : new ErrorHYDRO("ERR_LEX_01", "Carácter no reconocido", linea, columna, lexeme);
                    registrarErrorLexico(err, errores, messages, clavesError);
                    resultado += "  <Error léxico>\t\t" + lexeme + " (" + err.getCodigo() + ")\n";
                    continue;
                }

                // Algunos errores recuperables (por ejemplo "12.") devuelven un token
                // numérico acompañado de un ErrorHYDRO. Se mantienen separados de los
                // tokens válidos para no presentar lexemas inválidos como reconocidos.
                if (errorLexico != null) {
                    registrarErrorLexico(errorLexico, errores, messages, clavesError);
                    resultado += "  <Error léxico>\t\t" + lexeme + " (" + errorLexico.getCodigo() + ")\n";
                    continue;
                }

                tokens.add(new TokenAnalizado(lexeme, token, linea, columna));
                resultado += formatearToken(token, lexeme);
            }
        } catch (Exception ex) {
            // Error al inicializar/reflejar el lexer: se reporta como error léxico.
            Throwable cause = (ex.getCause() != null) ? ex.getCause() : ex;
            ErrorHYDRO err = new ErrorHYDRO("ERR_LEX_01", "Error al inicializar el analizador léxico", 0, 0, "");
            registrarErrorLexico(err, errores, messages, clavesError);
            Principal.erroresLexicos = true;
            String output = "LÍNEA 1\t\tSÍMBOLO\n  <Error léxico>\t\t"
                    + textoSeguro(cause.getMessage() != null ? cause.getMessage() : cause.toString())
                    + "\n" + construirTextoErroresLexicos(errores);
            return new ResultadoLexico(output, Collections.unmodifiableList(errores),
                    Collections.unmodifiableList(messages), Collections.unmodifiableList(tokens), true);
        }
    }

    /**
     * Registra un error léxico sin duplicar entradas idénticas.
     */
    private static void registrarErrorLexico(ErrorHYDRO err, List<ErrorHYDRO> errores,
            List<MensajeDiagnostico> messages, Set<String> clavesError) {
        if (err == null) {
            return;
        }
        String clave = textoSeguro(err.getCodigo()) + "\u0000"
                + err.getLinea() + "\u0000"
                + err.getColumna() + "\u0000"
                + textoSeguro(err.getLexema()) + "\u0000"
                + textoSeguro(err.getMensaje());
        if (clavesError.add(clave)) {
            errores.add(err);
            messages.add(aMensajeDiagnostico("Léxico", err));
        }
    }

    /**
     * Ejecuta CUP incluso si el análisis léxico encontró errores. El scanner
     * filtrado omite esos fragmentos ya diagnosticados para que no se etiqueten
     * como errores sintácticos.
     *
     * @param source código fuente HYDRO
     * @param lexicalResult resultado léxico previo
     * @return resultado sintáctico
     */
    public ResultadoSintactico analizarSintactico(String source, ResultadoLexico lexicalResult) {
        List<ErrorHYDRO> erroresLexicos = lexicalResult != null
                ? lexicalResult.getErrors() : Collections.<ErrorHYDRO>emptyList();
        List<TokenAnalizado> tokens = lexicalResult != null
                ? lexicalResult.getTokens() : Collections.<TokenAnalizado>emptyList();
        ParserDerivacionHydro s = new ParserDerivacionHydro(
                new ScannerTokensHydro(tokens, source, erroresLexicos), erroresLexicos);
        Exception fallo = null;
        try {
            s.parse();
        } catch (Exception ex) {
            fallo = ex;
        }

        ArrayList<ErrorHYDRO> sintacticos = new ArrayList<ErrorHYDRO>();
        for (SintaxConDiagnosticos.ContextoError contexto : s.getErrores()) {
            sintacticos.add(enriquecerConSugerencia(contexto));
        }
        if (fallo != null && sintacticos.isEmpty()) {
            String detalle = fallo.getMessage() != null ? fallo.getMessage() : "inesperado";
            sintacticos.add(new ErrorHYDRO("SIN_01", "Error de sintaxis: " + detalle, -1, -1, "#"));
        }

        ArrayList<DiagnosticoInterno> todos = new ArrayList<DiagnosticoInterno>();
        for (ErrorHYDRO e : erroresLexicos) todos.add(new DiagnosticoInterno("Léxico", e));
        for (ErrorHYDRO e : sintacticos) todos.add(new DiagnosticoInterno("Sintáctico", e));
        Collections.sort(todos);
        deduplicar(todos);

        ArrayList<ErrorHYDRO> errores = new ArrayList<ErrorHYDRO>();
        ArrayList<MensajeDiagnostico> mensajes = new ArrayList<MensajeDiagnostico>();
        ErrorHYDRO primeroSintactico = null;
        for (DiagnosticoInterno d : todos) {
            errores.add(d.error);
            mensajes.add(aMensajeDiagnostico(d.tipo, d.error));
            if (primeroSintactico == null && "Sintáctico".equals(d.tipo)) primeroSintactico = d.error;
        }
        boolean exito = errores.isEmpty() && s.programaAST != null;
        String mensaje = exito ? "Análisis sintáctico realizado correctamente."
                : construirTextoDiagnosticos(todos);
        ArbolDerivacion derivacion = s.getArbolDerivacion(erroresLexicos != null && !erroresLexicos.isEmpty());
        return new ResultadoSintactico(exito, false, mensaje, primeroSintactico,
                Collections.unmodifiableList(errores), exito ? s.programaAST : null,
                Collections.unmodifiableList(mensajes), derivacion);
    }

    /** Conserva SIN_01 y su posición, añadiendo una ayuda solo con evidencia CUP. */
    private static ErrorHYDRO enriquecerConSugerencia(SintaxConDiagnosticos.ContextoError contexto) {
        if (contexto != null && contexto.isFaltaPuntoComa()) {
            return errorFaltaPuntoComa(contexto.getSimbolo());
        }
        ErrorHYDRO faltaPuntoComa = diagnosticoFaltaPuntoComa(contexto);
        if (faltaPuntoComa != null) {
            return faltaPuntoComa;
        }
        if (contexto == null || contexto.getTerminalInesperado() != sym.ID) {
            return traducirTokenInesperado(errorDe(contexto));
        }
        ErrorHYDRO error = errorDe(contexto);
        if (error == null) {
            return null;
        }
        String sugerencia = SugeridorReservadasHydro.sugerir(error.getLexema(), contexto.getTerminalesEsperados());
        if (sugerencia == null) {
            return traducirTokenInesperado(error);
        }
        String mensaje = "Identificador inesperado \"" + error.getLexema()
                + "\". ¿Quisiste escribir \"" + sugerencia + "\"?";
        return new ErrorHYDRO(error.getCodigo(), mensaje, error.getLinea(), error.getColumna(), error.getLexema());
    }

    private static ErrorHYDRO errorFaltaPuntoComa(java_cup.runtime.Symbol posicion) {
        if (posicion == null) return null;
        return new ErrorHYDRO("SIN_01", "Falta ';' al final de la declaración.",
                posicion.left, posicion.right, ";");
    }

    /**
     * CUP informa la siguiente declaración, no el carácter ausente. Cuando el
     * estado esperaba ';' y el último terminal permite ubicar su final, se
     * publica un diagnóstico de inserción en esa posición exacta.
     */
    private static ErrorHYDRO diagnosticoFaltaPuntoComa(SintaxConDiagnosticos.ContextoError contexto) {
        if (contexto == null
                || !contexto.getTerminalesEsperados().contains(Integer.valueOf(sym.DEL_PUNTO_COMA))) {
            return null;
        }
        java_cup.runtime.Symbol previo = contexto.getUltimoTerminalAceptado();
        if (previo == null || previo.left < 0 || previo.right < 0 || previo.value == null
                || !esFinalDeclaracion(previo.sym)) {
            return null;
        }
        // En la forma recuperada "ID ID error" (posible palabra reservada mal
        // escrita) seguida de '{', insertar ';' no corrige nada: la llave inicia
        // el bloque de la construcción real, por ejemplo REGLAA r { ... }.
        // Fuera de ese caso se conserva la falta de ';' habitual.
        java_cup.runtime.Symbol inesperado = contexto.getSimbolo();
        if (contexto.isPosiblePalabraReservadaMalEscrita() && inesperado != null
                && inesperado.sym == sym.DEL_LLAVE_ABRE) {
            return null;
        }
        String lexemaPrevio = previo.value.toString();
        if (lexemaPrevio.isEmpty()) return null;
        return new ErrorHYDRO("SIN_01", "Falta ';' al final de la declaración.",
                previo.left, previo.right + lexemaPrevio.length(), ";");
    }

    private static boolean esFinalDeclaracion(int terminal) {
        return terminal == sym.ID || terminal == sym.TIPO_PRESION || terminal == sym.TIPO_CAUDAL
                || terminal == sym.TIPO_TURBIDEZ || terminal == sym.TIPO_GAS
                || terminal == sym.TIPO_ACUSTICO || terminal == sym.TIPO_PIEZOELECTRICO
                || terminal == sym.CADENA || terminal == sym.NUM_ENTERO
                || terminal == sym.NUM_REAL || terminal == sym.DEL_PARENTESIS_CIERRA;
    }

    /** Unifica el diagnóstico sintáctico visible sin alterar el error de CUP. */
    private static ErrorHYDRO traducirTokenInesperado(ErrorHYDRO error) {
        if (error == null || !"SIN_01".equals(error.getCodigo())) {
            return error;
        }
        String lexema = textoSeguro(error.getLexema());
        if (lexema.isEmpty()) {
            lexema = "EOF";
        }
        return new ErrorHYDRO(error.getCodigo(), "Token inesperado \"" + lexema + "\".",
                error.getLinea(), error.getColumna(), error.getLexema());
    }

    private static ErrorHYDRO errorDe(SintaxConDiagnosticos.ContextoError contexto) {
        if (contexto == null || contexto.getSimbolo() == null) return null;
        java_cup.runtime.Symbol s = contexto.getSimbolo();
        String lexema = s.value == null ? "EOF" : s.value.toString();
        return new ErrorHYDRO("SIN_01", "Token inesperado \"" + lexema + "\".", s.left, s.right, lexema);
    }

    private static final class DiagnosticoInterno implements Comparable<DiagnosticoInterno> {
        private final String tipo; private final ErrorHYDRO error;
        private DiagnosticoInterno(String tipo, ErrorHYDRO error) { this.tipo = tipo; this.error = error; }
        @Override public int compareTo(DiagnosticoInterno otro) {
            int l1 = error.getLinea() < 0 ? Integer.MAX_VALUE : error.getLinea();
            int l2 = otro.error.getLinea() < 0 ? Integer.MAX_VALUE : otro.error.getLinea();
            if (l1 != l2) return l1 - l2;
            int c1 = error.getColumna() < 0 ? Integer.MAX_VALUE : error.getColumna();
            int c2 = otro.error.getColumna() < 0 ? Integer.MAX_VALUE : otro.error.getColumna();
            if (c1 != c2) return c1 - c2;
            return "Léxico".equals(tipo) == "Léxico".equals(otro.tipo) ? 0 : ("Léxico".equals(tipo) ? -1 : 1);
        }
    }

    private static void deduplicar(List<DiagnosticoInterno> diagnosticos) {
        Set<String> vistos = new HashSet<String>();
        for (java.util.Iterator<DiagnosticoInterno> i = diagnosticos.iterator(); i.hasNext();) {
            DiagnosticoInterno d = i.next();
            String clave = d.tipo + "\u0000" + d.error.getCodigo() + "\u0000" + d.error.getLinea()
                    + "\u0000" + d.error.getColumna() + "\u0000" + d.error.getLexema();
            if (!vistos.add(clave)) i.remove();
        }
    }

    private static String construirTextoDiagnosticos(List<DiagnosticoInterno> diagnosticos) {
        StringBuilder texto = new StringBuilder("Diagnósticos detectados:\n");
        for (DiagnosticoInterno d : diagnosticos) {
            texto.append("[").append(d.tipo).append(" ").append(d.error.getCodigo()).append("] Línea ")
                    .append(d.error.getLinea() >= 0 ? d.error.getLinea() + 1 : "?").append(", Columna ")
                    .append(d.error.getColumna() >= 0 ? d.error.getColumna() + 1 : "?").append(": ")
                    .append(d.error.getMensaje()).append("\n");
        }
        return texto.toString();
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
        return new MensajeDiagnostico(tipo, textoSeguro(e.getCodigo()), e.getLinea(), e.getColumna(),
                textoSeguro(e.getMensaje()), lexema);
    }
    
    public static String descripcionAccionLexica(Tokens token) {
    switch (token) {
        case KW_HYDRO: return "Reservada HYDRO";
        case KW_ZONA: return "Reservada ZONA";
        case KW_TUBERIA: return "Reservada TUBERIA";
        case KW_NODO: return "Reservada NODO";
        case KW_SENSOR: return "Reservada SENSOR";
        case KW_VALVULA: return "Reservada VALVULA";
        case KW_COMPUERTA: return "Reservada COMPUERTA";
        case KW_REGLA: return "Reservada REGLA";
        case KW_CUANDO: return "Reservada CUANDO";
        case KW_ENTONCES: return "Reservada ENTONCES";
        case KW_ALERTA: return "Reservada ALERTA";
        case KW_INCIDENTE: return "Reservada INCIDENTE";
        case KW_ACTIVAR: return "Reservada ACTIVAR";
        case KW_DESACTIVAR: return "Reservada DESACTIVAR";
        case KW_REPORTE: return "Reservada REPORTE";
        case KW_FIN: return "Reservada FIN";
        case TIPO_PRESION: return "Tipo de sensor PRESION";
        case TIPO_CAUDAL: return "Tipo de sensor CAUDAL";
        case TIPO_TURBIDEZ: return "Tipo de sensor TURBIDEZ";
        case TIPO_GAS: return "Tipo de sensor GAS";
        case TIPO_ACUSTICO: return "Tipo de sensor ACUSTICO";
        case TIPO_PIEZOELECTRICO: return "Tipo de sensor PIEZOELECTRICO";
        case OP_LOGICO_Y: return "Operador lógico Y";
        case OP_LOGICO_O: return "Operador lógico O";
        case OP_LOGICO_NO: return "Operador lógico NO";
        case ID: return "Identificador";
        case NUM_ENTERO: return "Número entero";
        case NUM_REAL: return "Número real";
        case CADENA: return "Cadena";
        case OP_ASIGNACION: return "Operador asignación";
        case OP_MAYOR: return "Operador mayor";
        case OP_MENOR: return "Operador menor";
        case OP_MAYOR_IGUAL: return "Operador mayor o igual";
        case OP_MENOR_IGUAL: return "Operador menor o igual";
        case OP_IGUAL: return "Operador igual";
        case OP_DIFERENTE: return "Operador diferente";
        case OP_SUMA: return "Operador suma";
        case OP_RESTA: return "Operador resta";
        case OP_MULTIPLICACION: return "Operador multiplicación";
        case OP_DIVISION: return "Operador división";
        case DEL_LLAVE_ABRE: return "Llave de apertura";
        case DEL_LLAVE_CIERRA: return "Llave de cierre";
        case DEL_PARENTESIS_ABRE: return "Paréntesis de apertura";
        case DEL_PARENTESIS_CIERRA: return "Paréntesis de cierre";
        case DEL_PUNTO_COMA: return "Punto y coma";
        case DEL_DOS_PUNTOS: return "Dos puntos";
        case DEL_COMA: return "Coma";
        case ERROR: return "Error léxico";
        default: return token.name();
    }
}

    /**
     * Devuelve una descripción legible para cada categoría léxica.
     * Se usa únicamente en la pestaña de análisis léxico; la tabla de tokens
     * muestra el nombre real de la categoría definida en {@link Tokens}.
     */
    private static String formatearToken(Tokens token, String lexema) {
        String descripcion = descripcionAccionLexica(token);
        /*
        String descripcion;
        switch (token) {
            case KW_HYDRO:
                descripcion = "Reservada HYDRO";
                break;
            case KW_ZONA:
                descripcion = "Reservada ZONA";
                break;
            case KW_TUBERIA:
                descripcion = "Reservada TUBERIA";
                break;
            case KW_NODO:
                descripcion = "Reservada NODO";
                break;
            case KW_SENSOR:
                descripcion = "Reservada SENSOR";
                break;
            case KW_VALVULA:
                descripcion = "Reservada VALVULA";
                break;
            case KW_COMPUERTA:
                descripcion = "Reservada COMPUERTA";
                break;
            case KW_REGLA:
                descripcion = "Reservada REGLA";
                break;
            case KW_CUANDO:
                descripcion = "Reservada CUANDO";
                break;
            case KW_ENTONCES:
                descripcion = "Reservada ENTONCES";
                break;
            case KW_ALERTA:
                descripcion = "Reservada ALERTA";
                break;
            case KW_INCIDENTE:
                descripcion = "Reservada INCIDENTE";
                break;
            case KW_ACTIVAR:
                descripcion = "Reservada ACTIVAR";
                break;
            case KW_DESACTIVAR:
                descripcion = "Reservada DESACTIVAR";
                break;
            case KW_REPORTE:
                descripcion = "Reservada REPORTE";
                break;
            case KW_FIN:
                descripcion = "Reservada FIN";
                break;
            case TIPO_PRESION:
                descripcion = "Tipo de sensor PRESION";
                break;
            case TIPO_CAUDAL:
                descripcion = "Tipo de sensor CAUDAL";
                break;
            case TIPO_TURBIDEZ:
                descripcion = "Tipo de sensor TURBIDEZ";
                break;
            case TIPO_GAS:
                descripcion = "Tipo de sensor GAS";
                break;
            case TIPO_ACUSTICO:
                descripcion = "Tipo de sensor ACUSTICO";
                break;
            case TIPO_PIEZOELECTRICO:
                descripcion = "Tipo de sensor PIEZOELECTRICO";
                break;
            case OP_LOGICO_Y:
                descripcion = "Operador lógico Y";
                break;
            case OP_LOGICO_O:
                descripcion = "Operador lógico O";
                break;
            case OP_LOGICO_NO:
                descripcion = "Operador lógico NO";
                break;
            case ID:
                descripcion = "Identificador";
                break;
            case NUM_ENTERO:
                descripcion = "Número entero";
                break;
            case NUM_REAL:
                descripcion = "Número real";
                break;
            case CADENA:
                descripcion = "Cadena";
                break;
            case OP_ASIGNACION:
                descripcion = "Operador asignación";
                break;
            case OP_MAYOR:
                descripcion = "Operador mayor";
                break;
            case OP_MENOR:
                descripcion = "Operador menor";
                break;
            case OP_MAYOR_IGUAL:
                descripcion = "Operador mayor o igual";
                break;
            case OP_MENOR_IGUAL:
                descripcion = "Operador menor o igual";
                break;
            case OP_IGUAL:
                descripcion = "Operador igual";
                break;
            case OP_DIFERENTE:
                descripcion = "Operador diferente";
                break;
            case OP_SUMA:
                descripcion = "Operador suma";
                break;
            case OP_RESTA:
                descripcion = "Operador resta";
                break;
            case OP_MULTIPLICACION:
                descripcion = "Operador multiplicación";
                break;
            case OP_DIVISION:
                descripcion = "Operador división";
                break;
            case DEL_LLAVE_ABRE:
                descripcion = "Llave de apertura";
                break;
            case DEL_LLAVE_CIERRA:
                descripcion = "Llave de cierre";
                break;
            case DEL_PARENTESIS_ABRE:
                descripcion = "Paréntesis de apertura";
                break;
            case DEL_PARENTESIS_CIERRA:
                descripcion = "Paréntesis de cierre";
                break;
            case DEL_PUNTO_COMA:
                descripcion = "Punto y coma";
                break;
            case DEL_DOS_PUNTOS:
                descripcion = "Dos puntos";
                break;
            case DEL_COMA:
                descripcion = "Coma";
                break;
            case ERROR:
                descripcion = "Error léxico";
                break;
            default:
                descripcion = token.name();
                break;
        }
        */
        return String.format("  <%-28s %s%n", descripcion, lexema);
    }

    /** Devuelve cadena vacía cuando el valor es nulo (evita null en la UI). */
    /**
     * Ejecuta el análisis semántico sobre un AST válido.
     * Solo debe invocarse cuando el análisis léxico/sintáctico fue exitoso
     * y existe un Programa no nulo.
     */
    public codigo.semantica.ResultadoSemantico analizarSemantico(codigo.ast.Programa programa) {
        return new codigo.semantica.AnalizadorSemantico().analizar(programa);
    }

    /**
     * Convierte errores semánticos al formato de diagnóstico de la UI.
     */
    public static List<MensajeDiagnostico> aMensajesSemanticos(List<ErrorHYDRO> erroresSemanticos) {
        List<MensajeDiagnostico> mensajes = new ArrayList<MensajeDiagnostico>();
        if (erroresSemanticos == null) {
            return mensajes;
        }
        for (ErrorHYDRO e : erroresSemanticos) {
            if (e != null) {
                mensajes.add(aMensajeDiagnostico("Sem\u00E1ntico", e));
            }
        }
        return mensajes;
    }

    private static String textoSeguro(String s) {
        return s == null ? "" : s;
    }
}
