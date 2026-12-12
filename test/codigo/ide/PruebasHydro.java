package codigo.ide;

import codigo.ErrorHYDRO;
import codigo.ast.Elemento;
import codigo.ast.Programa;
import codigo.ast.Regla;
import java.util.ArrayList;
import java.util.List;

/**
 * Pruebas funcionales del controlador del compilador HYDRO.
 * Verifica el flujo léxico/sintáctico, la tabla de tokens, la extracción de
 * símbolos desde el AST y los códigos de error léxico ERR_LEX_01..ERR_LEX_08.
 *
 * Ejecución:
 *   java -cp ... codigo.ide.PruebasHydro
 */
public class PruebasHydro {

    private static final List<String> fallos = new ArrayList<String>();
    private static int comprobaciones = 0;

    public static void main(String[] args) {
        try {
            probarA_ProgramaValidoBasico();
            probarB_ErrorLexico();
            probarC_ErrorSintactico();
            probarD_Declaraciones();
            probarE_CompilacionesRepetidas();
            probarP2_ProgramaCompleto();
            probarP4_FaltaPuntoYComa();
            probarMultiplesErroresLexicos();
            probarCodigosErrorLexico();
            probarSugerenciasReservadas();
            probarRecuperacionPanicMode();
            probarRecuperacionMixtaReportada();
        } catch (Throwable t) {
            fallos.add("Excepción no controlada: " + t);
            t.printStackTrace();
        }

        System.out.println();
        System.out.println("Comprobaciones: " + comprobaciones);
        if (fallos.isEmpty()) {
            System.out.println("RESULTADO: TODAS LAS PRUEBAS PASARON");
            return;
        }
        System.out.println("RESULTADO: " + fallos.size() + " FALLO(S)");
        for (String fallo : fallos) {
            System.out.println("  - " + fallo);
        }
        System.exit(1);
    }

    // ------------------------------------------------------------------
    // Test A: programa válido básico
    // ------------------------------------------------------------------
    private static void probarA_ProgramaValidoBasico() {
        String fuente = "HYDRO {\n    FIN;\n}\n";
        ControladorCompiladorHydro controlador = new ControladorCompiladorHydro();

        ControladorCompiladorHydro.ResultadoLexico lexico = controlador.analizarLexico(fuente);
        comprobar("A", !lexico.hasErrors(), "el programa básico no debe tener errores léxicos");
        comprobar("A", lexico.getErrors().isEmpty(), "la lista de errores léxicos debe estar vacía");
        comprobar("A", lexico.getTokens().size() == 5, "deben reconocerse 5 tokens (sin espacios)");
        comprobar("A", lexico.getOutputText().contains("HYDRO"), "la salida léxica debe incluir HYDRO");

        comprobarTokenLexema(lexico, 0, "KW_HYDRO", "HYDRO", 0, 0);
        comprobarTokenLexema(lexico, 1, "DEL_LLAVE_ABRE", "{", 0, 6);
        comprobarTokenLexema(lexico, 2, "KW_FIN", "FIN", 1, 4);
        comprobarTokenLexema(lexico, 3, "DEL_PUNTO_COMA", ";", 1, 7);
        comprobarTokenLexema(lexico, 4, "DEL_LLAVE_CIERRA", "}", 2, 0);

        ControladorCompiladorHydro.ResultadoSintactico sintactico = controlador.analizarSintactico(fuente, lexico);
        comprobar("A", sintactico.isSuccess(), "el análisis sintáctico debe ser correcto");
        comprobar("A", !sintactico.isBlockedByLexicalErrors(), "la sintaxis no debe estar bloqueada");
        comprobar("A", sintactico.getAst() != null, "debe generarse un AST");
        comprobar("A", sintactico.getError() == null, "no debe existir error sintáctico");
        if (sintactico.getAst() != null) {
            List<ExtractorSimbolos.Simbolo> simbolos = new ExtractorSimbolos().extraer(sintactico.getAst());
            comprobar("A", simbolos.isEmpty(), "la tabla de símbolos debe estar vacía sin declaraciones");
        }
    }

    // ------------------------------------------------------------------
    // Test B: error léxico bloquea la sintaxis
    // ------------------------------------------------------------------
    private static void probarB_ErrorLexico() {
        String fuente = "HYDRO { @ FIN; }\n";
        ControladorCompiladorHydro controlador = new ControladorCompiladorHydro();

        ControladorCompiladorHydro.ResultadoLexico lexico = controlador.analizarLexico(fuente);
        comprobar("B", lexico.hasErrors(), "debe detectarse el error léxico por '@'");
        comprobar("B", lexico.getErrors().size() == 1, "debe existir exactamente un error léxico (sin duplicados)");
        if (!lexico.getErrors().isEmpty()) {
            ErrorHYDRO error = lexico.getErrors().get(0);
            comprobar("B", "ERR_LEX_01".equals(error.getCodigo()), "el código debe ser ERR_LEX_01");
            comprobar("B", "@".equals(error.getLexema()), "el lexema del error debe ser '@'");
            comprobar("B", error.getLinea() == 0 && error.getColumna() == 8,
                    "la posición del error debe ser línea 12/columna 9 visual (0/8 interno)");
        }
        comprobar("B", lexico.getTokens().size() == 5,
                "la tabla de tokens debe conservar los 5 tokens válidos y excluir el error");
        comprobar("B", !contieneLexema(lexico.getTokens(), "@"),
                "el carácter inválido no debe aparecer como token válido");

        ControladorCompiladorHydro.ResultadoSintactico sintactico = controlador.analizarSintactico(fuente, lexico);
        comprobar("B", !sintactico.isSuccess(), "la sintaxis debe fallar");
        comprobar("B", !sintactico.isBlockedByLexicalErrors(), "la recuperación debe ejecutar sintaxis pese al error léxico");
        comprobar("B", sintactico.getAst() == null, "no debe generarse AST con errores léxicos");
        comprobar("B", sintactico.getMessages().size() == 1
                && "Léxico".equals(sintactico.getMessages().get(0).getTipo()),
                "el diagnóstico léxico debe conservarse sin reclasificarse");
    }

