package codigo.ide.astgrafo;

import codigo.ast.*;
import java.util.ArrayList;
import java.util.List;

/**
 * Construye el {@link GrafoAst} directamente desde el AST real ({@link Programa}) de HYDRO.
 * No lee texto fuente ni depende del árbol de derivación; tampoco inventa atributos inexistentes.
 */
public class ConstructorGrafoAst {

    private int siguienteId;
    private List<NodoGrafoAst> nodos;

    public GrafoAst construir(Programa programa) {
        if (programa == null) {
            return GrafoAst.noDisponible("no se ha generado un AST válido.");
        }
        siguienteId = 1;
        nodos = new ArrayList<NodoGrafoAst>();

        List<Elemento> elementos = programa.getElementos();
        int totalElementos = elementos == null ? 0 : elementos.size();
        NodoGrafoAst raiz = crearNodo(
                NodoGrafoAst.Categoria.ESTRUCTURAL,
                "Programa",
                "Programa HYDRO",
                totalElementos + " elemento(s)",
                null,
                null,
                programa.getLinea(),
                programa.getColumna(),
                null);

        if (elementos == null || elementos.isEmpty()) {
            crearNodo(
                    NodoGrafoAst.Categoria.ESTRUCTURAL,
                    "Grupo vacío",
                    "(sin elementos)",
                    "Programa sin declaraciones ni reglas",
                    null,
                    null,
                    -1,
                    -1,
                    raiz);
            return new GrafoAst(raiz, nodos, null);
        }

        NodoGrafoAst grupoDecls = crearNodo(
                NodoGrafoAst.Categoria.ESTRUCTURAL,
                "Contenedor estructural",
                "Declaraciones y reglas",
                totalElementos + " elemento(s)",
                null,
                null,
                -1,
                -1,
                raiz);

        for (Elemento e : elementos) {
            construirElemento(e, grupoDecls);
        }

        return new GrafoAst(raiz, nodos, null);
    }

    public GrafoAst construirNoDisponible(String motivo) {
        return GrafoAst.noDisponible(motivo);
    }

    private NodoGrafoAst crearNodo(NodoGrafoAst.Categoria categoria,
                                   String tipoNodo,
                                   String titulo,
                                   String subtitulo,
                                   String lexema,
                                   String tipoDato,
                                   int linea,
                                   int columna,
                                   NodoGrafoAst padre) {
        NodoGrafoAst n = new NodoGrafoAst(
                siguienteId++,
                categoria,
                tipoNodo,
                titulo,
                subtitulo,
                lexema,
                tipoDato,
                linea,
                columna,
                padre);
        if (padre != null) {
            padre.agregarHijo(n);
        }
        nodos.add(n);
        return n;
    }

    private void construirElemento(Elemento e, NodoGrafoAst padre) {
        if (e == null) {
            crearNodo(NodoGrafoAst.Categoria.ESTRUCTURAL, "Elemento nulo", "(elemento nulo)", null, null, null, -1, -1, padre);
            return;
        }
        if (e instanceof DeclZona) {
            DeclZona d = (DeclZona) e;
            crearNodo(NodoGrafoAst.Categoria.DECLARACION, "DeclZona", "Declaración Zona", d.getNombre(), d.getNombre(), null, d.getLinea(), d.getColumna(), padre);
            return;
        }
        if (e instanceof DeclTuberia) {
            DeclTuberia d = (DeclTuberia) e;
            crearNodo(NodoGrafoAst.Categoria.DECLARACION, "DeclTuberia", "Declaración Tubería", d.getNombre(), d.getNombre(), null, d.getLinea(), d.getColumna(), padre);
            return;
        }
        if (e instanceof DeclNodo) {
            DeclNodo d = (DeclNodo) e;
            crearNodo(NodoGrafoAst.Categoria.DECLARACION, "DeclNodo", "Declaración Nodo", d.getNombre(), d.getNombre(), null, d.getLinea(), d.getColumna(), padre);
            return;
        }
        if (e instanceof DeclValvula) {
            DeclValvula d = (DeclValvula) e;
            crearNodo(NodoGrafoAst.Categoria.DECLARACION, "DeclValvula", "Declaración Válvula", d.getNombre(), d.getNombre(), null, d.getLinea(), d.getColumna(), padre);
            return;
        }
        if (e instanceof DeclCompuerta) {
            DeclCompuerta d = (DeclCompuerta) e;
            crearNodo(NodoGrafoAst.Categoria.DECLARACION, "DeclCompuerta", "Declaración Compuerta", d.getNombre(), d.getNombre(), null, d.getLinea(), d.getColumna(), padre);
            return;
        }
        if (e instanceof DeclSensor) {
            DeclSensor s = (DeclSensor) e;
            String tipoStr = s.getTipoSensor() != null ? s.getTipoSensor().name() : null;
            String sub = s.getNombre() + (tipoStr != null ? " : " + tipoStr : "");
            crearNodo(NodoGrafoAst.Categoria.DECLARACION, "DeclSensor", "Declaración Sensor", sub, s.getNombre(), tipoStr, s.getLinea(), s.getColumna(), padre);
            return;
        }
        if (e instanceof Regla) {
            construirRegla((Regla) e, padre);
            return;
        }
        crearNodo(NodoGrafoAst.Categoria.ESTRUCTURAL, e.getClass().getSimpleName(), e.getClass().getSimpleName(), null, null, null, e.getLinea(), e.getColumna(), padre);
    }

