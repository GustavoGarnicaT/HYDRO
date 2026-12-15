package codigo.ide;

import java.util.ArrayList;
import java.util.List;

/**
 * Pruebas enfocadas de las dos mejoras aprobadas de diagnóstico:
 * 1. Mensaje especializado de ';' faltante tras CADENA, número o ')'.
 * 2. Ausencia del ';' sintético engañoso en la forma recuperada ID ID error.
 *
 * No modifica contratos existentes; se ejecuta de forma independiente con:
 *   java -cp ... codigo.ide.PruebaMejorasDiagnosticoHydro
 */
public class PruebaMejorasDiagnosticoHydro {

    private static final String FALTA_PUNTO_COMA = "Falta ';' al final de la declaración.";
    private static final List<String> fallos = new ArrayList<String>();
    private static int comprobaciones = 0;

    public static void main(String[] args) {
        probarFaltaPuntoComaTrasCadena();
        probarFaltaPuntoComaTrasNumero();
        probarFaltaPuntoComaTrasParentesis();
        probarDeclaracionesBienTerminadas();
        probarFaltaPuntoComaGenuinaDeclaracion();
        probarSinPuntoComaSinteticoTrasPalabraReservada();
        probarSugerenciaConservadaSinPuntoComaSintetico();
        probarErroresAjenosNoSeSuprimen();
        probarFaltaPuntoComaGenuinaConErrata();

        System.out.println();
        System.out.println("Comprobaciones: " + comprobaciones);
        if (fallos.isEmpty()) {
            System.out.println("RESULTADO: TODAS LAS PRUEBAS DE MEJORAS PASARON");
        } else {
            for (String fallo : fallos) {
                System.out.println("  FALLO: " + fallo);
            }
            System.out.println("RESULTADO: " + fallos.size() + " FALLO(S)");
            System.exit(1);
        }
    }

    // ------------------------------------------------------------------
    // Mejora 1: ';' faltante tras CADENA
    // ------------------------------------------------------------------
    private static void probarFaltaPuntoComaTrasCadena() {
        ControladorCompiladorHydro.ResultadoSintactico alerta = analizar(
                "HYDRO { REGLA r { CUANDO 1 > 0 ENTONCES { ALERTA \"FUGA\" } } FIN; }");
        comprobar("CADENA-ALERTA", alerta.getMessages().size() == 1,
                "ALERTA sin ';' debe producir un solo diagnóstico");
        comprobar("CADENA-ALERTA", contieneMensaje(alerta, FALTA_PUNTO_COMA),
                "ALERTA sin ';' debe usar el mensaje especializado");
        comprobar("CADENA-ALERTA", contieneLexema(alerta, ";"),
                "el diagnóstico debe asociarse al ';' faltante");
        comprobar("CADENA-ALERTA", soloCodigoSIN01(alerta),
                "todos los diagnósticos deben conservar SIN_01");

        ControladorCompiladorHydro.ResultadoSintactico reporte = analizar(
                "HYDRO { REGLA r { CUANDO 1 > 0 ENTONCES { REPORTE \"Estado normal\" } } FIN; }");
        comprobar("CADENA-REPORTE", reporte.getMessages().size() == 1,
                "REPORTE sin ';' debe producir un solo diagnóstico");
        comprobar("CADENA-REPORTE", contieneMensaje(reporte, FALTA_PUNTO_COMA),
                "REPORTE sin ';' debe usar el mensaje especializado");
        comprobar("CADENA-REPORTE", contieneLexema(reporte, ";"),
                "el diagnóstico de REPORTE debe asociarse al ';' faltante");
        comprobar("CADENA-REPORTE", soloCodigoSIN01(reporte),
                "todos los diagnósticos deben conservar SIN_01");
    }

    // ------------------------------------------------------------------
    // Mejora 1: ';' faltante tras NUM_ENTERO / NUM_REAL
    // ------------------------------------------------------------------
    private static void probarFaltaPuntoComaTrasNumero() {
        ControladorCompiladorHydro.ResultadoSintactico entero = analizar(
                "HYDRO { REGLA r { CUANDO 1 > 0 ENTONCES { x = 5 } } FIN; }");
        comprobar("NUMERO-ENTERO", contieneMensaje(entero, FALTA_PUNTO_COMA),
                "una asignación entera sin ';' debe usar el mensaje especializado");

        ControladorCompiladorHydro.ResultadoSintactico real = analizar(
                "HYDRO { REGLA r { CUANDO 1 > 0 ENTONCES { x = 5.5 } } FIN; }");
        comprobar("NUMERO-REAL", contieneMensaje(real, FALTA_PUNTO_COMA),
                "una asignación real sin ';' debe usar el mensaje especializado");
    }

