package codigo.ide;

import codigo.ast.*;
import javax.swing.tree.DefaultMutableTreeNode;
import java.util.List;

/**
 * Construye un modelo de árbol ({@link DefaultMutableTreeNode}) a partir del AST de HYDRO.
 * Solo transforma nodos existentes para visualización en la interfaz; no modifica el AST.
 */
public class ConstructorArbolAst {

    /**
     * Crea la raíz del árbol AST (Árbol de Sintaxis Abstracta) para un programa válido.
     * Este árbol representa la estructura semántico-sintáctica construida por el parser,
     * no una derivación gramatical paso a paso.
     *
     * @param programa AST raíz generado por el parser
     * @return nodo raíz para un {@code JTree}
     */
    public DefaultMutableTreeNode construir(Programa programa) {
        if (programa == null) {
            return new DefaultMutableTreeNode("AST no disponible: no se ha generado un árbol válido.");
        }
        DefaultMutableTreeNode root = new DefaultMutableTreeNode("AST (Árbol de Sintaxis Abstracta) - Programa HYDRO");
        List<Elemento> elementos = programa.getElementos();
        if (elementos == null || elementos.isEmpty()) {
            root.add(new DefaultMutableTreeNode("(sin elementos)"));
            return root;
        }
        DefaultMutableTreeNode decls = new DefaultMutableTreeNode("Declaraciones y reglas (" + elementos.size() + ")");
        for (Elemento e : elementos) {
            decls.add(construirElemento(e));
        }
        root.add(decls);
        return root;
    }

    /**
     * Crea un nodo informativo cuando no hay AST disponible para mostrar.
     *
     * @param reason motivo por el que no hay AST
     * @return nodo raíz informativo
     */
    public DefaultMutableTreeNode construirNoDisponible(String reason) {
        String msg = (reason == null || reason.trim().isEmpty())
                ? "AST no disponible."
                : "AST no disponible: " + reason;
        DefaultMutableTreeNode root = new DefaultMutableTreeNode("AST (Árbol de Sintaxis Abstracta)");
        root.add(new DefaultMutableTreeNode(msg));
        return root;
    }

    /**
     * Despacha un elemento del programa (declaración o regla) al nodo visual correspondiente.
     */
    private DefaultMutableTreeNode construirElemento(Elemento e) {
        if (e == null) {
            return new DefaultMutableTreeNode("(elemento nulo)");
        }
        if (e instanceof DeclZona) {
            DeclZona d = (DeclZona) e;
            return new DefaultMutableTreeNode("Declaración de Zona | nombre: " + d.getNombre() + formatearPosicion(e));
        }
        if (e instanceof DeclTuberia) {
            DeclTuberia d = (DeclTuberia) e;
            return new DefaultMutableTreeNode("Declaración de Tubería | nombre: " + d.getNombre() + formatearPosicion(e));
        }
        if (e instanceof DeclNodo) {
            DeclNodo d = (DeclNodo) e;
            return new DefaultMutableTreeNode("Declaración de Nodo | nombre: " + d.getNombre() + formatearPosicion(e));
        }
        if (e instanceof DeclValvula) {
            DeclValvula d = (DeclValvula) e;
            return new DefaultMutableTreeNode("Declaración de Válvula | nombre: " + d.getNombre() + formatearPosicion(e));
        }
        if (e instanceof DeclCompuerta) {
            DeclCompuerta d = (DeclCompuerta) e;
            return new DefaultMutableTreeNode("Declaración de Compuerta | nombre: " + d.getNombre() + formatearPosicion(e));
        }
        if (e instanceof DeclSensor) {
            DeclSensor s = (DeclSensor) e;
            return new DefaultMutableTreeNode("Declaración de Sensor | nombre: " + s.getNombre() + " | tipo: " + s.getTipoSensor() + formatearPosicion(e));
        }
        if (e instanceof Regla) {
            return construirRegla((Regla) e);
        }
        return new DefaultMutableTreeNode("Elemento: " + e.getClass().getSimpleName() + formatearPosicion(e));
    }

    /**
     * Construye el nodo visual de una regla, incluyendo su condición y acciones.
     */
    private DefaultMutableTreeNode construirRegla(Regla regla) {
        DefaultMutableTreeNode node = new DefaultMutableTreeNode("Regla | nombre: " + regla.getNombre() + formatearPosicion(regla));
        DefaultMutableTreeNode condNode = new DefaultMutableTreeNode("Condición (CUANDO)");
        if (regla.getCondicion() != null) {
            condNode.add(construirCondicion(regla.getCondicion()));
        } else {
            condNode.add(new DefaultMutableTreeNode("(sin condición)"));
        }
        node.add(condNode);

        DefaultMutableTreeNode actsNode = new DefaultMutableTreeNode("Acciones (ENTONCES)");
        List<Accion> acciones = regla.getAcciones();
        if (acciones == null || acciones.isEmpty()) {
            actsNode.add(new DefaultMutableTreeNode("(sin acciones)"));
        } else {
            for (Accion a : acciones) {
                actsNode.add(construirAccion(a));
            }
        }
        node.add(actsNode);
        return node;
    }