    private void construirRegla(Regla regla, NodoGrafoAst padre) {
        NodoGrafoAst nodoRegla = crearNodo(
                NodoGrafoAst.Categoria.REGLA_CONDICION,
                "Regla",
                "Regla",
                regla.getNombre(),
                regla.getNombre(),
                null,
                regla.getLinea(),
                regla.getColumna(),
                padre);

        NodoGrafoAst nodoCond = crearNodo(
                NodoGrafoAst.Categoria.ESTRUCTURAL,
                "Sección CUANDO",
                "Condición (CUANDO)",
                null,
                null,
                null,
                -1,
                -1,
                nodoRegla);
        if (regla.getCondicion() != null) {
            construirCondicion(regla.getCondicion(), nodoCond);
        } else {
            crearNodo(NodoGrafoAst.Categoria.ESTRUCTURAL, "Vacío", "(sin condición)", null, null, null, -1, -1, nodoCond);
        }

        List<Accion> acciones = regla.getAcciones();
        int totalAcciones = acciones == null ? 0 : acciones.size();
        NodoGrafoAst nodoActs = crearNodo(
                NodoGrafoAst.Categoria.ESTRUCTURAL,
                "Sección ENTONCES",
                "Acciones (ENTONCES)",
                totalAcciones + " acción(es)",
                null,
                null,
                -1,
                -1,
                nodoRegla);
        if (acciones == null || acciones.isEmpty()) {
            crearNodo(NodoGrafoAst.Categoria.ESTRUCTURAL, "Vacío", "(sin acciones)", null, null, null, -1, -1, nodoActs);
        } else {
            for (Accion a : acciones) {
                construirAccion(a, nodoActs);
            }
        }
    }

    private void construirCondicion(Condicion c, NodoGrafoAst padre) {
        if (c == null) {
            crearNodo(NodoGrafoAst.Categoria.ESTRUCTURAL, "Vacío", "(condición nula)", null, null, null, -1, -1, padre);
            return;
        }
        if (c instanceof CondBinaria) {
            CondBinaria cb = (CondBinaria) c;
            String op = cb.getOperador() != null ? cb.getOperador().name() : "";
            NodoGrafoAst nodo = crearNodo(NodoGrafoAst.Categoria.REGLA_CONDICION, "CondBinaria", "Operación lógica", op, op, null, cb.getLinea(), cb.getColumna(), padre);
            construirCondicion(cb.getIzquierda(), nodo);
            construirCondicion(cb.getDerecha(), nodo);
            return;
        }
        if (c instanceof CondNo) {
            CondNo cn = (CondNo) c;
            NodoGrafoAst nodo = crearNodo(NodoGrafoAst.Categoria.REGLA_CONDICION, "CondNo", "Operación lógica", "NO", "NO", null, cn.getLinea(), cn.getColumna(), padre);
            construirCondicion(cn.getCondicion(), nodo);
            return;
        }
        if (c instanceof CondRel) {
            CondRel cr = (CondRel) c;
            String op = simboloRel(cr.getOperador());
            NodoGrafoAst nodo = crearNodo(NodoGrafoAst.Categoria.REGLA_CONDICION, "CondRel", "Comparación relacional", op, op, null, cr.getLinea(), cr.getColumna(), padre);
            construirExpresion(cr.getIzquierda(), nodo);
            construirExpresion(cr.getDerecha(), nodo);
            return;
        }
        crearNodo(NodoGrafoAst.Categoria.REGLA_CONDICION, c.getClass().getSimpleName(), c.getClass().getSimpleName(), null, null, null, c.getLinea(), c.getColumna(), padre);
    }

