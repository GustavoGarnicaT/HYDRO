package codigo.ast;

/**
 * Acción del AST que representa la instrucción INCIDENTE.
 * Registra o declara un incidente asociado a un identificador/mensaje.
 */
public class AccionIncidente extends Accion {
    /** Nombre o identificador del incidente. */
    private final String nombre;

    /**
     * Crea una acción INCIDENTE.
     *
     * @param nombre identificador del incidente
     * @param linea línea de origen
     * @param columna columna de origen
     */
    public AccionIncidente(String nombre, int linea, int columna) {
        super(linea, columna);
        this.nombre = nombre;
    }

    /** @return identificador del incidente */
    public String getNombre() { return nombre; }
}
