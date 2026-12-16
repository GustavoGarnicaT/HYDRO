package codigo.ide;

import codigo.ErrorHYDRO;
import codigo.Sintax;
import codigo.ast.Programa;
import codigo.ide.astgrafo.PanelGrafoAst;
import codigo.ide.derivacion.ArbolDerivacion;
import codigo.ide.derivacion.CatalogoProduccionesHydro;
import codigo.ide.derivacion.ConstructorArbolDerivacion;
import codigo.ide.derivacion.NodoDerivacion;
import codigo.ide.derivacion.PanelDerivacion;
import codigo.semantica.ResultadoSemantico;
import java.awt.GraphicsEnvironment;
import java.io.StringReader;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.List;
import javax.swing.JLabel;
import javax.swing.JTabbedPane;
import javax.swing.JTree;
import javax.swing.SwingUtilities;
import javax.swing.tree.DefaultMutableTreeNode;

/**
 * Pruebas unitarias y de integración para el árbol de derivación real de HYDRO
 * y regresión semántica/UI básica sin modificar archivos generados.
 */
public class PruebaDerivacionHydro {

    private static final List<String> fallos = new ArrayList<String>();
    private static int comprobaciones = 0;

    public static void main(String[] args) {
        try {
            probarCatalogo73Producciones();
            probarProgramaMinimoValido();
            probarMultiplesDeclaraciones();
            probarExpresionesYCondicionesAnidadas();
            probarProduccionesEpsilonGenuinas();
            probarErrorSintacticoRecuperable();
            probarDeclaracionesDespuesDeRecuperacion();
            probarErrorSintacticoIrrecuperable();
            probarErrorLexicoZON();
            probarOrdenHijosYLexemasTerminales();
            probarSeparacionAstYDerivacion();
            probarRegresionSemanticaEndToEnd();
            probarIntegracionUiDerivacion();
        } catch (Throwable t) {
            fallos.add("Excepción no controlada: " + t.getClass().getName() + ": " + t.getMessage());
            t.printStackTrace(System.out);
        }

        System.out.println();
        System.out.println("==============================================");
        System.out.println("  PRUEBAS DE DERIVACIÓN HYDRO");
        System.out.println("==============================================");
        System.out.println("Comprobaciones: " + comprobaciones);
        System.out.println("Fallos: " + fallos.size());
        if (fallos.isEmpty()) {
            System.out.println("RESULTADO: OK");
        } else {
            System.out.println("RESULTADO: FALLOS");
            for (String fallo : fallos) {
                System.out.println(" - " + fallo);
            }
        }
        System.out.println("==============================================");
        if (!fallos.isEmpty()) {
            System.exit(1);
        }
    }

    // 1) Catálogo completo de 73 producciones
    private static void probarCatalogo73Producciones() {
        List<CatalogoProduccionesHydro.Produccion> todas = CatalogoProduccionesHydro.obtenerTodas();
        afirmar("CAT-73", CatalogoProduccionesHydro.total() == 73, "el catálogo debe tener exactamente 73 producciones");
        afirmar("CAT-73", todas.size() == 73, "obtenerTodas() debe devolver 73 entradas");
        Sintax parser = new Sintax(new ScannerTokensHydro(new ArrayList<ControladorCompiladorHydro.TokenAnalizado>(), ""));
        List<String> erroresValidacion = CatalogoProduccionesHydro.validarContraParser(parser);
        afirmar("CAT-73", erroresValidacion.isEmpty(),
                "el catálogo debe coincidir exactamente con _production_table de Sintax: " + erroresValidacion);

        int vacias = 0;
        for (int i = 0; i < 73; i++) {
            CatalogoProduccionesHydro.Produccion p = CatalogoProduccionesHydro.porNumero(i);
            afirmar("CAT-73", p != null && p.getNumero() == i, "producción #" + i + " debe existir");
            if (p != null) {
                afirmar("CAT-73", p.getLhs() != null && !p.getLhs().isEmpty(), "LHS no vacío en #" + i);
                if (p.getRhsSize() == 0) {
                    vacias++;
                    afirmar("CAT-73", i == 4 || i == 32, "solo producciones 4 y 32 deben tener RHS vacío, encontrada #" + i);
                    afirmar("CAT-73", p.getTexto().contains("ε"), "producción vacía #" + i + " debe mostrar ε");
                }
            }
        }
        afirmar("CAT-73", vacias == 2, "deben existir exactamente 2 producciones épsilon en la gramática");
    }

