package codigo.ast;

/**
 * Condición relacional del AST.
 * Compara dos expresiones mediante un operador relacional (>, <, >=, <=, ==, !=).
 */
public class CondRel extends Condicion {
    /** Operador relacional de la comparaci?n. */
    private final OpRel operador;
    /** Expresión del lado izquierdo. */
    private final Expresion izquierda;
    /** Expresión del lado derecho. */
    private final Expresion derecha;

    /**
     * Crea una condición relacional.
     *
     * @param operador operador relacional
     * @param izquierda expresión izquierda
     * @param derecha expresión derecha
     * @param linea línea de origen
     * @param columna columna de origen
     */
    public CondRel(OpRel operador, Expresion izquierda, Expresion derecha, int linea, int columna) {
        super(linea, columna);
        this.operador = operador;
        this.izquierda = izquierda;
        this.derecha = derecha;
    }

    /** @return operador relacional */
    public OpRel getOperador() { return operador; }
    /** @return expresión izquierda */
    public Expresion getIzquierda() { return izquierda; }
    /** @return expresión derecha */
    public Expresion getDerecha() { return derecha; }
}
