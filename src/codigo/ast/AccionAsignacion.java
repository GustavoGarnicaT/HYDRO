package codigo.ast;

/**
 * Acción del AST que representa una asignación de valor a un componente.
 * Ejemplo conceptual: {@code v1 = 5;}
 */
public class AccionAsignacion extends Accion {
    /** Nombre del componente o variable que recibe el valor. */
    private final String nombre;
    /** Expresión cuyo resultado se asigna. */
    private final Expresion expresion;

    /**
     * Crea una acción de asignación.
     *
     * @param nombre identificador del destino
     * @param expresion expresión a evaluar/asignar
     * @param linea línea de origen
     * @param columna columna de origen
     */
    public AccionAsignacion(String nombre, Expresion expresion, int linea, int columna) {
        super(linea, columna);
        this.nombre = nombre;
        this.expresion = expresion;
    }

    /** @return nombre del destino de la asignación */
    public String getNombre() { return nombre; }
    /** @return expresión asignada */
    public Expresion getExpresion() { return expresion; }
}