    private void construirExpresion(Expresion e, NodoGrafoAst padre) {
        if (e == null) {
            crearNodo(NodoGrafoAst.Categoria.ESTRUCTURAL, "Vacío", "(expresión nula)", null, null, null, -1, -1, padre);
            return;
        }
        if (e instanceof ExpBinaria) {
            ExpBinaria eb = (ExpBinaria) e;
            String op = simboloArit(eb.getOperador());
            NodoGrafoAst nodo = crearNodo(NodoGrafoAst.Categoria.ESTRUCTURAL, "ExpBinaria", "Expresión aritmética", op, op, null, eb.getLinea(), eb.getColumna(), padre);
            construirExpresion(eb.getIzquierda(), nodo);
            construirExpresion(eb.getDerecha(), nodo);
            return;
        }
        if (e instanceof ExpId) {
            ExpId id = (ExpId) e;
            crearNodo(NodoGrafoAst.Categoria.ESTRUCTURAL, "ExpId", "Identificador", id.getNombre(), id.getNombre(), null, id.getLinea(), id.getColumna(), padre);
            return;
        }
        if (e instanceof ExpEntero) {
            ExpEntero ent = (ExpEntero) e;
            crearNodo(NodoGrafoAst.Categoria.ESTRUCTURAL, "ExpEntero", "Literal entero", ent.getValor(), ent.getValor(), null, ent.getLinea(), ent.getColumna(), padre);
            return;
        }
        if (e instanceof ExpReal) {
            ExpReal real = (ExpReal) e;
            crearNodo(NodoGrafoAst.Categoria.ESTRUCTURAL, "ExpReal", "Literal real", real.getValor(), real.getValor(), null, real.getLinea(), real.getColumna(), padre);
            return;
        }
        crearNodo(NodoGrafoAst.Categoria.ESTRUCTURAL, e.getClass().getSimpleName(), e.getClass().getSimpleName(), null, null, null, e.getLinea(), e.getColumna(), padre);
    }

    private void construirAccion(Accion a, NodoGrafoAst padre) {
        if (a == null) {
            crearNodo(NodoGrafoAst.Categoria.ACCION, "Vacío", "(acción nula)", null, null, null, -1, -1, padre);
            return;
        }
        if (a instanceof AccionAlerta) {
            AccionAlerta aa = (AccionAlerta) a;
            crearNodo(NodoGrafoAst.Categoria.ACCION, "AccionAlerta", "Acción ALERTA", aa.getMensaje(), aa.getMensaje(), null, aa.getLinea(), aa.getColumna(), padre);
            return;
        }
        if (a instanceof AccionReporte) {
            AccionReporte ar = (AccionReporte) a;
            crearNodo(NodoGrafoAst.Categoria.ACCION, "AccionReporte", "Acción REPORTE", ar.getMensaje(), ar.getMensaje(), null, ar.getLinea(), ar.getColumna(), padre);
            return;
        }
        if (a instanceof AccionActivar) {
            AccionActivar ac = (AccionActivar) a;
            crearNodo(NodoGrafoAst.Categoria.ACCION, "AccionActivar", "Acción ACTIVAR", ac.getNombre(), ac.getNombre(), null, ac.getLinea(), ac.getColumna(), padre);
            return;
        }
        if (a instanceof AccionDesactivar) {
            AccionDesactivar ad = (AccionDesactivar) a;
            crearNodo(NodoGrafoAst.Categoria.ACCION, "AccionDesactivar", "Acción DESACTIVAR", ad.getNombre(), ad.getNombre(), null, ad.getLinea(), ad.getColumna(), padre);
            return;
        }
        if (a instanceof AccionIncidente) {
            AccionIncidente ai = (AccionIncidente) a;
            crearNodo(NodoGrafoAst.Categoria.ACCION, "AccionIncidente", "Acción INCIDENTE", ai.getNombre(), ai.getNombre(), null, ai.getLinea(), ai.getColumna(), padre);
            return;
        }
        if (a instanceof AccionAsignacion) {
            AccionAsignacion aa = (AccionAsignacion) a;
            NodoGrafoAst nodo = crearNodo(NodoGrafoAst.Categoria.ACCION, "AccionAsignacion", "Acción Asignación", aa.getNombre(), aa.getNombre(), null, aa.getLinea(), aa.getColumna(), padre);
            construirExpresion(aa.getExpresion(), nodo);
            return;
        }
        crearNodo(NodoGrafoAst.Categoria.ACCION, a.getClass().getSimpleName(), a.getClass().getSimpleName(), null, null, null, a.getLinea(), a.getColumna(), padre);
    }

    private static String simboloRel(OpRel op) {
        if (op == null) return "";
        switch (op) {
            case MAYOR: return ">";
            case MENOR: return "<";
            case MAYOR_IGUAL: return ">=";
            case MENOR_IGUAL: return "<=";
            case IGUAL: return "==";
            case DIFERENTE: return "!=";
            default: return op.name();
        }
    }

    private static String simboloArit(OpArit op) {
        if (op == null) return "";
        switch (op) {
            case SUMA: return "+";
            case RESTA: return "-";
            case MULTIPLICACION: return "*";
            case DIVISION: return "/";
            default: return op.name();
        }
    }
}
