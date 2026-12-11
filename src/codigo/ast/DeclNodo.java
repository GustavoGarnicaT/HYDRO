package codigo.ast;

/**
 * Declaración de un nodo en el programa HYDRO.
 * Un nodo representa un punto de la red hidráulica.
 */
public class DeclNodo extends Elemento {
    /** Nombre del nodo declarado. */
    private final String nombre;

    /**
     * Crea una declaración de nodo.
     *
     * @param nombre identificador del nodo
     * @param linea línea de origen
     * @param columna columna de origen
     */
    public DeclNodo(String nombre, int linea, int columna) {
        super(linea, columna);
        this.nombre = nombre;
    }

    /** @return nombre del nodo */
    public String getNombre() { return nombre; }
}