    // 2) Programa mínimo válido
    private static void probarProgramaMinimoValido() {
        String fuente = "HYDRO {\n    FIN;\n}\n";
        ControladorCompiladorHydro.ResultadoSintactico syn = compilar(fuente);
        afirmar("MIN", syn.isSuccess(), "el programa mínimo debe compilar sintácticamente");
        ArbolDerivacion arbol = syn.getDerivacion();
        afirmar("MIN", arbol != null, "debe existir ArbolDerivacion");
        if (arbol == null) return;
        afirmar("MIN", arbol.esExitosa(), "la derivación debe ser exitosa");
        afirmar("MIN", arbol.isCompleta(), "la derivación debe ser completa");
        afirmar("MIN", !arbol.isErrorSintactico(), "no debe haber error sintáctico");
        afirmar("MIN", !arbol.isErrorLexico(), "no debe haber error léxico");
        afirmar("MIN", !arbol.isErrorIrrecuperable(), "no debe haber error irrecuperable");

        NodoDerivacion raiz = arbol.getRaiz();
        afirmar("MIN", raiz != null && "$START".equals(raiz.getSimbolo()) && raiz.getProduccion() == 0,
                "la raíz debe ser $START (producción 0)");
        if (raiz != null) {
            afirmar("MIN", raiz.getHijos().size() == 2, "$START debe tener 2 hijos (PROGRAMA, EOF)");
            afirmar("MIN", "PROGRAMA".equals(raiz.getHijos().get(0).getSimbolo()), "primer hijo debe ser PROGRAMA");
            afirmar("MIN", "EOF".equals(raiz.getHijos().get(1).getSimbolo()), "segundo hijo debe ser EOF");
        }
    }

    // 3) Múltiples declaraciones
    private static void probarMultiplesDeclaraciones() {
        String fuente = "HYDRO {\n"
                + "    ZONA z1;\n"
                + "    TUBERIA t1;\n"
                + "    NODO n1;\n"
                + "    SENSOR s1 : PRESION;\n"
                + "    VALVULA v1;\n"
                + "    COMPUERTA c1;\n"
                + "    REGLA r1 { CUANDO s1 > 10 ENTONCES { ALERTA \"alerta\"; } }\n"
                + "    FIN;\n"
                + "}\n";
        ControladorCompiladorHydro.ResultadoSintactico syn = compilar(fuente);
        afirmar("DECLS", syn.isSuccess(), "programa con múltiples declaraciones debe compilar");
        ArbolDerivacion arbol = syn.getDerivacion();
        afirmar("DECLS", arbol != null && arbol.esExitosa(), "derivación debe ser exitosa");
        if (arbol == null) return;

        List<NodoDerivacion> decls = buscarPorProduccion(arbol.getRaiz(), 11); // KW_ZONA ID ;
        afirmar("DECLS", decls.size() == 1, "debe haber 1 declaración ZONA");
        afirmar("DECLS", buscarPorProduccion(arbol.getRaiz(), 13).size() == 1, "debe haber 1 declaración TUBERIA");
        afirmar("DECLS", buscarPorProduccion(arbol.getRaiz(), 15).size() == 1, "debe haber 1 declaración NODO");
        afirmar("DECLS", buscarPorProduccion(arbol.getRaiz(), 17).size() == 1, "debe haber 1 declaración SENSOR");
        afirmar("DECLS", buscarPorProduccion(arbol.getRaiz(), 19).size() == 1, "debe haber 1 declaración VALVULA");
        afirmar("DECLS", buscarPorProduccion(arbol.getRaiz(), 21).size() == 1, "debe haber 1 declaración COMPUERTA");
        afirmar("DECLS", buscarPorProduccion(arbol.getRaiz(), 29).size() == 1, "debe haber 1 REGLA_DECL");
    }

    // 4) Expresiones y condiciones anidadas
    private static void probarExpresionesYCondicionesAnidadas() {
        String fuente = "HYDRO {\n"
                + "    SENSOR s1 : PRESION;\n"
                + "    SENSOR s2 : CAUDAL;\n"
                + "    SENSOR s3 : GAS;\n"
                + "    REGLA r1 {\n"
                + "        CUANDO ((s1 + 2) * 3) > (10 - 1) Y NO (s2 <= 4.5 O s3 == 0)\n"
                + "        ENTONCES {\n"
                + "            s1 = (s2 + 1) / 2;\n"
                + "        }\n"
                + "    }\n"
                + "    FIN;\n"
                + "}\n";
        ControladorCompiladorHydro.ResultadoSintactico syn = compilar(fuente);
        afirmar("ANID", syn.isSuccess(), "expresiones y condiciones anidadas deben compilar");
        ArbolDerivacion arbol = syn.getDerivacion();
        afirmar("ANID", arbol != null && arbol.esExitosa(), "derivación de expresiones anidadas debe ser exitosa");
        if (arbol == null) return;

        afirmar("ANID", !buscarPorProduccion(arbol.getRaiz(), 49).isEmpty(), "debe usar CONDICION_O ::= CONDICION_O OP_LOGICO_O CONDICION_Y");
        afirmar("ANID", !buscarPorProduccion(arbol.getRaiz(), 51).isEmpty(), "debe usar CONDICION_Y ::= CONDICION_Y OP_LOGICO_Y CONDICION_NO");
        afirmar("ANID", !buscarPorProduccion(arbol.getRaiz(), 53).isEmpty(), "debe usar CONDICION_NO ::= OP_LOGICO_NO CONDICION_NO");
        afirmar("ANID", !buscarPorProduccion(arbol.getRaiz(), 56).isEmpty(), "debe usar CONDICION_REL ::= ( CONDICION )");
        afirmar("ANID", !buscarPorProduccion(arbol.getRaiz(), 63).isEmpty(), "debe usar EXPRESION suma");
        afirmar("ANID", !buscarPorProduccion(arbol.getRaiz(), 64).isEmpty(), "debe usar EXPRESION resta");
        afirmar("ANID", !buscarPorProduccion(arbol.getRaiz(), 66).isEmpty(), "debe usar TERMINO multiplicación");
        afirmar("ANID", !buscarPorProduccion(arbol.getRaiz(), 67).isEmpty(), "debe usar TERMINO división");
        afirmar("ANID", !buscarPorProduccion(arbol.getRaiz(), 72).isEmpty(), "debe usar FACTOR ::= ( EXPRESION )");
    }

