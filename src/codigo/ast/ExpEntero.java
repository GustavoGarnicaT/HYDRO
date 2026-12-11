package codigo.ast;

/**
 * Expresión literal entera del AST.
 * Representa un valor num?rico entero escrito en el código fuente.
 */
public class ExpEntero extends Expresion {
    /** Valor entero como texto original del token. */
    private final String valor;

    /**
     * Crea una expresión entera.
     *
     * @param valor valor entero (texto original)
     * @param linea línea de origen
     * @param columna columna de origen
     */
    public ExpEntero(String valor, int linea, int columna) {
        super(linea, columna);
        this.valor = valor;
    }

    /** @return valor entero como texto */
    public String getValor() { return valor; }
}
