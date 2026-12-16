package codigo.ide.derivacion;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Nodo de un árbol de derivación real capturado desde la ejecución del parser CUP.
 * No depende del AST.
 */
public class NodoDerivacion {

    public enum Tipo {
        NO_TERMINAL,
        TERMINAL,
        EPSILON,
        ERROR
    }

    private final Tipo tipo;
    private final String simbolo;
    private final int produccion; // -1 si no aplica
    private final String produccionTexto;
    private final String lexema;
    private final int linea;   // base 0 interna, -1 si no aplica
    private final int columna; // base 0 interna, -1 si no aplica
    private final List<NodoDerivacion> hijos;

    private NodoDerivacion(Tipo tipo, String simbolo, int produccion, String produccionTexto,
                           String lexema, int linea, int columna, List<NodoDerivacion> hijos) {
        this.tipo = tipo;
        this.simbolo = simbolo;
        this.produccion = produccion;
        this.produccionTexto = produccionTexto;
        this.lexema = lexema;
        this.linea = linea;
        this.columna = columna;
        this.hijos = hijos == null ? new ArrayList<NodoDerivacion>() : new ArrayList<NodoDerivacion>(hijos);
    }

    public static NodoDerivacion noTerminal(String simbolo, int produccion, String produccionTexto, List<NodoDerivacion> hijos) {
        return new NodoDerivacion(Tipo.NO_TERMINAL, simbolo, produccion, produccionTexto, null, -1, -1, hijos);
    }

    public static NodoDerivacion terminal(String simbolo, String lexema, int linea, int columna) {
        return new NodoDerivacion(Tipo.TERMINAL, simbolo, -1, null, lexema, linea, columna, null);
    }

    public static NodoDerivacion epsilon() {
        return new NodoDerivacion(Tipo.EPSILON, "ε", -1, null, "ε", -1, -1, null);
    }

    public static NodoDerivacion error(String simbolo, String lexema, int linea, int columna) {
        return new NodoDerivacion(Tipo.ERROR, simbolo, -1, null, lexema, linea, columna, null);
    }

    public Tipo getTipo() { return tipo; }
    public String getSimbolo() { return simbolo; }
    public int getProduccion() { return produccion; }
    public String getProduccionTexto() { return produccionTexto; }
    public String getLexema() { return lexema; }
    public int getLinea() { return linea; }
    public int getColumna() { return columna; }
    public List<NodoDerivacion> getHijos() { return Collections.unmodifiableList(hijos); }

    public boolean tienePosicion() { return linea >= 0 && columna >= 0; }
    public int getLinea1() { return linea + 1; }
    public int getColumna1() { return columna + 1; }

    public int contarNodos() {
        int total = 1;
        for (NodoDerivacion h : hijos) total += h.contarNodos();
        return total;
    }

    public String resumenCorto() {
        switch (tipo) {
            case NO_TERMINAL:
                return simbolo;
            case TERMINAL:
                return simbolo + " = " + (lexema == null ? "" : lexema);
            case EPSILON:
                return "ε (vacío)";
            case ERROR:
                return "error" + (lexema != null ? " (" + lexema + ")" : "");
            default:
                return simbolo;
        }
    }
}
