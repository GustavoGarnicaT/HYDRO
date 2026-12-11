package codigo.ast;

/**
 * Acción del AST que representa la instrucción REPORTE.
 * Genera/declara un reporte con el mensaje indicado.
 */
public class AccionReporte extends Accion {
    /** Mensaje literal del reporte. */
    private final String mensaje;

    /**
     * Crea una acción REPORTE.
     *
     * @param mensaje texto del reporte
     * @param linea línea de origen
     * @param columna columna de origen
     */
    public AccionReporte(String mensaje, int linea, int columna) {
        super(linea, columna);
        this.mensaje = mensaje;
    }

    /** @return mensaje del reporte */
    public String getMensaje() { return mensaje; }
}