    // 5) Producciones épsilon genuinas
    private static void probarProduccionesEpsilonGenuinas() {
        String fuente = "HYDRO {\n"
                + "    SENSOR s1 : PRESION;\n"
                + "    REGLA r1 { CUANDO s1 > 0 ENTONCES { } }\n"
                + "    FIN;\n"
                + "}\n";
        ControladorCompiladorHydro.ResultadoSintactico syn = compilar(fuente);
        afirmar("EPS", syn.isSuccess(), "regla con acciones vacías debe ser válida");
        ArbolDerivacion arbol = syn.getDerivacion();
        afirmar("EPS", arbol != null && arbol.esExitosa(), "derivación debe ser exitosa");
        if (arbol == null) return;

        List<NodoDerivacion> todos = todosNodos(arbol.getRaiz());
        int epsilons = 0;
        for (NodoDerivacion n : todos) {
            if (n.getTipo() == NodoDerivacion.Tipo.EPSILON) {
                epsilons++;
                afirmar("EPS", "ε".equals(n.getSimbolo()), "el nodo épsilon debe tener símbolo ε");
            }
            if (n.getTipo() == NodoDerivacion.Tipo.NO_TERMINAL && n.getProduccion() != 4 && n.getProduccion() != 32) {
                for (NodoDerivacion h : n.getHijos()) {
                    afirmar("EPS", h.getTipo() != NodoDerivacion.Tipo.EPSILON,
                            "solo las producciones 4 y 32 deben contener ε, falló en #" + n.getProduccion());
                }
            }
        }
        afirmar("EPS", epsilons == 2, "deben aparecer exactamente 2 nodos ε (ELEMENTOS vacío y ACCIONES vacío)");
    }

    // 6) Error sintáctico recuperable
    private static void probarErrorSintacticoRecuperable() {
        String fuente = "HYDRO {\n    ZONA z1\n    FIN;\n}\n";
        ControladorCompiladorHydro.ResultadoSintactico syn = compilar(fuente);
        afirmar("REC", !syn.isSuccess(), "error sintáctico recuperable no debe marcar éxito");
        afirmar("REC", syn.getAst() == null, "AST debe ser null cuando hay error sintáctico");
        ArbolDerivacion arbol = syn.getDerivacion();
        afirmar("REC", arbol != null, "debe capturarse ArbolDerivacion en error recuperable");
        if (arbol == null) return;

        afirmar("REC", arbol.isCompleta(), "el parser debe completar $START tras recuperarse");
        afirmar("REC", arbol.isErrorSintactico(), "debe marcar errorSintactico");
        afirmar("REC", arbol.isRecuperada(), "debe marcar isRecuperada()");
        afirmar("REC", !arbol.isErrorIrrecuperable(), "no debe marcar errorIrrecuperable");
        afirmar("REC", !arbol.esExitosa(), "esExitosa() debe ser false");

        boolean tieneNodoError = false;
        for (NodoDerivacion n : todosNodos(arbol.getRaiz())) {
            if (n.getTipo() == NodoDerivacion.Tipo.ERROR) {
                tieneNodoError = true;
                break;
            }
        }
        afirmar("REC", tieneNodoError, "el árbol de derivación debe contener al menos un nodo ERROR explícito");
    }