    // ------------------------------------------------------------------
    // Mejora 1: ';' faltante tras paréntesis de cierre
    // ------------------------------------------------------------------
    private static void probarFaltaPuntoComaTrasParentesis() {
        ControladorCompiladorHydro.ResultadoSintactico resultado = analizar(
                "HYDRO { REGLA r { CUANDO 1 > 0 ENTONCES { x = (5) } } FIN; }");
        comprobar("PARENTESIS", contieneMensaje(resultado, FALTA_PUNTO_COMA),
                "una asignación parentizada sin ';' debe usar el mensaje especializado");
        comprobar("PARENTESIS", contieneLexema(resultado, ";"),
                "el diagnóstico debe asociarse al ';' faltante");
    }

    // ------------------------------------------------------------------
    // Las formas bien terminadas no deben cambiar
    // ------------------------------------------------------------------
    private static void probarDeclaracionesBienTerminadas() {
        String[] validas = {
            "HYDRO { REGLA r { CUANDO 1 > 0 ENTONCES { ALERTA \"ok\"; } } FIN; }",
            "HYDRO { REGLA r { CUANDO 1 > 0 ENTONCES { REPORTE \"ok\"; } } FIN; }",
            "HYDRO { REGLA r { CUANDO 1 > 0 ENTONCES { x = 5; } } FIN; }",
            "HYDRO { REGLA r { CUANDO 1 > 0 ENTONCES { x = (5); } } FIN; }"
        };
        for (String fuente : validas) {
            ControladorCompiladorHydro.ResultadoSintactico resultado = analizar(fuente);
            comprobar("VALIDO", resultado.isSuccess(),
                    "un programa bien terminado debe analizarse: " + fuente);
            comprobar("VALIDO", resultado.getMessages().isEmpty(),
                    "un programa bien terminado no debe producir diagnósticos: " + fuente);
            comprobar("VALIDO", resultado.getAst() != null,
                    "un programa bien terminado debe generar AST: " + fuente);
        }
    }

    // ------------------------------------------------------------------
    // La falta de ';' en una declaración real se conserva
    // ------------------------------------------------------------------
    private static void probarFaltaPuntoComaGenuinaDeclaracion() {
        ControladorCompiladorHydro.ResultadoSintactico resultado = analizar(
                "HYDRO { ZONA z1 FIN; }");
        comprobar("DECL-GENUINA", resultado.getMessages().size() == 1,
                "la declaración sin ';' debe producir un solo diagnóstico");
        comprobar("DECL-GENUINA", contieneMensaje(resultado, FALTA_PUNTO_COMA),
                "la declaración sin ';' debe conservar el mensaje especializado");
        comprobar("DECL-GENUINA", contieneLexemaEn(resultado, ";", 0, 15),
                "el ';' faltante debe ubicarse tras z1");
    }

    // ------------------------------------------------------------------
    // Mejora 2: no emitir ';' sintético tras palabra reservada mal escrita
    // ------------------------------------------------------------------
    private static void probarSinPuntoComaSinteticoTrasPalabraReservada() {
        ControladorCompiladorHydro.ResultadoSintactico regla = analizar(
                "HYDRO { REGLAA r { CUANDO 1 > 0 ENTONCES { } } FIN; }");
        comprobar("ERRATA-REGLA", contieneMensajeParaLexema(regla, "REGLAA",
                        "¿Quisiste escribir \"REGLA\"?"),
                "debe conservarse la sugerencia REGLA para REGLAA");
        comprobar("ERRATA-REGLA", !contieneMensaje(regla, FALTA_PUNTO_COMA),
                "no debe inventarse un ';' faltante tras la errata de REGLA");
        comprobar("ERRATA-REGLA", soloCodigoSIN01(regla),
                "la errata debe conservar SIN_01");
    }

    private static void probarSugerenciaConservadaSinPuntoComaSintetico() {
        ControladorCompiladorHydro.ResultadoSintactico sensor = analizar(
                "HYDRO { SENSRO s : FLUJO; FIN; }");
        comprobar("ERRATA-SENSOR", contieneMensajeParaLexema(sensor, "SENSRO",
                        "¿Quisiste escribir \"SENSOR\"?"),
                "debe conservarse la sugerencia SENSOR para SENSRO");
        comprobar("ERRATA-SENSOR", !contieneMensaje(sensor, FALTA_PUNTO_COMA),
                "no debe inventarse un ';' faltante cuando el tipo es inválido");
    }

