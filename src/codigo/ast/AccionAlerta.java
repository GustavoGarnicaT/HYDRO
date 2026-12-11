package codigo.ast;

/**
 * Acción del AST que representa la instrucción ALERTA.
 * Emite/declara un mensaje de alerta cuando se cumple una regla.
 */
public class AccionAlerta extends Accion {
    /** Mensaje literal de la alerta. */
    private final String mensaje;

    /**
     * Crea una acción ALERTA.
     *
     * @param mensaje texto del mensaje de alerta
     * @param linea línea de origen
     * @param columna columna de origen
     */
    public AccionAlerta(String mensaje, int linea, int columna) {
        super(linea, columna);
        this.mensaje = mensaje;
    }

    /** @return mensaje de la alerta */
    public String getMensaje() { return mensaje; }
}