    // 7) Declaraciones válidas después de un punto de recuperación
    private static void probarDeclaracionesDespuesDeRecuperacion() {
        String fuente = "HYDRO {\n"
                + "    ZONA z1\n"
                + "    TUBERIA t1;\n"
                + "    SENSOR s1 : CAUDAL;\n"
                + "    FIN;\n"
                + "}\n";
        ControladorCompiladorHydro.ResultadoSintactico syn = compilar(fuente);
        afirmar("REC-POST", !syn.isSuccess(), "la compilación con falta de ';' debe fallar");
        ArbolDerivacion arbol = syn.getDerivacion();
        afirmar("REC-POST", arbol != null && arbol.isCompleta() && arbol.isRecuperada(),
                "debe recuperarse y completar la derivación");
        if (arbol == null) return;

        List<String> terminales = recolectarLexemasTerminales(arbol.getRaiz());
        afirmar("REC-POST", terminales.contains("t1"), "la derivación debe incluir la declaración t1 posterior al error");
        afirmar("REC-POST", terminales.contains("s1"), "la derivación debe incluir la declaración s1 posterior al error");
        afirmar("REC-POST", !buscarPorProduccion(arbol.getRaiz(), 13).isEmpty(),
                "debe existir reducción DECLARACION ::= KW_TUBERIA ID DEL_PUNTO_COMA tras la recuperación");
        afirmar("REC-POST", !buscarPorProduccion(arbol.getRaiz(), 17).isEmpty(),
                "debe existir reducción DECLARACION ::= KW_SENSOR ... tras la recuperación");
    }

    // 8) Error sintáctico irrecuperable
    private static void probarErrorSintacticoIrrecuperable() {
        String fuente = "HYDRO {\n    ZONA z1;\n    SENSOR s1 : PRESION;\n    ZONA\n";
        ControladorCompiladorHydro.ResultadoSintactico syn = compilar(fuente);
        afirmar("IRREC", !syn.isSuccess(), "error irrecuperable debe fallar");
        afirmar("IRREC", syn.getAst() == null, "AST debe ser null");
        ArbolDerivacion arbol = syn.getDerivacion();
        afirmar("IRREC", arbol != null, "debe haber ArbolDerivacion parcial");
        if (arbol == null) return;

        afirmar("IRREC", !arbol.isCompleta(), "no debe marcar completa en error irrecuperable");
        afirmar("IRREC", arbol.isErrorSintactico(), "debe marcar errorSintactico");
        afirmar("IRREC", arbol.isErrorIrrecuperable(), "debe marcar errorIrrecuperable");
        afirmar("IRREC", !arbol.esExitosa(), "esExitosa() debe ser false");
        afirmar("IRREC", arbol.getRaiz() != null && "DERIVACIÓN_PARCIAL".equals(arbol.getRaiz().getSimbolo()),
                "la raíz parcial debe ser DERIVACIÓN_PARCIAL y no un $START fabricado");
        afirmar("IRREC", !arbol.getRaiz().getHijos().isEmpty(),
                "la derivación parcial debe conservar los subárboles ya reducidos (z1, s1)");
        List<String> lexemas = recolectarLexemasTerminales(arbol.getRaiz());
        afirmar("IRREC", lexemas.contains("z1") && lexemas.contains("s1"),
                "los subárboles parciales deben conservar z1 y s1");
    }

    // 9) Error léxico como ZON
    private static void probarErrorLexicoZON() {
        String fuente = "HYDRO {\n    ZON z1;\n    ZONA z2;\n    FIN;\n}\n";
        ControladorCompiladorHydro controlador = new ControladorCompiladorHydro();
        ControladorCompiladorHydro.ResultadoLexico lex = controlador.analizarLexico(fuente);
        afirmar("LEX-ZON", lex.hasErrors(), "ZON debe producir error léxico");
        boolean tieneErrLex09 = false;
        for (ErrorHYDRO e : lex.getErrors()) {
            if ("ERR_LEX_09".equals(e.getCodigo()) && "ZON".equals(e.getLexema())) {
                tieneErrLex09 = true;
            }
        }
        afirmar("LEX-ZON", tieneErrLex09, "ZON debe diagnosticarse como ERR_LEX_09");

        ControladorCompiladorHydro.ResultadoSintactico syn = controlador.analizarSintactico(fuente, lex);
        afirmar("LEX-ZON", !syn.isSuccess(), "con error léxico la compilación no es exitosa");
        afirmar("LEX-ZON", syn.getAst() == null, "AST debe ser null con error léxico");
        ArbolDerivacion arbol = syn.getDerivacion();
        afirmar("LEX-ZON", arbol != null, "debe generarse ArbolDerivacion");
        if (arbol == null) return;

        afirmar("LEX-ZON", arbol.isErrorLexico(), "el árbol debe reflejar errorLexico=true");
        afirmar("LEX-ZON", !arbol.esExitosa(), "esExitosa() debe ser false con error léxico");
        afirmar("LEX-ZON", arbol.getMensajeEstado().toLowerCase().contains("léxico"),
                "el mensaje de estado debe indicar error léxico");
        List<String> lexemas = recolectarLexemasTerminales(arbol.getRaiz());
        afirmar("LEX-ZON", lexemas.contains("z2"), "el segmento válido z2 debe conservarse en la derivación");
    }