    // ------------------------------------------------------------------
    // Test C: error sintáctico SIN_01
    // ------------------------------------------------------------------
    private static void probarC_ErrorSintactico() {
        String fuente = "HYDRO { FIN }\n";
        ControladorCompiladorHydro controlador = new ControladorCompiladorHydro();

        ControladorCompiladorHydro.ResultadoLexico lexico = controlador.analizarLexico(fuente);
        comprobar("C", !lexico.hasErrors(), "el programa debe ser léxicamente válido");
        comprobar("C", lexico.getTokens().size() == 4, "deben reconocerse 4 tokens");
        comprobar("C", !contieneLexema(lexico.getTokens(), ";"), "no existe ';' antes de '}'");

        ControladorCompiladorHydro.ResultadoSintactico sintactico = controlador.analizarSintactico(fuente, lexico);
        comprobar("C", !sintactico.isSuccess(), "el análisis sintáctico debe fallar");
        comprobar("C", !sintactico.isBlockedByLexicalErrors(), "no debe estar bloqueado por errores léxicos");
        comprobar("C", sintactico.getAst() == null, "no debe generarse AST con error sintáctico");
        comprobar("C", sintactico.getError() != null, "debe reportarse un error sintáctico");
        if (sintactico.getError() != null) {
            ErrorHYDRO error = sintactico.getError();
            comprobar("C", "SIN_01".equals(error.getCodigo()), "el código debe ser SIN_01");
            comprobar("C", "}".equals(error.getLexema()), "el token inesperado debe ser '}'");
            comprobar("C", "Token inesperado \"}\".".equals(error.getMensaje()),
                    "el mensaje de token inesperado debe mostrarse en español");
            comprobar("C", error.getLinea() == 0 && error.getColumna() == 12,
                    "la posición debe ser línea 1/columna 13 visual (0/12 interno)");
        }
        comprobar("C", sintactico.getMessages().size() == 1,
                "debe existir exactamente un diagnóstico sintáctico");
    }

    // ------------------------------------------------------------------
    // Test D: declaraciones y tabla de símbolos
    // ------------------------------------------------------------------
    private static void probarD_Declaraciones() {
        String fuente = "HYDRO {\n"
                + "ZONA z1;\n"
                + "TUBERIA t1;\n"
                + "NODO n1;\n"
                + "SENSOR s1 : PRESION;\n"
                + "VALVULA v1;\n"
                + "COMPUERTA c1;\n"
                + "REGLA r1 { CUANDO s1 > 10 ENTONCES { ALERTA \"hola\"; } }\n"
                + "FIN;\n"
                + "}\n";
        ControladorCompiladorHydro controlador = new ControladorCompiladorHydro();

        ControladorCompiladorHydro.ResultadoLexico lexico = controlador.analizarLexico(fuente);
        comprobar("D", !lexico.hasErrors(), "el programa de declaraciones debe ser léxicamente válido");
        comprobar("D", lexico.getTokens().size() > 10, "deben aparecer todos los tokens de las declaraciones");

        ControladorCompiladorHydro.ResultadoSintactico sintactico = controlador.analizarSintactico(fuente, lexico);
        comprobar("D", sintactico.isSuccess(), "el programa de declaraciones debe ser sintácticamente válido");
        comprobar("D", sintactico.getAst() != null, "debe generarse un AST");

        Programa ast = sintactico.getAst();
        if (ast == null) {
            return;
        }
        List<ExtractorSimbolos.Simbolo> simbolos = new ExtractorSimbolos().extraer(ast);
        comprobar("D", simbolos.size() == 7,
                "deben existir 7 símbolos (ZONA, TUBERIA, NODO, SENSOR, VALVULA, COMPUERTA, REGLA)");
        if (simbolos.size() == 7) {
            comprobarSimbolo(simbolos.get(0), "z1", "ZONA", "", 1, 0);
            comprobarSimbolo(simbolos.get(1), "t1", "TUBERIA", "", 2, 0);
            comprobarSimbolo(simbolos.get(2), "n1", "NODO", "", 3, 0);
            comprobarSimbolo(simbolos.get(3), "s1", "SENSOR", "PRESION", 4, 0);
            comprobarSimbolo(simbolos.get(4), "v1", "VALVULA", "", 5, 0);
            comprobarSimbolo(simbolos.get(5), "c1", "COMPUERTA", "", 6, 0);
            comprobarSimbolo(simbolos.get(6), "r1", "REGLA", "", 7, 0);
        }
        // Los tipos de sensor no deben aparecer como identificadores declarados.
        for (ExtractorSimbolos.Simbolo simbolo : simbolos) {
            comprobar("D", !"PRESION".equals(simbolo.getIdentificador()),
                    "el tipo PRESION no debe tratarse como identificador");
        }
    }

