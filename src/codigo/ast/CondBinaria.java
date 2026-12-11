package codigo.ast;

/**
 * Condición lógica binaria del AST (Y / O).
 * Combina dos condiciones para formar una condición compuesta.
 */
public class CondBinaria extends Condicion {
    /** Operador l?gico (Y u O). */
    private final OpLogico operador;
    /** Condición del lado izquierdo. */
    private final Condicion izquierda;
    /** Condición del lado derecho. */
    private final Condicion derecha;

    /**
     * Crea una condición lógica binaria.
     *
     * @param operador operador l?gico
     * @param izquierda condición izquierda
     * @param derecha condición derecha
     * @param linea línea de origen
     * @param columna columna de origen
     */
    public CondBinaria(OpLogico operador, Condicion izquierda, Condicion derecha, int linea, int columna) {
        super(linea, columna);
        this.operador = operador;
        this.izquierda = izquierda;
        this.derecha = derecha;
    }

    /** @return operador l?gico */
    public OpLogico getOperador() { return operador; }
    /** @return condición izquierda */
    public Condicion getIzquierda() { return izquierda; }
    /** @return condición derecha */
    public Condicion getDerecha() { return derecha; }
}