    // 10) Orden izquierdo-a-derecho de hijos y lexemas terminales reales
    private static void probarOrdenHijosYLexemasTerminales() {
        String fuente = "HYDRO {\n    ZONA zona_norte;\n    FIN;\n}\n";
        ControladorCompiladorHydro.ResultadoSintactico syn = compilar(fuente);
        ArbolDerivacion arbol = syn.getDerivacion();
        afirmar("ORD", arbol != null && arbol.esExitosa(), "derivación debe ser exitosa");
        if (arbol == null) return;

        NodoDerivacion programa = arbol.getRaiz().getHijos().get(0);
        afirmar("ORD", "PROGRAMA".equals(programa.getSimbolo()) && programa.getProduccion() == 1,
                "hijo de $START debe ser PROGRAMA (p1)");
        List<NodoDerivacion> hijosProg = programa.getHijos();
        afirmar("ORD", hijosProg.size() == 6, "PROGRAMA p1 debe tener 6 hijos en orden");
        if (hijosProg.size() == 6) {
            afirmar("ORD", "KW_HYDRO".equals(hijosProg.get(0).getSimbolo()) && "HYDRO".equals(hijosProg.get(0).getLexema()), "hijo 0 = KW_HYDRO");
            afirmar("ORD", "DEL_LLAVE_ABRE".equals(hijosProg.get(1).getSimbolo()) && "{".equals(hijosProg.get(1).getLexema()), "hijo 1 = {");
            afirmar("ORD", "ELEMENTOS".equals(hijosProg.get(2).getSimbolo()), "hijo 2 = ELEMENTOS");
            afirmar("ORD", "KW_FIN".equals(hijosProg.get(3).getSimbolo()) && "FIN".equals(hijosProg.get(3).getLexema()), "hijo 3 = FIN");
            afirmar("ORD", "DEL_PUNTO_COMA".equals(hijosProg.get(4).getSimbolo()) && ";".equals(hijosProg.get(4).getLexema()), "hijo 4 = ;");
            afirmar("ORD", "DEL_LLAVE_CIERRA".equals(hijosProg.get(5).getSimbolo()) && "}".equals(hijosProg.get(5).getLexema()), "hijo 5 = }");
        }
        List<NodoDerivacion> decls = buscarPorProduccion(programa, 11);
        afirmar("ORD", decls.size() == 1, "debe existir 1 nodo DECLARACION p11");
        if (!decls.isEmpty()) {
            List<NodoDerivacion> hd = decls.get(0).getHijos();
            afirmar("ORD", hd.size() == 3, "DECLARACION p11 debe tener 3 hijos");
            afirmar("ORD", "ZONA".equals(hd.get(0).getLexema()), "lexema 0 debe ser ZONA");
            afirmar("ORD", "zona_norte".equals(hd.get(1).getLexema()), "lexema 1 debe ser zona_norte");
            afirmar("ORD", ";".equals(hd.get(2).getLexema()), "lexema 2 debe ser ;");
            afirmar("ORD", hd.get(1).tienePosicion() && hd.get(1).getLinea1() == 2, "zona_norte debe conservar línea 2");
        }
    }

    // 11) Separación entre AST y árbol de derivación
    private static void probarSeparacionAstYDerivacion() {
        String fuente = "HYDRO { ZONA z1; FIN; }";
        ControladorCompiladorHydro.ResultadoSintactico syn = compilar(fuente);
        Programa ast = syn.getAst();
        ArbolDerivacion deriv = syn.getDerivacion();
        afirmar("SEP", ast != null && deriv != null, "deben existir AST y ArbolDerivacion");

        ConstructorArbolAst ctorAst = new ConstructorArbolAst();
        DefaultMutableTreeNode nodoAst = ctorAst.construir(ast);
        ConstructorArbolDerivacion ctorDer = new ConstructorArbolDerivacion();
        DefaultMutableTreeNode nodoDer = ctorDer.construir(deriv);

        afirmar("SEP", String.valueOf(nodoAst.getUserObject()).contains("AST"),
                "el árbol AST debe etiquetarse como AST");
        afirmar("SEP", nodoDer.getUserObject() instanceof ConstructorArbolDerivacion.InfoNodo,
                "el árbol de derivación debe usar InfoNodo propio");
        ConstructorArbolDerivacion.InfoNodo infoRoot = (ConstructorArbolDerivacion.InfoNodo) nodoDer.getUserObject();
        afirmar("SEP", "$START".equals(infoRoot.simbolo) && infoRoot.produccion == 0,
                "la raíz de derivación debe ser $START #0 y no el AST");
    }