    /**
     * Convierte una condición del AST (relacional, lógica o negaci?n) en nodos de árbol.
     */
    private DefaultMutableTreeNode construirCondicion(Condicion c) {
        if (c == null) {
            return new DefaultMutableTreeNode("(condición nula)");
        }
        if (c instanceof CondBinaria) {
            CondBinaria cb = (CondBinaria) c;
            DefaultMutableTreeNode node = new DefaultMutableTreeNode("Operación lógica | operador: " + cb.getOperador() + formatearPosicion(c));
            node.add(construirCondicion(cb.getIzquierda()));
            node.add(construirCondicion(cb.getDerecha()));
            return node;
        }
        if (c instanceof CondNo) {
            CondNo cn = (CondNo) c;
            DefaultMutableTreeNode node = new DefaultMutableTreeNode("Operación lógica | operador: NO" + formatearPosicion(c));
            node.add(construirCondicion(cn.getCondicion()));
            return node;
        }
        if (c instanceof CondRel) {
            CondRel cr = (CondRel) c;
            DefaultMutableTreeNode node = new DefaultMutableTreeNode("Comparación relacional | operador: " + cr.getOperador() + formatearPosicion(c));
            node.add(construirExpresion(cr.getIzquierda()));
            node.add(construirExpresion(cr.getDerecha()));
            return node;
        }
        return new DefaultMutableTreeNode("Condición: " + c.getClass().getSimpleName() + formatearPosicion(c));
    }

    /**
     * Convierte una expresión (aritmética, identificador o literal) en nodos de árbol.
     */
    private DefaultMutableTreeNode construirExpresion(Expresion e) {
        if (e == null) {
            return new DefaultMutableTreeNode("(expresión nula)");
        }
        if (e instanceof ExpBinaria) {
            ExpBinaria eb = (ExpBinaria) e;
            DefaultMutableTreeNode node = new DefaultMutableTreeNode("Expresión aritmética | operador: " + eb.getOperador() + formatearPosicion(e));
            node.add(construirExpresion(eb.getIzquierda()));
            node.add(construirExpresion(eb.getDerecha()));
            return node;
        }
        if (e instanceof ExpId) {
            return new DefaultMutableTreeNode("Identificador | nombre: " + ((ExpId) e).getNombre() + formatearPosicion(e));
        }
        if (e instanceof ExpEntero) {
            return new DefaultMutableTreeNode("Literal entero | valor: " + ((ExpEntero) e).getValor() + formatearPosicion(e));
        }
        if (e instanceof ExpReal) {
            return new DefaultMutableTreeNode("Literal real | valor: " + ((ExpReal) e).getValor() + formatearPosicion(e));
        }
        return new DefaultMutableTreeNode("Expresión: " + e.getClass().getSimpleName() + formatearPosicion(e));
    }

    /**
     * Convierte una acción de regla en nodo de árbol.
     */
    private DefaultMutableTreeNode construirAccion(Accion a) {
        if (a == null) {
            return new DefaultMutableTreeNode("(acción nula)");
        }
        if (a instanceof AccionAlerta) {
            return new DefaultMutableTreeNode("Acción ALERTA | mensaje: " + ((AccionAlerta) a).getMensaje() + formatearPosicion(a));
        }
        if (a instanceof AccionReporte) {
            return new DefaultMutableTreeNode("Acción REPORTE | mensaje: " + ((AccionReporte) a).getMensaje() + formatearPosicion(a));
        }
        if (a instanceof AccionActivar) {
            return new DefaultMutableTreeNode("Acción ACTIVAR | objetivo: " + ((AccionActivar) a).getNombre() + formatearPosicion(a));
        }
        if (a instanceof AccionDesactivar) {
            return new DefaultMutableTreeNode("Acción DESACTIVAR | objetivo: " + ((AccionDesactivar) a).getNombre() + formatearPosicion(a));
        }
        if (a instanceof AccionIncidente) {
            return new DefaultMutableTreeNode("Acción INCIDENTE | componente: " + ((AccionIncidente) a).getNombre() + formatearPosicion(a));
        }
        if (a instanceof AccionAsignacion) {
            AccionAsignacion aa = (AccionAsignacion) a;
            DefaultMutableTreeNode node = new DefaultMutableTreeNode("Acción Asignación | destino: " + aa.getNombre() + formatearPosicion(a));
            node.add(construirExpresion(aa.getExpresion()));
            return node;
        }
        return new DefaultMutableTreeNode("Acción: " + a.getClass().getSimpleName() + formatearPosicion(a));
    }

    /**
     * Formatea la posición del nodo para mostrarla al usuario.
     * El compilador maneja internamente línea/columna en base 0; aquí se muestra en base 1.
     */
    private String formatearPosicion(NodoAST nodo) {
        if (nodo == null) return "";
        return " [L" + (nodo.getLinea() + 1) + ", C" + (nodo.getColumna() + 1) + "]";
    }
}