    // ------------------------------------------------------------------
    // Test E: compilaciones repetidas y refresco de resultados
    // ------------------------------------------------------------------
    private static void probarE_CompilacionesRepetidas() {
        String valido = "HYDRO {\nZONA z1;\nSENSOR s1 : CAUDAL;\nFIN;\n}\n";
        String invalido = "HYDRO { FIN }\n";
        ControladorCompiladorHydro controlador = new ControladorCompiladorHydro();

        ControladorCompiladorHydro.ResultadoLexico lex1 = controlador.analizarLexico(valido);
        ControladorCompiladorHydro.ResultadoSintactico syn1 = controlador.analizarSintactico(valido, lex1);
        comprobar("E", syn1.isSuccess() && syn1.getAst() != null, "la primera compilación válida debe producir AST");
        int tokensValidos = lex1.getTokens().size();
        int simbolosValidos = syn1.getAst() != null
                ? new ExtractorSimbolos().extraer(syn1.getAst()).size() : 0;
        comprobar("E", simbolosValidos == 2, "el programa válido debe declarar 2 símbolos");

        ControladorCompiladorHydro.ResultadoLexico lex2 = controlador.analizarLexico(invalido);
        ControladorCompiladorHydro.ResultadoSintactico syn2 = controlador.analizarSintactico(invalido, lex2);
        comprobar("E", !syn2.isSuccess(), "la compilación inválida debe fallar");
        comprobar("E", syn2.getAst() == null, "la compilación inválida no debe producir AST");
        comprobar("E", syn2.getMessages().size() == 1, "la compilación inválida debe producir un diagnóstico");

        ControladorCompiladorHydro.ResultadoLexico lex3 = controlador.analizarLexico(valido);
        ControladorCompiladorHydro.ResultadoSintactico syn3 = controlador.analizarSintactico(valido, lex3);
        comprobar("E", syn3.isSuccess() && syn3.getAst() != null, "la tercera compilación válida debe producir AST");
        comprobar("E", lex3.getTokens().size() == tokensValidos, "la tabla de tokens debe refrescarse sin duplicados");
        comprobar("E", lex3.getErrors().isEmpty(), "la tercera compilación no debe conservar errores anteriores");
        int simbolosFinales = syn3.getAst() != null
                ? new ExtractorSimbolos().extraer(syn3.getAst()).size() : 0;
        comprobar("E", simbolosFinales == simbolosValidos, "la tabla de símbolos debe refrescarse correctamente");

        // Dos análisis léxicos consecutivos del mismo texto no deben acumular errores.
        ControladorCompiladorHydro.ResultadoLexico repetido1 = controlador.analizarLexico("HYDRO { @ FIN; }");
        ControladorCompiladorHydro.ResultadoLexico repetido2 = controlador.analizarLexico("HYDRO { @ FIN; }");
        comprobar("E", repetido1.getErrors().size() == repetido2.getErrors().size(),
                "los errores no deben acumularse entre compilaciones");
        comprobar("E", repetido2.getErrors().size() == 1, "debe seguir existiendo un solo error léxico");
    }

    // ------------------------------------------------------------------
    // P2 documentado: programa completo con declaraciones y regla
    // ------------------------------------------------------------------
    private static void probarP2_ProgramaCompleto() {
        String fuente = "HYDRO {\n"
                + "ZONA z1;\n"
                + "NODO n1;\n"
                + "SENSOR s1 : PRESION;\n"
                + "VALVULA v1;\n"
                + "REGLA r1 {\n"
                + "CUANDO s1 > 10\n"
                + "ENTONCES {\n"
                + "ALERTA \"hola\";\n"
                + "ACTIVAR v1;\n"
                + "v1 = 5;\n"
                + "}\n"
                + "}\n"
                + "FIN;\n"
                + "}\n";
        ControladorCompiladorHydro controlador = new ControladorCompiladorHydro();

        ControladorCompiladorHydro.ResultadoLexico lexico = controlador.analizarLexico(fuente);
        comprobar("P2", !lexico.hasErrors(), "el programa completo debe ser léxicamente válido");
        comprobar("P2", contieneTipo(lexico, "KW_REGLA"), "debe reconocerse la palabra reservada REGLA");
        comprobar("P2", contieneTipo(lexico, "KW_CUANDO"), "debe reconocerse la palabra reservada CUANDO");
        comprobar("P2", contieneTipo(lexico, "KW_ENTONCES"), "debe reconocerse la palabra reservada ENTONCES");
        comprobar("P2", contieneTipo(lexico, "KW_ALERTA"), "debe reconocerse la palabra reservada ALERTA");
        comprobar("P2", contieneTipo(lexico, "KW_ACTIVAR"), "debe reconocerse la palabra reservada ACTIVAR");
        comprobar("P2", contieneTipo(lexico, "OP_ASIGNACION"), "debe reconocerse la asignación v1 = 5");
        comprobar("P2", contieneTipo(lexico, "CADENA"), "debe reconocerse la cadena de la alerta");
        comprobar("P2", contieneLexema(lexico.getTokens(), "\"hola\""),
                "la cadena debe conservar sus comillas como lexema reconocido");

        ControladorCompiladorHydro.ResultadoSintactico sintactico = controlador.analizarSintactico(fuente, lexico);
        comprobar("P2", sintactico.isSuccess(), "el programa completo debe ser sintácticamente válido");
        comprobar("P2", sintactico.getAst() != null, "el programa completo debe generar AST");
        comprobar("P2", sintactico.getMessages().isEmpty(), "el programa completo no debe producir diagnósticos");

        Programa ast = sintactico.getAst();
        if (ast == null) {
            return;
        }
        comprobar("P2", ast.getElementos().size() == 5,
                "el AST debe contener 5 elementos de primer nivel");
        List<ExtractorSimbolos.Simbolo> simbolos = new ExtractorSimbolos().extraer(ast);
        comprobar("P2", simbolos.size() == 5,
                "deben registrarse 5 símbolos (ZONA, NODO, SENSOR, VALVULA, REGLA)");
        if (simbolos.size() == 5) {
            comprobarSimbolo(simbolos.get(0), "z1", "ZONA", "", 1, 0);
            comprobarSimbolo(simbolos.get(1), "n1", "NODO", "", 2, 0);
            comprobarSimbolo(simbolos.get(2), "s1", "SENSOR", "PRESION", 3, 0);
            comprobarSimbolo(simbolos.get(3), "v1", "VALVULA", "", 4, 0);
            comprobarSimbolo(simbolos.get(4), "r1", "REGLA", "", 5, 0);
        }
        Elemento ultimo = ast.getElementos().get(ast.getElementos().size() - 1);
        comprobar("P2", ultimo instanceof Regla, "el último elemento del AST debe ser la regla");
        if (ultimo instanceof Regla) {
            Regla regla = (Regla) ultimo;
            comprobar("P2", regla.getCondicion() != null, "la regla debe conservar su condición");
            comprobar("P2", regla.getAcciones().size() == 3,
                    "la regla debe conservar las 3 acciones (ALERTA, ACTIVAR, asignación)");
        }
    }