    // 12) Regresión semántica end-to-end SEM_01, SEM_02, SEM_03
    private static void probarRegresionSemanticaEndToEnd() {
        ControladorCompiladorHydro ctrl = new ControladorCompiladorHydro();

        // SEM_01: identificador duplicado
        String fSem01 = "HYDRO { ZONA z1; ZONA z1; FIN; }";
        ControladorCompiladorHydro.ResultadoSintactico s1 = ctrl.analizarSintactico(fSem01, ctrl.analizarLexico(fSem01));
        afirmar("SEM01", s1.isSuccess() && s1.getDerivacion() != null && s1.getDerivacion().esExitosa(),
                "SEM_01 es sintácticamente válido y su derivación debe ser exitosa");
        ResultadoSemantico r1 = ctrl.analizarSemantico(s1.getAst());
        afirmar("SEM01", tieneCodigoSemantico(r1, "SEM_01"), "debe detectarse SEM_01");

        // SEM_02: identificador no declarado
        String fSem02 = "HYDRO { REGLA r1 { CUANDO s_no_existe > 5 ENTONCES { ALERTA \"x\"; } } FIN; }";
        ControladorCompiladorHydro.ResultadoSintactico s2 = ctrl.analizarSintactico(fSem02, ctrl.analizarLexico(fSem02));
        afirmar("SEM02", s2.isSuccess() && s2.getDerivacion() != null && s2.getDerivacion().esExitosa(),
                "SEM_02 es sintácticamente válido y su derivación debe ser exitosa");
        ResultadoSemantico r2 = ctrl.analizarSemantico(s2.getAst());
        afirmar("SEM02", tieneCodigoSemantico(r2, "SEM_02"), "debe detectarse SEM_02");

        // SEM_03: uso incompatible de categoría (ZONA en expresión numérica o asignación a ZONA)
        String fSem03 = "HYDRO { ZONA z1; REGLA r1 { CUANDO z1 > 5 ENTONCES { z1 = 1; } } FIN; }";
        ControladorCompiladorHydro.ResultadoSintactico s3 = ctrl.analizarSintactico(fSem03, ctrl.analizarLexico(fSem03));
        afirmar("SEM03", s3.isSuccess() && s3.getDerivacion() != null && s3.getDerivacion().esExitosa(),
                "SEM_03 es sintácticamente válido y su derivación debe ser exitosa");
        ResultadoSemantico r3 = ctrl.analizarSemantico(s3.getAst());
        afirmar("SEM03", tieneCodigoSemantico(r3, "SEM_03"), "debe detectarse SEM_03");
    }