    // ------------------------------------------------------------------
    // Mejora 2: los errores reales no se suprimen
    // ------------------------------------------------------------------
    private static void probarErroresAjenosNoSeSuprimen() {
        ControladorCompiladorHydro.ResultadoSintactico tipo = analizar(
                "HYDRO { SENSRO s : FLUJO; FIN; }");
        comprobar("NO-SUPRIME", contieneMensajeParaLexema(tipo, "FLUJO", "Token inesperado"),
                "el tipo inválido FLUJO debe seguir reportándose");

        ControladorCompiladorHydro.ResultadoSintactico bloque = analizar(
                "HYDRO { ZONA z1 { } FIN; }");
        comprobar("NO-SUPRIME", contieneMensaje(bloque, FALTA_PUNTO_COMA),
                "una declaración real sin ';' no debe perder su diagnóstico");

        ControladorCompiladorHydro.ResultadoSintactico valida = analizar(
                "HYDRO { VALVLA v; FIN; }");
        comprobar("NO-SUPRIME", contieneMensajeParaLexema(valida, "VALVLA",
                        "¿Quisiste escribir \"VALVULA\"?"),
                "la sugerencia de una errata válida debe conservarse");
    }

    // ------------------------------------------------------------------
    // Mejora 2: una falta de ';' real junto a una errata no se pierde
    // ------------------------------------------------------------------
    private static void probarFaltaPuntoComaGenuinaConErrata() {
        ControladorCompiladorHydro.ResultadoSintactico resultado = analizar(
                "HYDRO { SENSRO s FIN; }");
        comprobar("ERRATA+PC", contieneMensajeParaLexema(resultado, "SENSRO",
                        "¿Quisiste escribir \"SENSOR\"?"),
                "debe conservarse la sugerencia SENSOR");
        comprobar("ERRATA+PC", contieneMensaje(resultado, FALTA_PUNTO_COMA),
                "debe conservarse la falta de ';' real tras el nombre");
    }

    // ------------------------------------------------------------------
    // Utilidades
    // ------------------------------------------------------------------
    private static ControladorCompiladorHydro.ResultadoSintactico analizar(String fuente) {
        ControladorCompiladorHydro controlador = new ControladorCompiladorHydro();
        ControladorCompiladorHydro.ResultadoLexico lexico = controlador.analizarLexico(fuente);
        return controlador.analizarSintactico(fuente, lexico);
    }

    private static boolean contieneMensaje(
            ControladorCompiladorHydro.ResultadoSintactico resultado, String texto) {
        for (ControladorCompiladorHydro.MensajeDiagnostico mensaje : resultado.getMessages()) {
            if (mensaje.getMensaje() != null && mensaje.getMensaje().contains(texto)) {
                return true;
            }
        }
        return false;
    }

    private static boolean contieneMensajeParaLexema(
            ControladorCompiladorHydro.ResultadoSintactico resultado, String lexema, String texto) {
        for (ControladorCompiladorHydro.MensajeDiagnostico mensaje : resultado.getMessages()) {
            if (lexema.equals(mensaje.getLexema()) && mensaje.getMensaje() != null
                    && mensaje.getMensaje().contains(texto)) {
                return true;
            }
        }
        return false;
    }

    private static boolean contieneLexema(
            ControladorCompiladorHydro.ResultadoSintactico resultado, String lexema) {
        for (ControladorCompiladorHydro.MensajeDiagnostico mensaje : resultado.getMessages()) {
            if (lexema.equals(mensaje.getLexema())) {
                return true;
            }
        }
        return false;
    }

    private static boolean contieneLexemaEn(
            ControladorCompiladorHydro.ResultadoSintactico resultado, String lexema,
            int linea, int columna) {
        for (ControladorCompiladorHydro.MensajeDiagnostico mensaje : resultado.getMessages()) {
            if (lexema.equals(mensaje.getLexema()) && mensaje.getLinea() == linea
                    && mensaje.getColumna() == columna) {
                return true;
            }
        }
        return false;
    }

    private static boolean soloCodigoSIN01(
            ControladorCompiladorHydro.ResultadoSintactico resultado) {
        for (ControladorCompiladorHydro.MensajeDiagnostico mensaje : resultado.getMessages()) {
            if ("Sintáctico".equals(mensaje.getTipo())
                    && !"SIN_01".equals(mensaje.getCodigo())) {
                return false;
            }
        }
        return true;
    }

    private static void comprobar(String prueba, boolean condicion, String detalle) {
        comprobaciones++;
        if (!condicion) {
            fallos.add(prueba + ": " + detalle);
        }
    }
}
