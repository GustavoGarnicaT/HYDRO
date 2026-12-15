package codigo.ide;

import codigo.ErrorHYDRO;
import codigo.ast.*;
import codigo.semantica.AnalizadorSemantico;
import codigo.semantica.ResultadoSemantico;
import codigo.semantica.Simbolo;
import codigo.semantica.TablaSimbolos;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/**
 * Pruebas independientes del analizador semántico HYDRO (Fases 1-4).
 * No modifica ni depende de controlador/GUI.
 */
public class PruebaSemanticaHydro {

    private static final List<String> fallos = new ArrayList<String>();
    private static int comprobaciones = 0;

    public static void main(String[] args) {
        try {
            probarDeclaracionesValidas();
            probarDuplicado();
            probarNoDeclaradoEnExpresion();
            probarNoDeclaradoDestinoAsignacion();
            probarAsignacionesValidas();
            probarAsignacionesInvalidas();
            probarActivarDesactivar();
            probarIncidenteValido();
            probarIncidenteReglaInvalido();
            probarSensorEnExpresionNumerica();
            probarLiteralesNumericos();
            probarNoSensorEnNumerica();
            probarCondicionRelacionalSensor();
            probarReferenciaAdelantada();
            probarMultiplesErrores();
            probarNoCascadaSem02();
            probarDuplicadoNoReemplazaOriginal();
            probarSinSem05Inicializacion();
        } catch (Throwable t) {
            fallos.add("Excepción no controlada: " + t.getClass().getName() + ": " + t.getMessage());
            t.printStackTrace(System.out);
        }

        System.out.println();
        System.out.println("==============================================");
        System.out.println("  PRUEBAS SEMÁNTICAS HYDRO (Fases 1-4)");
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

    // 1
    private static void probarDeclaracionesValidas() {
        System.out.println("[1] Declaraciones válidas de las 6 categorías + regla");
        Programa p = programa(
                declZona("z1", 0),
                declTuberia("t1", 1),
                declNodo("n1", 2),
                declSensor("s1", TipoSensor.PRESION, 3),
                declValvula("v1", 4),
                declCompuerta("c1", 5),
                regla("r1", condRel(id("s1", 6), OpRel.MAYOR, entero("0", 6)), Arrays.asList(alerta("ok", 7)), 6)
        );
        ResultadoSemantico r = analizar(p);
        afirmar(r != null, "Resultado no nulo");
        afirmar(!r.tieneErrores(), "Sin errores semánticos");
        afirmar(r.getTablaSimbolos().getSimbolos().size() == 7, "7 símbolos registrados");
        afirmarCategoria(r, "z1", "ZONA");
        afirmarCategoria(r, "t1", "TUBERIA");
        afirmarCategoria(r, "n1", "NODO");
        afirmarCategoria(r, "s1", "SENSOR");
        afirmarCategoria(r, "v1", "VALVULA");
        afirmarCategoria(r, "c1", "COMPUERTA");
        afirmarCategoria(r, "r1", "REGLA");
        afirmar("PRESION".equals(r.getTablaSimbolos().resolver("s1").getTipo()), "Tipo sensor PRESION conservado");
    }

    // 2
    private static void probarDuplicado() {
        System.out.println("[2] Duplicado SEM_01");
        Programa p = programa(declZona("z1", 0), declZona("z1", 1));
        ResultadoSemantico r = analizar(p);
        afirmar(contarCodigo(r, "SEM_01") == 1, "Un SEM_01");
        ErrorHYDRO e = primerError(r, "SEM_01");
        afirmar(e != null && e.getLinea() == 1, "SEM_01 en línea del duplicado");
        afirmar(e != null && "z1".equals(e.getLexema()), "Lexema del duplicado");
    }

    // 3
    private static void probarNoDeclaradoEnExpresion() {
        System.out.println("[3] No declarado en expresión SEM_02");
        Programa p = programa(regla("r1", condRel(id("s1", 1), OpRel.MAYOR, entero("0", 1)), Arrays.asList(alerta("ok", 2)), 1));
        ResultadoSemantico r = analizar(p);
        afirmar(contarCodigo(r, "SEM_02") == 1, "SEM_02 por s1");
        afirmar(contarCodigo(r, "SEM_03") == 0, "Sin SEM_03 en cascada");
    }

    // 4
    private static void probarNoDeclaradoDestinoAsignacion() {
        System.out.println("[4] Destino asignación no declarado SEM_02");
        Programa p = programa(regla("r1", condRel(entero("1", 1), OpRel.MAYOR, entero("0", 1)),
                Arrays.asList(asignacion("x", entero("1", 2), 2)), 1));
        ResultadoSemantico r = analizar(p);
        afirmar(contarCodigo(r, "SEM_02") == 1, "SEM_02 en destino");
        afirmar(contarCodigo(r, "SEM_03") == 0, "Sin SEM_03 en cascada");
    }

    // 5-7
    private static void probarAsignacionesValidas() {
        System.out.println("[5-7] Asignaciones válidas SENSOR/VALVULA/COMPUERTA");
        Programa p = programa(
                declSensor("s1", TipoSensor.CAUDAL, 0),
                declValvula("v1", 1),
                declCompuerta("c1", 2),
                regla("r1", condRel(entero("1", 3), OpRel.MAYOR, entero("0", 3)), Arrays.asList(
                        asignacion("s1", entero("1", 4), 4),
                        asignacion("v1", real("2.5", 5), 5),
                        asignacion("c1", entero("0", 6), 6)
                ), 3)
        );
        ResultadoSemantico r = analizar(p);
        afirmar(!r.tieneErrores(), "Asignaciones válidas sin errores: " + resumen(r));
    }

    // 8-10
    private static void probarAsignacionesInvalidas() {
        System.out.println("[8-10] Asignaciones inválidas ZONA/TUBERIA/NODO");
        Programa p = programa(
                declZona("z1", 0), declTuberia("t1", 1), declNodo("n1", 2),
                regla("r1", condRel(entero("1", 3), OpRel.MAYOR, entero("0", 3)), Arrays.asList(
                        asignacion("z1", entero("1", 4), 4),
                        asignacion("t1", entero("1", 5), 5),
                        asignacion("n1", entero("1", 6), 6)
                ), 3)
        );
        ResultadoSemantico r = analizar(p);
        afirmar(contarCodigo(r, "SEM_03") == 3, "Tres SEM_03 por destinos inválidos");
        afirmar(contarCodigo(r, "SEM_02") == 0, "Sin SEM_02");
    }

    // 11-14
    private static void probarActivarDesactivar() {
        System.out.println("[11-14] ACTIVAR/DESACTIVAR categorías válidas e inválidas");
        Programa p = programa(
                declValvula("v1", 0), declCompuerta("c1", 1), declSensor("s1", TipoSensor.GAS, 2), declZona("z1", 3),
                regla("r1", condRel(entero("1", 4), OpRel.MAYOR, entero("0", 4)), Arrays.asList(
                        new AccionActivar("v1", 5, 0),
                        new AccionDesactivar("c1", 6, 0),
                        new AccionActivar("s1", 7, 0),
                        new AccionDesactivar("z1", 8, 0)
                ), 4)
        );
        ResultadoSemantico r = analizar(p);
        afirmar(contarCodigo(r, "SEM_03") == 2, "Dos SEM_03 por ACTIVAR/DESACTIVAR inválidos");
        afirmar(existeMensaje(r, "ACTIVAR") && existeMensaje(r, "DESACTIVAR"), "Mensajes mencionan operación");
    }

    // 15
    private static void probarIncidenteValido() {
        System.out.println("[15] INCIDENTE válido para componentes");
        Programa p = programa(
                declZona("z1", 0), declTuberia("t1", 1), declNodo("n1", 2),
                declSensor("s1", TipoSensor.PRESION, 3), declValvula("v1", 4), declCompuerta("c1", 5),
                regla("r1", condRel(entero("1", 6), OpRel.MAYOR, entero("0", 6)), Arrays.asList(
                        new AccionIncidente("z1", 7, 0), new AccionIncidente("t1", 8, 0), new AccionIncidente("n1", 9, 0),
                        new AccionIncidente("s1", 10, 0), new AccionIncidente("v1", 11, 0), new AccionIncidente("c1", 12, 0)
                ), 6)
        );
        ResultadoSemantico r = analizar(p);
        afirmar(!r.tieneErrores(), "INCIDENTE acepta todos los componentes: " + resumen(r));
    }

    // 16
    private static void probarIncidenteReglaInvalido() {
        System.out.println("[16] INCIDENTE con REGLA inválido");
        Programa p = programa(
                declSensor("s1", TipoSensor.PRESION, 0),
                regla("r1", condRel(id("s1", 1), OpRel.MAYOR, entero("0", 1)), Arrays.asList(alerta("x", 2)), 1),
                regla("r2", condRel(id("s1", 3), OpRel.MAYOR, entero("0", 3)), Arrays.asList(new AccionIncidente("r1", 4, 0)), 3)
        );
        ResultadoSemantico r = analizar(p);
        afirmar(contarCodigo(r, "SEM_03") == 1, "SEM_03 por INCIDENTE a REGLA");
        afirmar(existeMensaje(r, "REGLA"), "Mensaje indica REGLA");
    }

    // 17
    private static void probarSensorEnExpresionNumerica() {
        System.out.println("[17] SENSOR en expresión numérica");
        Programa p = programa(
                declSensor("s1", TipoSensor.ACUSTICO, 0),
                regla("r1", condRel(new ExpBinaria(OpArit.SUMA, id("s1", 1), entero("2", 1), 1, 0), OpRel.MAYOR, real("3.5", 1)), Arrays.asList(alerta("ok", 2)), 1)
        );
        ResultadoSemantico r = analizar(p);
        afirmar(!r.tieneErrores(), "SENSOR numérico válido: " + resumen(r));
    }

    // 18
    private static void probarLiteralesNumericos() {
        System.out.println("[18] Literales enteros/reales en condición");
        Programa p = programa(regla("r1", condRel(entero("10", 0), OpRel.MENOR_IGUAL, real("20.5", 0)), Arrays.asList(alerta("ok", 1)), 0));
        ResultadoSemantico r = analizar(p);
        afirmar(!r.tieneErrores(), "Literales numéricos válidos");
    }

    // 19
    private static void probarNoSensorEnNumerica() {
        System.out.println("[19] No-sensor en operando numérico");
        Programa p = programa(
                declValvula("v1", 0), declCompuerta("c1", 1), declZona("z1", 2),
                regla("r1", condRel(id("v1", 3), OpRel.MAYOR, id("c1", 3)), Arrays.asList(asignacion("v1", id("z1", 4), 4)), 3)
        );
        ResultadoSemantico r = analizar(p);
        afirmar(contarCodigo(r, "SEM_03") >= 2, "SEM_03 por operandos no numéricos");
        afirmar(contarCodigo(r, "SEM_02") == 0, "Sin SEM_02");
    }

    // 20
    private static void probarCondicionRelacionalSensor() {
        System.out.println("[20] Condición relacional con sensores de distintos subtipos");
        Programa p = programa(
                declSensor("sp", TipoSensor.PRESION, 0),
                declSensor("sg", TipoSensor.GAS, 1),
                regla("r1", condRel(id("sp", 2), OpRel.DIFERENTE, id("sg", 2)), Arrays.asList(alerta("ok", 3)), 2)
        );
        ResultadoSemantico r = analizar(p);
        afirmar(!r.tieneErrores(), "Todos los subtipos SENSOR son numéricos");
    }

    // 21
    private static void probarReferenciaAdelantada() {
        System.out.println("[21] Referencia adelantada (forward reference)");
        Programa p = programa(
                regla("r1", condRel(id("s1", 0), OpRel.MAYOR, entero("1", 0)), Arrays.asList(new AccionActivar("v1", 1, 0)), 0),
                declSensor("s1", TipoSensor.TURBIDEZ, 2),
                declValvula("v1", 3)
        );
        ResultadoSemantico r = analizar(p);
        afirmar(!r.tieneErrores(), "Forward reference resuelta: " + resumen(r));
    }

    // 22
    private static void probarMultiplesErrores() {
        System.out.println("[22] Múltiples errores independientes");
        Programa p = programa(
                declZona("z1", 0), declZona("z1", 1),
                regla("r1", condRel(id("noExiste", 2), OpRel.MAYOR, entero("0", 2)), Arrays.asList(
                        new AccionActivar("z1", 3, 0),
                        asignacion("z1", entero("1", 4), 4)
                ), 2)
        );
        ResultadoSemantico r = analizar(p);
        afirmar(contarCodigo(r, "SEM_01") == 1, "Hay SEM_01");
        afirmar(contarCodigo(r, "SEM_02") == 1, "Hay SEM_02");
        afirmar(contarCodigo(r, "SEM_03") >= 2, "Hay SEM_03 por uso inválido de ZONA");
    }

    // 23
    private static void probarNoCascadaSem02() {
        System.out.println("[23] SEM_02 sin cascada SEM_03");
        Programa p = programa(regla("r1", condRel(new ExpBinaria(OpArit.SUMA, id("x", 0), entero("1", 0), 0, 0), OpRel.MAYOR, entero("0", 0)), Arrays.asList(alerta("ok", 1)), 0));
        ResultadoSemantico r = analizar(p);
        afirmar(contarCodigo(r, "SEM_02") == 1, "Solo SEM_02");
        afirmar(contarCodigo(r, "SEM_03") == 0, "Sin SEM_03 en cascada");
    }

    // 24
    private static void probarDuplicadoNoReemplazaOriginal() {
        System.out.println("[24] Duplicado no reemplaza original");
        Programa p = programa(
                declSensor("s1", TipoSensor.PRESION, 0),
                declZona("s1", 1),
                regla("r1", condRel(id("s1", 2), OpRel.MAYOR, entero("0", 2)), Arrays.asList(alerta("ok", 3)), 2)
        );
        ResultadoSemantico r = analizar(p);
        Simbolo resuelto = r.getTablaSimbolos().resolver("s1");
        afirmar(resuelto != null, "Símbolo resoluble");
        afirmar("SENSOR".equals(resuelto.getCategoria()), "Original SENSOR se conserva");
        afirmar("PRESION".equals(resuelto.getTipo()), "Tipo original conservado");
        afirmar(contarCodigo(r, "SEM_01") == 1, "Hay SEM_01 por duplicado");
        afirmar(contarCodigo(r, "SEM_02") == 0, "No hay SEM_02 por referencia");
        afirmar(contarCodigo(r, "SEM_03") == 0, "No hay SEM_03 porque original es SENSOR");
        boolean hayDuplicadoVisual = false;
        for (Simbolo s : r.getTablaSimbolos().getSimbolos()) {
            if ("s1".equals(s.getNombre()) && "Duplicado".equals(s.getEstado())) hayDuplicadoVisual = true;
        }
        afirmar(hayDuplicadoVisual, "Duplicado presente en lista visual");
    }

    // 25
    private static void probarSinSem05Inicializacion() {
        System.out.println("[25] Sin SEM_05 por uso sin inicialización/asignación");
        Programa p = programa(
                declSensor("s1", TipoSensor.PIEZOELECTRICO, 0),
                regla("r1", condRel(id("s1", 1), OpRel.MAYOR, entero("0", 1)), Arrays.asList(alerta("ok", 2)), 1)
        );
        ResultadoSemantico r = analizar(p);
        afirmar(contarCodigo(r, "SEM_05") == 0, "No se emite SEM_05");
        afirmar(!r.tieneErrores(), "No hay errores");
    }

    // ---- Helpers AST ----
    private static Programa programa(Elemento... elementos) {
        return new Programa(Arrays.asList(elementos), 0, 0);
    }
    private static DeclZona declZona(String n, int l) { return new DeclZona(n, l, 0); }
    private static DeclTuberia declTuberia(String n, int l) { return new DeclTuberia(n, l, 0); }
    private static DeclNodo declNodo(String n, int l) { return new DeclNodo(n, l, 0); }
    private static DeclSensor declSensor(String n, TipoSensor t, int l) { return new DeclSensor(n, t, l, 0); }
    private static DeclValvula declValvula(String n, int l) { return new DeclValvula(n, l, 0); }
    private static DeclCompuerta declCompuerta(String n, int l) { return new DeclCompuerta(n, l, 0); }
    private static Regla regla(String n, Condicion c, List<Accion> a, int l) { return new Regla(n, c, a, l, 0); }
    private static CondRel condRel(Expresion izq, OpRel op, Expresion der) { return new CondRel(op, izq, der, 0, 0); }
    private static ExpId id(String n, int l) { return new ExpId(n, l, 0); }
    private static ExpEntero entero(String v, int l) { return new ExpEntero(v, l, 0); }
    private static ExpReal real(String v, int l) { return new ExpReal(v, l, 0); }
    private static AccionAlerta alerta(String m, int l) { return new AccionAlerta(m, l, 0); }
    private static AccionAsignacion asignacion(String n, Expresion e, int l) { return new AccionAsignacion(n, e, l, 0); }

    // ---- Helpers verificación ----
    private static ResultadoSemantico analizar(Programa p) {
        return new AnalizadorSemantico().analizar(p);
    }
    private static void afirmar(boolean condicion, String mensaje) {
        comprobaciones++;
        if (!condicion) fallos.add(mensaje);
    }
    private static void afirmarCategoria(ResultadoSemantico r, String nombre, String categoria) {
        Simbolo s = r.getTablaSimbolos().resolver(nombre);
        afirmar(s != null && categoria.equals(s.getCategoria()), "Símbolo " + nombre + " categoría " + categoria);
    }
    private static int contarCodigo(ResultadoSemantico r, String codigo) {
        int n = 0;
        for (ErrorHYDRO e : r.getErrores()) if (codigo.equals(e.getCodigo())) n++;
        return n;
    }
    private static ErrorHYDRO primerError(ResultadoSemantico r, String codigo) {
        for (ErrorHYDRO e : r.getErrores()) if (codigo.equals(e.getCodigo())) return e;
        return null;
    }
    private static boolean existeMensaje(ResultadoSemantico r, String texto) {
        for (ErrorHYDRO e : r.getErrores()) if (e.getMensaje() != null && e.getMensaje().contains(texto)) return true;
        return false;
    }
    private static String resumen(ResultadoSemantico r) {
        StringBuilder sb = new StringBuilder();
        for (ErrorHYDRO e : r.getErrores()) sb.append("[").append(e.getCodigo()).append(" ").append(e.getMensaje()).append("]");
        return sb.toString();
    }
}