    // ------------------------------------------------------------------
    // P4 documentado: falta de punto y coma en una declaración
    // ------------------------------------------------------------------
    private static void probarP4_FaltaPuntoYComa() {
        String fuente = "HYDRO { ZONA z1 FIN; }\n";
        ControladorCompiladorHydro controlador = new ControladorCompiladorHydro();

        ControladorCompiladorHydro.ResultadoLexico lexico = controlador.analizarLexico(fuente);
        comprobar("P4", !lexico.hasErrors(), "la entrada debe ser léxicamente válida");
        comprobar("P4", lexico.getTokens().size() == 7, "deben reconocerse 7 tokens");

        ControladorCompiladorHydro.ResultadoSintactico sintactico = controlador.analizarSintactico(fuente, lexico);
        comprobar("P4", !sintactico.isSuccess(), "la falta de ';' debe producir un error sintáctico");
        comprobar("P4", !sintactico.isBlockedByLexicalErrors(), "el error no debe atribuirse al análisis léxico");
        comprobar("P4", sintactico.getAst() == null, "no debe generarse AST cuando falta ';'");
        comprobar("P4", sintactico.getError() != null, "debe reportarse un error sintáctico");
        comprobar("P4", sintactico.getMessages().size() == 1, "debe existir un solo diagnóstico sintáctico");
        if (sintactico.getError() != null) {
            ErrorHYDRO error = sintactico.getError();
            comprobar("P4", "SIN_01".equals(error.getCodigo()), "el código debe ser SIN_01");
            comprobar("P4", ";".equals(error.getLexema()),
                    "el error debe asociarse al ';' faltante y fue " + error.getLexema());
            comprobar("P4", error.getLinea() == 0, "el error debe ubicarse en la línea 1 visual");
            comprobar("P4", error.getColumna() == 15,
                    "el error debe ubicarse tras z1 en la columna 16 visual (0/15 interno)");
        }
    }

    // ------------------------------------------------------------------
    // Varios errores léxicos distintos no deben deduplicarse entre sí
    // ------------------------------------------------------------------
    private static void probarMultiplesErroresLexicos() {
        String fuente = "HYDRO { @ # FIN; }\n";
        ControladorCompiladorHydro controlador = new ControladorCompiladorHydro();
        ControladorCompiladorHydro.ResultadoLexico resultado = controlador.analizarLexico(fuente);

        comprobar("MULTI", resultado.hasErrors(), "deben detectarse los dos caracteres inválidos");
        comprobar("MULTI", resultado.getErrors().size() == 2,
                "deben reportarse dos errores distintos, sin duplicados");
        comprobar("MULTI", resultado.getMessages().size() == 2,
                "la tabla de errores debe recibir dos diagnósticos");
        comprobar("MULTI", resultado.getTokens().size() == 5,
                "los cinco tokens válidos deben conservarse");
        boolean arroba = false;
        boolean numeral = false;
        for (ErrorHYDRO error : resultado.getErrors()) {
            comprobar("MULTI", "ERR_LEX_01".equals(error.getCodigo()),
                    "ambos errores deben conservar el código ERR_LEX_01");
            if ("@".equals(error.getLexema())) {
                arroba = true;
            }
            if ("#".equals(error.getLexema())) {
                numeral = true;
            }
        }
        comprobar("MULTI", arroba, "debe conservarse el error del lexema '@'");
        comprobar("MULTI", numeral, "debe conservarse el error del lexema '#'");
    }

    // ------------------------------------------------------------------
    // Verificación de ERR_LEX_01..ERR_LEX_08
    // ------------------------------------------------------------------
    private static void probarCodigosErrorLexico() {
        comprobarCodigoError("@", "ERR_LEX_01", "@", "Carácter no reconocido");
        comprobarCodigoError("1abc", "ERR_LEX_02", "1abc", "Identificador mal formado");
        comprobarCodigoError(".5", "ERR_LEX_03", ".", "Número real sin parte entera");
        comprobarCodigoError("12.", "ERR_LEX_04", ".", "Número real incompleto");
        comprobarCodigoError("1.2.3", "ERR_LEX_05", "1.2.3", "Número con múltiples puntos decimales");
        comprobarCodigoError("\"abc", "ERR_LEX_06", "\"abc", "Cadena sin cerrar");
        comprobarCodigoError("'", "ERR_LEX_07", "'", "Delimitador de cadena inválido");
        comprobarCodigoError("!", "ERR_LEX_08", "!", "Operador relacional incompleto");
    }

