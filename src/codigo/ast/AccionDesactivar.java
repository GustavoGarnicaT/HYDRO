package codigo.ast;

/**
 * Acción del AST que representa la instrucción DESACTIVAR sobre un componente.
 * Se usa dentro del bloque ENTONCES de una regla.
 */
public class AccionDesactivar extends Accion {
    /** Nombre del componente que se desactiva. */
    private final String nombre;

    /**
     * Crea una acción DESACTIVAR.
     *
     * @param nombre nombre del componente a desactivar
     * @param linea línea de origen
     * @param columna columna de origen
     */
    public AccionDesactivar(String nombre, int linea, int columna) {
        super(linea, columna);
        this.nombre = nombre;
    }

    /** @return nombre del componente a desactivar */
    public String getNombre() { return nombre; }
}
