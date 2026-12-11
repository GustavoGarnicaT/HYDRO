package codigo.ast;

/**
 * Declaración de un sensor en el programa HYDRO.
 * Incluye el nombre del sensor y su tipo (presi?n, caudal, etc.).
 */
public class DeclSensor extends Elemento {
    /** Nombre del sensor declarado. */
    private final String nombre;
    /** Tipo de sensor declarado. */
    private final TipoSensor tipoSensor;

    /**
     * Crea una declaración de sensor.
     *
     * @param nombre identificador del sensor
     * @param tipoSensor tipo del sensor
     * @param linea línea de origen
     * @param columna columna de origen
     */
    public DeclSensor(String nombre, TipoSensor tipoSensor, int linea, int columna) {
        super(linea, columna);
        this.nombre = nombre;
        this.tipoSensor = tipoSensor;
    }

    /** @return nombre del sensor */
    public String getNombre() { return nombre; }
    /** @return tipo del sensor */
    public TipoSensor getTipoSensor() { return tipoSensor; }
}