    // ------------------------------------------------------------------
    // Sugerencias contextuales de palabras reservadas
    // ------------------------------------------------------------------
    private static void probarSugerenciasReservadas() {
        comprobarSugerencia("SENSOR", "SENSRO");
        comprobarSugerencia("VALVULA", "VALVLA");
        comprobarSugerencia("TUBERIA", "TUBRIA");

        ControladorCompiladorHydro controlador = new ControladorCompiladorHydro();
        String reporte = "HYDRO { REGLA r { CUANDO 1 > 0 ENTONCES { REPORTE \"ok\"; } } FIN; }";
        ControladorCompiladorHydro.ResultadoLexico lexReporte = controlador.analizarLexico(reporte);
        comprobar("SUG", !lexReporte.hasErrors(), "REPORTE válido no debe ser un error léxico");
        comprobar("SUG", controlador.analizarSintactico(reporte, lexReporte).isSuccess(),
                "REPORTE en una acción válida no debe recibir sugerencia");

        String identificador = "HYDRO { mi_sensor FIN; }";
        ControladorCompiladorHydro.ResultadoLexico lexId = controlador.analizarLexico(identificador);
        ControladorCompiladorHydro.ResultadoSintactico sinSugerencia = controlador.analizarSintactico(identificador, lexId);
        comprobar("SUG", sinSugerencia.getError() != null, "mi_sensor debe seguir siendo un error sintáctico en nivel superior");
        comprobar("SUG", sinSugerencia.getError() != null && !sinSugerencia.getError().getMensaje().contains("¿Quisiste escribir"),
                "un identificador legítimo no debe recibir sugerencia");

        String lexico = "HYDRO { SENS@R FIN; }";
        ControladorCompiladorHydro.ResultadoLexico lexError = controlador.analizarLexico(lexico);
        ControladorCompiladorHydro.ResultadoSintactico bloqueado = controlador.analizarSintactico(lexico, lexError);
        comprobar("SUG", lexError.hasErrors(), "SENS@R debe conservar su error léxico");
        comprobar("SUG", !bloqueado.isBlockedByLexicalErrors(), "un error léxico no debe bloquear la recuperación");
        boolean sugerenciaTrasErrorLexico = false;
        for (ControladorCompiladorHydro.MensajeDiagnostico mensaje : bloqueado.getMessages()) {
            sugerenciaTrasErrorLexico |= mensaje.getMensaje().contains("¿Quisiste escribir");
        }
        comprobar("SUG", !sugerenciaTrasErrorLexico,
                "un error léxico no debe crear sugerencia sintáctica");
    }

    private static void comprobarSugerencia(String esperada, String escrita) {
        String fuente = "HYDRO { " + escrita + " item; FIN; }";
        ControladorCompiladorHydro controlador = new ControladorCompiladorHydro();
        ControladorCompiladorHydro.ResultadoLexico lexico = controlador.analizarLexico(fuente);
        ControladorCompiladorHydro.ResultadoSintactico sintactico = controlador.analizarSintactico(fuente, lexico);
        comprobar("SUG", !lexico.hasErrors(), escrita + " debe ser un ID léxicamente válido");
        comprobar("SUG", sintactico.getError() != null, escrita + " debe provocar un error sintáctico");
        comprobar("SUG", sintactico.getError() != null
                && sintactico.getError().getMensaje().equals("Identificador inesperado \"" + escrita
                        + "\". ¿Quisiste escribir \"" + esperada + "\"?"),
                escrita + " debe sugerir " + esperada + " en español");
    }

    // ------------------------------------------------------------------
    // Recuperación panic-mode: diagnósticos mixtos y continuidad del parser
    // ------------------------------------------------------------------
    private static void probarRecuperacionPanicMode() {
        comprobarRecuperacion("PANIC-A", "HYDRO { @ FIN; }", 1, 0);
        comprobarRecuperacion("PANIC-B", "HYDRO { @ # FIN; }", 2, 0);
        comprobarRecuperacion("PANIC-C", "HYDRO { ZONA z1 FIN; }", 0, 1);

        String multiples = "HYDRO { ZONA z1 SENSOR s1 : PRESION; TUBRIA t1; FIN; }";
        ControladorCompiladorHydro.ResultadoSintactico rMultiples = compilar(multiples);
        comprobar("PANIC-D", contarTipo(rMultiples, "Sintáctico") >= 2,
                "dos errores sintácticos independientes deben conservarse tras recuperación");
        comprobar("PANIC-D", !rMultiples.isSuccess() && rMultiples.getAst() == null,
                "un programa recuperado con errores no debe exponer AST");
        comprobar("PANIC-D", contieneMensaje(rMultiples, "¿Quisiste escribir \"TUBERIA\"?"),
                "TUBRIA debe conservar una sugerencia contextual en español");
        comprobarDiagnosticosRecuperados("PANIC-D", rMultiples);

        ControladorCompiladorHydro.ResultadoSintactico lexLuegoSint = compilar(
                "HYDRO {\n@;\nZONA z1 FIN;\n}");
        comprobar("PANIC-E", contarTipo(lexLuegoSint, "Léxico") == 1 && contarTipo(lexLuegoSint, "Sintáctico") >= 1,
                "un error léxico seguido de uno sintáctico debe mostrar ambos tipos");
        comprobarDiagnosticosRecuperados("PANIC-E", lexLuegoSint);

        ControladorCompiladorHydro.ResultadoSintactico sintLuegoLex = compilar(
                "HYDRO {\nZONA z1\n@\nFIN;\n}");
        comprobar("PANIC-F", contarTipo(sintLuegoLex, "Léxico") == 1 && contarTipo(sintLuegoLex, "Sintáctico") >= 1,
                "un error sintáctico seguido de uno léxico debe mostrar ambos tipos");
        comprobarDiagnosticosRecuperados("PANIC-F", sintLuegoLex);

        ControladorCompiladorHydro.ResultadoSintactico sinSugerencia = compilar("HYDRO { mi_sensor FIN; }");
        comprobar("PANIC-H", !contieneMensaje(sinSugerencia, "¿Quisiste escribir"),
                "un identificador ordinario no debe recibir sugerencia");

        ControladorCompiladorHydro.ResultadoSintactico semicolon = compilar("HYDRO { ZONA z1 SENSOR s1 : PRESION; FIN; }");
        comprobar("PANIC-I", contarTipo(semicolon, "Sintáctico") >= 1,
                "la ausencia de ';' seguida por una declaración debe diagnosticarse");
        comprobarDiagnosticosRecuperados("PANIC-I", semicolon);

        ControladorCompiladorHydro.ResultadoSintactico fin = compilar("HYDRO { ZONA z1 @ FIN }");
        comprobar("PANIC-J", contarTipo(fin, "Léxico") == 1 && contarTipo(fin, "Sintáctico") >= 1,
                "los errores próximos a FIN deben terminar y conservarse");
        comprobarDiagnosticosRecuperados("PANIC-J", fin);

        ControladorCompiladorHydro.ResultadoSintactico eof = compilar("HYDRO { REGLA r { CUANDO s > 1");
        comprobar("PANIC-K", contarTipo(eof, "Sintáctico") >= 1 && !eof.isSuccess(),
                "una estructura incompleta debe terminar con diagnóstico sintáctico");
        comprobarDiagnosticosRecuperados("PANIC-K", eof);

        String bloqueRegla = "HYDRO { REGLA r { CUANDO s > 1 ENTONCES { ALERTA \"sin punto y coma\" } } FIN; }";
        ControladorCompiladorHydro.ResultadoSintactico cierreRegla = compilar(bloqueRegla);
        comprobar("PANIC-K", contarTipo(cierreRegla, "Sintáctico") >= 1 && !cierreRegla.isSuccess(),
                "la recuperación del bloque ENTONCES debe sincronizar en su llave de cierre");
        comprobarDiagnosticosRecuperados("PANIC-K", cierreRegla);

        String combinado = "HYDRO {\n"
                + "ZONA zona_norte\n"
                + "SENSOR sensor_presion : PRESION;\n"
                + "VALVLA valvula_principal;\n"
                + "SENSOR sensor_caudal : CAUDAL@\n"
                + "FIN;\n}";
        ControladorCompiladorHydro.ResultadoSintactico combinadoResultado = compilar(combinado);
        comprobar("PANIC-N", contarTipo(combinadoResultado, "Léxico") == 1,
                "el ejemplo combinado debe conservar @ como un solo error léxico");
        comprobar("PANIC-N", contarTipo(combinadoResultado, "Sintáctico") >= 2,
                "el ejemplo combinado debe recuperar y reportar errores sintácticos");
        comprobar("PANIC-N", contieneMensaje(combinadoResultado, "¿Quisiste escribir \"VALVULA\"?"),
                "VALVLA debe sugerir VALVULA en el contexto recuperado");
        comprobar("PANIC-N", enOrdenFuente(combinadoResultado),
                "los diagnósticos combinados deben conservar orden de fuente");
        comprobarDiagnosticosRecuperados("PANIC-N", combinadoResultado);
    }

