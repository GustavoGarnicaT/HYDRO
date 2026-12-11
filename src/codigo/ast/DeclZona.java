package codigo.ast;

/**
 * Declaración de una zona en el programa HYDRO.
 * Una zona agrupa o identifica un sector de la red hidráulica.
 */
public class DeclZona extends Elemento {
    /** Nombre de la zona declarada. */
    private final String nombre;

    /**
     * Crea una declaración de zona.
     *
     * @param nombre identificador de la zona
     * @param linea línea de origen
     * @param columna columna de origen
     */
    public DeclZona(String nombre, int linea, int columna) {
        super(linea, columna);
        this.nombre = nombre;
    }

    /** @return nombre de la zona */
    public String getNombre() { return nombre; }
}
