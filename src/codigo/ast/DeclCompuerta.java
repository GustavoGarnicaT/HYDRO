package codigo.ast;

/**
 * Declaración de una compuerta en el programa HYDRO.
 * Representa un elemento del sistema hidráulico identificado por nombre.
 */
public class DeclCompuerta extends Elemento {
    /** Nombre de la compuerta declarada. */
    private final String nombre;

    /**
     * Crea una declaración de compuerta.
     *
     * @param nombre identificador de la compuerta
     * @param linea línea de origen
     * @param columna columna de origen
     */
    public DeclCompuerta(String nombre, int linea, int columna) {
        super(linea, columna);
        this.nombre = nombre;
    }

    /** @return nombre de la compuerta */
    public String getNombre() { return nombre; }
}