    /** Regresión del caso manual: errores léxicos intercalados no deben ocultar erratas posteriores. */
    private static void probarRecuperacionMixtaReportada() {
        String fuente = "HYDRO {\n"
                + "ZONA zona_norte\n"
                + "SENS@R sensor_presion : PRESION;\n"
                + "VALVLA valvula_principal;\n"
                + "TUBRIA tuberia_principal;\n"
                + "SENSOR sensor_caudal : CAUDAL@\n"
                + "FIN;\n"
                + "}";
        ControladorCompiladorHydro.ResultadoSintactico resultado = compilar(fuente);
        comprobar("PANIC-MIXTO", contarTipo(resultado, "Léxico") == 2,
                "ambos caracteres @ deben conservarse como errores léxicos");
        comprobar("PANIC-MIXTO", !contieneMensajeParaLexema(resultado, "SENS", "¿Quisiste escribir")
                        && !contieneMensajeParaLexema(resultado, "R", "¿Quisiste escribir"),
                "los fragmentos de SENS@R no deben producir sugerencias");
        comprobar("PANIC-MIXTO", contieneMensajeParaLexema(resultado, "VALVLA", "¿Quisiste escribir \"VALVULA\"?"),
                "VALVLA debe conservar una sugerencia independiente");
        comprobar("PANIC-MIXTO", contieneMensajeParaLexema(resultado, "TUBRIA", "¿Quisiste escribir \"TUBERIA\"?"),
                "TUBRIA debe conservar una sugerencia independiente");
        comprobar("PANIC-MIXTO", resultado.getAst() == null && !resultado.isSuccess(),
                "el AST debe suprimirse siempre que existan diagnósticos");
        comprobar("PANIC-MIXTO", enOrdenFuente(resultado) && sinDuplicados(resultado),
                "los diagnósticos mixtos deben mantenerse ordenados y sin duplicados");

        String faltaPuntoComa = "HYDRO {\nZONA zona_norte\nSENSOR sensor_presion : PRESION;\nFIN;\n}";
        ControladorCompiladorHydro.ResultadoSintactico puntoComa = compilar(faltaPuntoComa);
        comprobar("PANIC-PUNTO_COMA", contieneMensajeEn(puntoComa,
                "Falta ';' al final de la declaración.", 1, 15),
                "la falta de ';' debe ubicarse justo después de zona_norte");
        comprobar("PANIC-PUNTO_COMA", puntoComa.getAst() == null && !puntoComa.isSuccess(),
                "un programa con ';' faltante no debe exponer AST");

        ControladorCompiladorHydro.ResultadoSintactico intercalada = compilar(
                "HYDRO { VALVLA v; TUBERIA conservada; TUBRIA t; FIN; }");
        comprobar("PANIC-INTERCALADA", contieneMensajeParaLexema(intercalada, "VALVLA", "VALVULA")
                        && contieneMensajeParaLexema(intercalada, "TUBRIA", "TUBERIA"),
                "una declaración válida entre erratas no debe impedir el diagnóstico posterior");

        StringBuilder muchasErratas = new StringBuilder("HYDRO { ");
        for (int i = 0; i < 40; i++) muchasErratas.append("VALVLA v").append(i).append("; ");
        muchasErratas.append("FIN; }");
        ControladorCompiladorHydro.ResultadoSintactico limitada = compilar(muchasErratas.toString());
        comprobar("PANIC-LIMITE", contarTipo(limitada, "Sintáctico") == 32,
                "la recuperación debe limitar los diagnósticos sintácticos a 32");
        comprobar("PANIC-LIMITE", limitada.getAst() == null && !limitada.isSuccess(),
                "el límite de diagnósticos debe terminar sin exponer AST");

        String manualExacto = "HYDRO {\n"
                + "    ZONA zona_norte\n\n"
                + "    SENS@R sensor_presion : PRESION;\n\n"
                + "    VALVLA valvula_principal\n\n"
                + "    TUBRIA tuberia_01;\n\n"
                + "    NODO nodo_central;\n\n"
                + "    @\n\n"
                + "    SENSOR sensor_flujo : FLUJO;\n\n"
                + "    FIN;\n"
                + "}";
        ControladorCompiladorHydro.ResultadoSintactico exacto = compilar(manualExacto);
        comprobar("PANIC-MANUAL", contarTipo(exacto, "Léxico") == 2,
                "el caso manual debe conservar ambos @ como errores léxicos");
        comprobar("PANIC-MANUAL", !contieneLexemaSintactico(exacto, "SENS")
                        && !contieneLexemaSintactico(exacto, "R")
                        && !contieneLexemaSintactico(exacto, "sensor_presion"),
                "SENS@R no debe producir diagnósticos sintácticos secundarios");
        comprobar("PANIC-MANUAL", contieneMensajeEn(exacto,
                "Falta ';' al final de la declaración.", 1, 19),
                "debe ubicar el ';' faltante después de zona_norte");
        comprobar("PANIC-MANUAL", contieneMensajeParaLexema(exacto, "VALVLA", "¿Quisiste escribir \"VALVULA\"?")
                        && contieneMensajeEn(exacto, "Falta ';' al final de la declaración.", 5, 28),
                "VALVLA debe sugerirse y conservar su ';' faltante");
        comprobar("PANIC-MANUAL", contieneMensajeParaLexema(exacto, "TUBRIA", "¿Quisiste escribir \"TUBERIA\"?"),
                "TUBRIA debe conservar su sugerencia independiente");
        comprobar("PANIC-MANUAL", contieneLexemaSintactico(exacto, "FLUJO")
                        && !contieneLexemaSintactico(exacto, "NODO"),
                "FLUJO debe seguir siendo inválido y NODO debe recuperarse de forma independiente");
        comprobar("PANIC-MANUAL", enOrdenFuente(exacto) && sinDuplicados(exacto)
                        && exacto.getAst() == null && !exacto.isSuccess(),
                "el caso manual debe conservar orden, sin duplicados y sin AST");
    }

