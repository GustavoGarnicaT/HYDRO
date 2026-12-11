package codigo.ast;

/**
 * Condición de negaci?n lógica del AST (operador NO).
 * Invierte el valor l?gico de la condición contenida.
 */
public class CondNo extends Condicion {
    /** Condición que se niega. */
    private final Condicion condicion;

    /**
     * Crea una condición negada.
     *
     * @param condicion condición interna a negar
     * @param linea línea de origen
     * @param columna columna de origen
     */
    public CondNo(Condicion condicion, int linea, int columna) {
        super(linea, columna);
        this.condicion = condicion;
    }

    /** @return condición negada */
    public Condicion getCondicion() { return condicion; }
}
