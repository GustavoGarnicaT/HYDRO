package codigo.ast;

/**
 * Declaración de una válvula en el programa HYDRO.
 * Representa un componente controlable de la red hidráulica.
 */
public class DeclValvula extends Elemento {
    /** Nombre de la válvula declarada. */
    private final String nombre;

    /**
     * Crea una declaración de válvula.
     *
     * @param nombre identificador de la válvula
     * @param linea línea de origen
     * @param columna columna de origen
     */
    public DeclValvula(String nombre, int linea, int columna) {
        super(linea, columna);
        this.nombre = nombre;
    }

    /** @return nombre de la válvula */
    public String getNombre() { return nombre; }
}