    private static void comprobarRecuperacion(String prueba, String fuente, int lexicos, int sintacticosMinimos) {
        ControladorCompiladorHydro.ResultadoSintactico resultado = compilar(fuente);
        comprobar(prueba, contarTipo(resultado, "Léxico") == lexicos,
                "deben conservarse " + lexicos + " diagnóstico(s) léxico(s)");
        comprobar(prueba, contarTipo(resultado, "Sintáctico") >= sintacticosMinimos,
                "deben conservarse los diagnósticos sintácticos esperados");
        comprobar(prueba, !resultado.isSuccess() && resultado.getAst() == null,
                "cualquier diagnóstico debe invalidar el AST público");
        comprobarDiagnosticosRecuperados(prueba, resultado);
    }

    private static ControladorCompiladorHydro.ResultadoSintactico compilar(String fuente) {
        ControladorCompiladorHydro controlador = new ControladorCompiladorHydro();
        return controlador.analizarSintactico(fuente, controlador.analizarLexico(fuente));
    }

    private static int contarTipo(ControladorCompiladorHydro.ResultadoSintactico resultado, String tipo) {
        int total = 0;
        for (ControladorCompiladorHydro.MensajeDiagnostico mensaje : resultado.getMessages()) {
            if (tipo.equals(mensaje.getTipo())) total++;
        }
        return total;
    }

    private static boolean contieneMensaje(ControladorCompiladorHydro.ResultadoSintactico resultado, String texto) {
        for (ControladorCompiladorHydro.MensajeDiagnostico mensaje : resultado.getMessages()) {
            if (mensaje.getMensaje().contains(texto)) return true;
        }
        return false;
    }

    private static boolean contieneMensajeParaLexema(ControladorCompiladorHydro.ResultadoSintactico resultado,
            String lexema, String texto) {
        for (ControladorCompiladorHydro.MensajeDiagnostico mensaje : resultado.getMessages()) {
            if (lexema.equals(mensaje.getLexema()) && mensaje.getMensaje().contains(texto)) return true;
        }
        return false;
    }

    private static boolean contieneLexemaSintactico(ControladorCompiladorHydro.ResultadoSintactico resultado,
            String lexema) {
        for (ControladorCompiladorHydro.MensajeDiagnostico mensaje : resultado.getMessages()) {
            if ("Sintáctico".equals(mensaje.getTipo()) && lexema.equals(mensaje.getLexema())) return true;
        }
        return false;
    }

    private static boolean contieneMensajeEn(ControladorCompiladorHydro.ResultadoSintactico resultado,
            String texto, int linea, int columna) {
        for (ControladorCompiladorHydro.MensajeDiagnostico mensaje : resultado.getMessages()) {
            if (mensaje.getMensaje().equals(texto) && mensaje.getLinea() == linea
                    && mensaje.getColumna() == columna) return true;
        }
        return false;
    }

    private static boolean sinDuplicados(ControladorCompiladorHydro.ResultadoSintactico resultado) {
        java.util.HashSet<String> vistos = new java.util.HashSet<String>();
        for (ControladorCompiladorHydro.MensajeDiagnostico mensaje : resultado.getMessages()) {
            String clave = mensaje.getTipo() + "\u0000" + mensaje.getCodigo() + "\u0000"
                    + mensaje.getLinea() + "\u0000" + mensaje.getColumna() + "\u0000" + mensaje.getLexema();
            if (!vistos.add(clave)) return false;
        }
        return true;
    }

    private static boolean enOrdenFuente(ControladorCompiladorHydro.ResultadoSintactico resultado) {
        int linea = -1;
        int columna = -1;
        for (ControladorCompiladorHydro.MensajeDiagnostico mensaje : resultado.getMessages()) {
            if (mensaje.getLinea() < linea || (mensaje.getLinea() == linea && mensaje.getColumna() < columna)) return false;
            linea = mensaje.getLinea(); columna = mensaje.getColumna();
        }
        return true;
    }

