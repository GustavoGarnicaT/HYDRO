package codigo.ast;

/**
 * Acción del AST que representa la instrucción ACTIVAR sobre un componente.
 * Se usa dentro del bloque ENTONCES de una regla.
 */
public class AccionActivar extends Accion {
    /** Nombre del componente (válvula, sensor, etc.) que se activa. */
    private final String nombre;

    /**
     * Crea una acción ACTIVAR.
     *
     * @param nombre nombre del componente a activar
     * @param linea línea de origen
     * @param columna columna de origen
     */
    public AccionActivar(String nombre, int linea, int columna) {
        super(linea, columna);
        this.nombre = nombre;
    }

    /** @return nombre del componente a activar */
    public String getNombre() { return nombre; }
}
