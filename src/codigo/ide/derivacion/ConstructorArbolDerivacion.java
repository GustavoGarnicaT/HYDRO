package codigo.ide.derivacion;

import javax.swing.tree.DefaultMutableTreeNode;

/**
 * Construye nodos Swing para visualizar la derivación real (no AST).
 */
public class ConstructorArbolDerivacion {

    public DefaultMutableTreeNode construir(ArbolDerivacion arbol) {
        if (arbol == null || arbol.getRaiz() == null) {
            DefaultMutableTreeNode root = new DefaultMutableTreeNode(new InfoNodo("Sin derivación", "No hay derivación disponible.", NodoDerivacion.Tipo.ERROR, -1, null, null, -1, -1));
            return root;
        }
        return construirNodo(arbol.getRaiz());
    }

    private DefaultMutableTreeNode construirNodo(NodoDerivacion n) {
        DefaultMutableTreeNode node = new DefaultMutableTreeNode(info(n));
        for (NodoDerivacion h : n.getHijos()) {
            node.add(construirNodo(h));
        }
        return node;
    }

    public static InfoNodo info(NodoDerivacion n) {
        String etiqueta;
        switch (n.getTipo()) {
            case NO_TERMINAL:
                etiqueta = n.getSimbolo();
                break;
            case TERMINAL:
                etiqueta = n.getSimbolo() + " : " + safe(n.getLexema());
                break;
            case EPSILON:
                etiqueta = "ε";
                break;
            case ERROR:
                etiqueta = "error" + (n.getLexema() != null ? " : " + safe(n.getLexema()) : "");
                break;
            default:
                etiqueta = n.getSimbolo();
        }
        return new InfoNodo(etiqueta, n.getSimbolo(), n.getTipo(), n.getProduccion(), n.getProduccionTexto(), n.getLexema(), n.getLinea(), n.getColumna());
    }

    private static String safe(String s) { return s == null ? "" : s; }

    public static final class InfoNodo {
        public final String etiqueta;
        public final String simbolo;
        public final NodoDerivacion.Tipo tipo;
        public final int produccion;
        public final String produccionTexto;
        public final String lexema;
        public final int linea; // base 0
        public final int columna; // base 0

        public InfoNodo(String etiqueta, String simbolo, NodoDerivacion.Tipo tipo, int produccion,
                        String produccionTexto, String lexema, int linea, int columna) {
            this.etiqueta = etiqueta;
            this.simbolo = simbolo;
            this.tipo = tipo;
            this.produccion = produccion;
            this.produccionTexto = produccionTexto;
            this.lexema = lexema;
            this.linea = linea;
            this.columna = columna;
        }

        @Override
        public String toString() {
            return etiqueta;
        }

        public boolean tienePosicion() { return linea >= 0 && columna >= 0; }
        public int linea1() { return linea + 1; }
        public int columna1() { return columna + 1; }
    }
}