    private static void comprobarDiagnosticosRecuperados(String prueba,
            ControladorCompiladorHydro.ResultadoSintactico resultado) {
        comprobar(prueba, enOrdenFuente(resultado), "los diagnósticos deben conservar orden de fuente");
        for (ControladorCompiladorHydro.MensajeDiagnostico mensaje : resultado.getMessages()) {
            comprobar(prueba, mensaje.getLinea() >= 0 && mensaje.getColumna() >= 0,
                    "cada diagnóstico recuperado debe conservar posición válida");
            if ("Léxico".equals(mensaje.getTipo())) {
                comprobar(prueba, mensaje.getCodigo().startsWith("ERR_LEX_"),
                        "un diagnóstico léxico debe conservar su código ERR_LEX");
            }
            if ("Sintáctico".equals(mensaje.getTipo())) {
                comprobar(prueba, "SIN_01".equals(mensaje.getCodigo()),
                        "un diagnóstico sintáctico recuperado debe conservar SIN_01");
                comprobar(prueba, mensaje.getMensaje().startsWith("Token inesperado")
                                || mensaje.getMensaje().startsWith("Identificador inesperado")
                                || mensaje.getMensaje().startsWith("Falta ';'"),
                        "los diagnósticos sintácticos deben conservar mensajes españoles");
            }
        }
    }

    private static void comprobarCodigoError(String fuente, String codigoEsperado,
            String lexemaEsperado, String mensajeEsperado) {
        ControladorCompiladorHydro controlador = new ControladorCompiladorHydro();
        ControladorCompiladorHydro.ResultadoLexico resultado = controlador.analizarLexico(fuente);
        comprobar("ERR", resultado.hasErrors(), "debe detectarse un error para: " + fuente);
        boolean encontrado = false;
        for (ErrorHYDRO error : resultado.getErrors()) {
            if (codigoEsperado.equals(error.getCodigo())) {
                encontrado = true;
                comprobar("ERR", mensajeEsperado.equals(error.getMensaje()),
                        "el mensaje de " + codigoEsperado + " debe conservarse: " + mensajeEsperado);
                comprobar("ERR", lexemaEsperado.equals(error.getLexema()),
                        "el lexema de " + codigoEsperado + " debe ser '" + lexemaEsperado + "'");
                comprobar("ERR", error.getLinea() >= 0 && error.getColumna() >= 0,
                        "el error " + codigoEsperado + " debe tener posición válida");
            }
        }
        comprobar("ERR", encontrado, "debe reportarse el código " + codigoEsperado + " para: " + fuente);
    }

    // ------------------------------------------------------------------
    // Utilidades de comprobación
    // ------------------------------------------------------------------
    private static void comprobarTokenLexema(ControladorCompiladorHydro.ResultadoLexico resultado,
            int indice, String tipo, String lexema, int linea, int columna) {
        if (resultado.getTokens().size() <= indice) {
            comprobar("TOKEN", false, "falta el token " + indice + " (" + tipo + ")");
            return;
        }
        ControladorCompiladorHydro.TokenAnalizado token = resultado.getTokens().get(indice);
        comprobar("TOKEN", tipo.equals(token.getTipo()),
                "el token " + indice + " debe ser " + tipo + " y fue " + token.getTipo());
        comprobar("TOKEN", lexema.equals(token.getLexema()),
                "el lexema del token " + indice + " debe ser '" + lexema + "' y fue '" + token.getLexema() + "'");
        comprobar("TOKEN", token.getLinea() == linea,
                "la línea del token " + indice + " debe ser " + linea + " y fue " + token.getLinea());
        comprobar("TOKEN", token.getColumna() == columna,
                "la columna del token " + indice + " debe ser " + columna + " y fue " + token.getColumna());
    }

    private static void comprobarSimbolo(ExtractorSimbolos.Simbolo simbolo, String identificador,
            String categoria, String tipo, int linea, int columna) {
        comprobar("SIMBOLO", identificador.equals(simbolo.getIdentificador()),
                "el identificador debe ser " + identificador + " y fue " + simbolo.getIdentificador());
        comprobar("SIMBOLO", categoria.equals(simbolo.getCategoria()),
                "la categoría de " + identificador + " debe ser " + categoria + " y fue " + simbolo.getCategoria());
        comprobar("SIMBOLO", tipo.equals(simbolo.getTipo()),
                "el tipo de " + identificador + " debe ser '" + tipo + "' y fue '" + simbolo.getTipo() + "'");
        comprobar("SIMBOLO", simbolo.getLinea() == linea,
                "la línea de " + identificador + " debe ser " + linea + " y fue " + simbolo.getLinea());
        comprobar("SIMBOLO", simbolo.getColumna() == columna,
                "la columna de " + identificador + " debe ser " + columna + " y fue " + simbolo.getColumna());
    }

    private static boolean contieneTipo(ControladorCompiladorHydro.ResultadoLexico resultado, String tipo) {
        return resultado != null && contieneTipo(resultado.getTokens(), tipo);
    }

    private static boolean contieneTipo(List<ControladorCompiladorHydro.TokenAnalizado> tokens, String tipo) {
        for (ControladorCompiladorHydro.TokenAnalizado token : tokens) {
            if (tipo.equals(token.getTipo())) {
                return true;
            }
        }
        return false;
    }

    private static boolean contieneLexema(List<ControladorCompiladorHydro.TokenAnalizado> tokens, String lexema) {
        for (ControladorCompiladorHydro.TokenAnalizado token : tokens) {
            if (lexema.equals(token.getLexema())) {
                return true;
            }
        }
        return false;
    }

    private static void comprobar(String prueba, boolean condicion, String detalle) {
        comprobaciones++;
        if (!condicion) {
            fallos.add("[" + prueba + "] " + detalle);
        }
    }
}
