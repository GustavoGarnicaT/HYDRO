package codigo.ast;

/**
 * Declaración de una tubería en el programa HYDRO.
 * Representa una conducci?n dentro de la red hidráulica.
 */
public class DeclTuberia extends Elemento {
    /** Nombre de la tubería declarada. */
    private final String nombre;

    /**
     * Crea una declaración de tubería.
     *
     * @param nombre identificador de la tubería
     * @param linea línea de origen
     * @param columna columna de origen
     */
    public DeclTuberia(String nombre, int linea, int columna) {
        super(linea, columna);
        this.nombre = nombre;
    }

    /** @return nombre de la tubería */
    public String getNombre() { return nombre; }
}
