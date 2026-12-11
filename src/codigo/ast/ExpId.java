package codigo.ast;

/**
 * Expresión de identificador del AST.
 * Representa el uso de un nombre (por ejemplo, un sensor o variable) dentro de una expresión.
 */
public class ExpId extends Expresion {
    /** Nombre del identificador referenciado. */
    private final String nombre;

    /**
     * Crea una expresión de identificador.
     *
     * @param nombre identificador referenciado
     * @param linea línea de origen
     * @param columna columna de origen
     */
    public ExpId(String nombre, int linea, int columna) {
        super(linea, columna);
        this.nombre = nombre;
    }

    /** @return nombre del identificador */
    public String getNombre() { return nombre; }
}
