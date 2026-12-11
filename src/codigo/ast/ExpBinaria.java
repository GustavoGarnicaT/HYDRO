package codigo.ast;

/**
 * Expresión aritmética binaria del AST.
 * Combina dos expresiones con un operador aritm?tico (+, -, *, /).
 */
public class ExpBinaria extends Expresion {
    /** Operador aritm?tico. */
    private final OpArit operador;
    /** Expresión del lado izquierdo. */
    private final Expresion izquierda;
    /** Expresión del lado derecho. */
    private final Expresion derecha;

    /**
     * Crea una expresión aritmética binaria.
     *
     * @param operador operador aritm?tico
     * @param izquierda expresión izquierda
     * @param derecha expresión derecha
     * @param linea línea de origen
     * @param columna columna de origen
     */
    public ExpBinaria(OpArit operador, Expresion izquierda, Expresion derecha, int linea, int columna) {
        super(linea, columna);
        this.operador = operador;
        this.izquierda = izquierda;
        this.derecha = derecha;
    }

    /** @return operador aritm?tico */
    public OpArit getOperador() { return operador; }
    /** @return expresión izquierda */
    public Expresion getIzquierda() { return izquierda; }
    /** @return expresión derecha */
    public Expresion getDerecha() { return derecha; }
}