    // 13) Integración UI de PanelDerivacion en VentanaPrincipalHydro
    private static void probarIntegracionUiDerivacion() throws Exception {
        if (GraphicsEnvironment.isHeadless()) {
            System.out.println("UI-DERIVACION: entorno headless, se verifica PanelDerivacion sin JFrame.");
            PanelDerivacion panel = new PanelDerivacion();
            ControladorCompiladorHydro.ResultadoSintactico syn = compilar("HYDRO { ZONA z1; FIN; }");
            panel.mostrarArbol(syn.getDerivacion());
            afirmar("UI-HEADLESS", panel.getComponentCount() > 0, "PanelDerivacion debe construir sus componentes");
            return;
        }

        final VentanaPrincipalHydro[] ref = new VentanaPrincipalHydro[1];
        SwingUtilities.invokeAndWait(() -> {
            ref[0] = new VentanaPrincipalHydro();
        });
        VentanaPrincipalHydro v = ref[0];
        try {
            Field fPestanas = VentanaPrincipalHydro.class.getDeclaredField("pestanasSalida");
            Field fPanelDer = VentanaPrincipalHydro.class.getDeclaredField("panelDerivacion");
            Field fPanelAst = VentanaPrincipalHydro.class.getDeclaredField("panelGrafoAst");
            Field fEditor = VentanaPrincipalHydro.class.getDeclaredField("editor");
            Method mCompilar = VentanaPrincipalHydro.class.getDeclaredMethod("ejecutarCompilacion");
            fPestanas.setAccessible(true);
            fPanelDer.setAccessible(true);
            fPanelAst.setAccessible(true);
            fEditor.setAccessible(true);
            mCompilar.setAccessible(true);

            JTabbedPane pestanas = (JTabbedPane) fPestanas.get(v);
            PanelDerivacion panelDer = (PanelDerivacion) fPanelDer.get(v);
            PanelGrafoAst panelAst = (PanelGrafoAst) fPanelAst.get(v);
            org.fife.ui.rsyntaxtextarea.RSyntaxTextArea editor = (org.fife.ui.rsyntaxtextarea.RSyntaxTextArea) fEditor.get(v);

            int idxAst = pestanas.indexOfTab("AST");
            int idxDer = pestanas.indexOfTab("Derivación");
            afirmar("UI", idxAst >= 0, "debe existir pestaña AST");
            afirmar("UI", idxDer >= 0 && idxDer != idxAst, "debe existir pestaña Derivación separada de AST");
            afirmar("UI", pestanas.getComponentAt(idxDer) == panelDer, "la pestaña Derivación debe alojar PanelDerivacion");
            afirmar("UI", pestanas.indexOfTab("Tokens") >= 0 && pestanas.indexOfTab("Símbolos") >= 0,
                    "deben conservarse las pestañas Tokens y Símbolos");

            Field fEstado = PanelDerivacion.class.getDeclaredField("estado");
            Field fArbolDer = PanelDerivacion.class.getDeclaredField("arbol");
            fEstado.setAccessible(true);
            fArbolDer.setAccessible(true);
            JLabel lblEstado = (JLabel) fEstado.get(panelDer);
            JTree arbolDer = (JTree) fArbolDer.get(panelDer);

            // Secuencia A: compilar programa válido -> aparece árbol de derivación
            SwingUtilities.invokeAndWait(() -> {
                editor.setText("HYDRO { ZONA z1; FIN; }");
                try {
                    mCompilar.invoke(v);
                } catch (Exception ex) {
                    throw new RuntimeException(ex);
                }
            });
            afirmar("UI-SEQ-A", panelDer.tieneArbolMostrado(), "A: debe mostrarse árbol de derivación tras compilar programa válido");
            afirmar("UI-SEQ-A", lblEstado.getText().contains("Derivación completa"),
                    "A: estado debe indicar derivación completa: " + lblEstado.getText());
            afirmar("UI-SEQ-A", arbolDer.getModel().getRoot().toString().equals("$START"),
                    "A: raíz visible de derivación debe ser $START");
            afirmar("UI-SEQ-A", ((javax.swing.tree.TreeNode) arbolDer.getModel().getRoot()).getChildCount() > 0,
                    "A: el árbol visible debe tener hijos");
            afirmar("UI-SEQ-A", panelAst.getLienzo().getGrafo().estaDisponible(),
                    "A: el AST debe mantenerse disponible e independiente en su propia pestaña");

            // Secuencia B: modificar código fuente -> el árbol anterior desaparece de inmediato
            SwingUtilities.invokeAndWait(() -> editor.setText("HYDRO { ZONA z1; ZONA z2; FIN; }"));
            afirmar("UI-SEQ-B", !panelDer.tieneArbolMostrado(), "B: modificar el código debe limpiar inmediatamente el árbol de derivación");
            afirmar("UI-SEQ-B", ((javax.swing.tree.TreeNode) arbolDer.getModel().getRoot()).getChildCount() == 0,
                    "B: el JTree de derivación debe quedar vacío sin hijos tras editar");
            afirmar("UI-SEQ-B", lblEstado.getText().contains("Sin derivación"),
                    "B: estado debe indicar sin derivación tras editar: " + lblEstado.getText());
            afirmar("UI-SEQ-B", !panelAst.getLienzo().getGrafo().estaDisponible(),
                    "B: el AST también debe invalidarse al editar");

            // Secuencia C: compilar con error léxico -> no queda ningún árbol previo
            SwingUtilities.invokeAndWait(() -> {
                editor.setText("HYDRO { ZON z1; FIN; }");
                try {
                    mCompilar.invoke(v);
                } catch (Exception ex) {
                    throw new RuntimeException(ex);
                }
            });
            afirmar("UI-SEQ-C", !panelDer.tieneArbolMostrado(), "C: con error léxico no debe quedar árbol de derivación");
            afirmar("UI-SEQ-C", ((javax.swing.tree.TreeNode) arbolDer.getModel().getRoot()).getChildCount() == 0,
                    "C: el JTree de derivación debe quedar vacío en error léxico");
            afirmar("UI-SEQ-C", lblEstado.getText().toLowerCase().contains("léxico"),
                    "C: UI debe mostrar estado de error léxico: " + lblEstado.getText());
            afirmar("UI-SEQ-C", !panelAst.getLienzo().getGrafo().estaDisponible(),
                    "C: AST debe estar invalidado en error léxico");

            // Secuencia D: compilar con error sintáctico -> no queda ningún árbol previo
            SwingUtilities.invokeAndWait(() -> {
                editor.setText("HYDRO { ZONA z1 FIN; }");
                try {
                    mCompilar.invoke(v);
                } catch (Exception ex) {
                    throw new RuntimeException(ex);
                }
            });
            afirmar("UI-SEQ-D", !panelDer.tieneArbolMostrado(), "D: con error sintáctico no debe quedar árbol de derivación");
            afirmar("UI-SEQ-D", ((javax.swing.tree.TreeNode) arbolDer.getModel().getRoot()).getChildCount() == 0,
                    "D: el JTree de derivación debe quedar vacío en error sintáctico");
            afirmar("UI-SEQ-D", lblEstado.getText().toLowerCase().contains("sintáctico"),
                    "D: UI debe mostrar estado de error sintáctico: " + lblEstado.getText());
            afirmar("UI-SEQ-D", !panelAst.getLienzo().getGrafo().estaDisponible(),
                    "D: AST debe estar invalidado en error sintáctico");

            // Secuencia E: corregir código y compilar -> muestra únicamente el nuevo árbol
            SwingUtilities.invokeAndWait(() -> {
                editor.setText("HYDRO { SENSOR s_nuevo : PRESION; FIN; }");
                try {
                    mCompilar.invoke(v);
                } catch (Exception ex) {
                    throw new RuntimeException(ex);
                }
            });
            afirmar("UI-SEQ-E", panelDer.tieneArbolMostrado(), "E: debe mostrarse el nuevo árbol tras corregir y compilar");
            afirmar("UI-SEQ-E", lblEstado.getText().contains("Derivación completa"),
                    "E: estado debe indicar derivación completa: " + lblEstado.getText());
            List<String> lexemasE = recolectarLexemasTerminales(panelDer.getArbolActual().getRaiz());
            afirmar("UI-SEQ-E", lexemasE.contains("s_nuevo") && !lexemasE.contains("z1"),
                    "E: el nuevo árbol debe contener s_nuevo y no residuos de compilaciones previas");

            // Secuencia F: compilaciones repetidas válidas e inválidas nunca reutilizan árboles obsoletos
            SwingUtilities.invokeAndWait(() -> {
                editor.setText("HYDRO { ZONA z_rep1;"); // error sintáctico irrecuperable
                try {
                    mCompilar.invoke(v);
                } catch (Exception ex) {
                    throw new RuntimeException(ex);
                }
            });
            afirmar("UI-SEQ-F", !panelDer.tieneArbolMostrado()
                    && ((javax.swing.tree.TreeNode) arbolDer.getModel().getRoot()).getChildCount() == 0,
                    "F1: error sintáctico irrecuperable no debe conservar s_nuevo");

            SwingUtilities.invokeAndWait(() -> {
                editor.setText("HYDRO { VALVULA v_rep2; FIN; }");
                try {
                    mCompilar.invoke(v);
                } catch (Exception ex) {
                    throw new RuntimeException(ex);
                }
            });
            afirmar("UI-SEQ-F", panelDer.tieneArbolMostrado(), "F2: compilación válida debe regenerar derivación");
            List<String> lexemasF2 = recolectarLexemasTerminales(panelDer.getArbolActual().getRaiz());
            afirmar("UI-SEQ-F", lexemasF2.contains("v_rep2") && !lexemasF2.contains("s_nuevo") && !lexemasF2.contains("z_rep1"),
                    "F2: el árbol debe corresponder solo a v_rep2");

            SwingUtilities.invokeAndWait(() -> {
                editor.setText("HYDRO { @ FIN; }"); // error léxico
                try {
                    mCompilar.invoke(v);
                } catch (Exception ex) {
                    throw new RuntimeException(ex);
                }
            });
            afirmar("UI-SEQ-F", !panelDer.tieneArbolMostrado()
                    && ((javax.swing.tree.TreeNode) arbolDer.getModel().getRoot()).getChildCount() == 0,
                    "F3: error léxico posterior no debe conservar v_rep2");
        } finally {
            SwingUtilities.invokeAndWait(v::dispose);
        }
    }

