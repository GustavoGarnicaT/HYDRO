package codigo.ast;

/**
 * Expresión literal real (decimal) del AST.
 * Representa un valor num?rico con parte decimal escrito en el código fuente.
 */
public class ExpReal extends Expresion {
    /** Valor real como texto original del token. */
    private final String valor;

    /**
     * Crea una expresión real.
     *
     * @param valor valor real (texto original)
     * @param linea línea de origen
     * @param columna columna de origen
     */
    public ExpReal(String valor, int linea, int columna) {
        super(linea, columna);
        this.valor = valor;
    }

    /** @return valor real como texto */
    public String getValor() { return valor; }
}
