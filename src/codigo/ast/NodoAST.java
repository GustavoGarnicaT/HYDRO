package codigo.ast;

/**
 * Nodo base del árbol de Sintaxis Abstracta (AST) de HYDRO.
 * Todos los nodos del árbol heredan de esta clase y conservan su posición de origen.
 */
public abstract class NodoAST {
    /** Línea de origen en el código fuente (base 0 interna del compilador). */
    protected final int linea;
    /** Columna de origen en el código fuente (base 0 interna del compilador). */
    protected final int columna;

    /**
     * Crea un nodo AST con posición de origen.
     *
     * @param linea línea de origen
     * @param columna columna de origen
     */
    protected NodoAST(int linea, int columna) {
        this.linea = linea;
        this.columna = columna;
    }

    /** @return línea de origen (base 0 interna) */
    public int getLinea() { return linea; }
    /** @return columna de origen (base 0 interna) */
    public int getColumna() { return columna; }
}