    private static ControladorCompiladorHydro.ResultadoSintactico compilar(String fuente) {
        ControladorCompiladorHydro ctrl = new ControladorCompiladorHydro();
        ControladorCompiladorHydro.ResultadoLexico lex = ctrl.analizarLexico(fuente);
        return ctrl.analizarSintactico(fuente, lex);
    }

    private static boolean tieneCodigoSemantico(ResultadoSemantico res, String codigo) {
        if (res == null || res.getErrores() == null) return false;
        for (ErrorHYDRO e : res.getErrores()) {
            if (codigo.equals(e.getCodigo())) return true;
        }
        return false;
    }

    private static List<NodoDerivacion> todosNodos(NodoDerivacion raiz) {
        List<NodoDerivacion> res = new ArrayList<NodoDerivacion>();
        if (raiz != null) recolectar(raiz, res);
        return res;
    }

    private static void recolectar(NodoDerivacion n, List<NodoDerivacion> res) {
        res.add(n);
        for (NodoDerivacion h : n.getHijos()) {
            recolectar(h, res);
        }
    }

    private static List<NodoDerivacion> buscarPorProduccion(NodoDerivacion raiz, int prod) {
        List<NodoDerivacion> res = new ArrayList<NodoDerivacion>();
        for (NodoDerivacion n : todosNodos(raiz)) {
            if (n.getTipo() == NodoDerivacion.Tipo.NO_TERMINAL && n.getProduccion() == prod) {
                res.add(n);
            }
        }
        return res;
    }

    private static List<String> recolectarLexemasTerminales(NodoDerivacion raiz) {
        List<String> res = new ArrayList<String>();
        for (NodoDerivacion n : todosNodos(raiz)) {
            if (n.getTipo() == NodoDerivacion.Tipo.TERMINAL && n.getLexema() != null) {
                res.add(n.getLexema());
            }
        }
        return res;
    }

    private static void afirmar(String grupo, boolean condicion, String detalle) {
        comprobaciones++;
        if (!condicion) {
            fallos.add("[" + grupo + "] " + detalle);
        }
    }
}
