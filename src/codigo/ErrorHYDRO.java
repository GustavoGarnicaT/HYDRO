package codigo;

/**
 * Representa un error detectado durante el análisis léxico o sintáctico.
 * Almacena codigo de error, mensaje, posición (linea/columna) y lexema relacionado.
 */
public class ErrorHYDRO {

    /** Código del error (por ejemplo, ERR_LEX_01 o SIN_01). */
    private String codigo;
    /** Mensaje descriptivo del error. */
    private String mensaje;
    /** Línea donde ocurri? el error (base 0 interna del compilador). */
    private int linea;
    /** Columna donde ocurri? el error (base 0 interna del compilador). */
    private int columna;
    /** Lexema asociado al error (o valor cercano al punto de falla). */
    private String lexema;

    /**
     * Crea un objeto de error con la información de diagnóstico.
     *
     * @param codigo código del error
     * @param mensaje mensaje descriptivo
     * @param linea línea del error (base 0 interna)
     * @param columna columna del error (base 0 interna)
     * @param lexema lexema asociado
     */
    public ErrorHYDRO(String codigo, String mensaje, int linea, int columna, String lexema) {
        this.codigo = codigo;
        this.mensaje = mensaje;
        this.linea = linea;
        this.columna = columna;
        this.lexema = lexema;
    }

    /** @return código del error */
    public String getCodigo() { return codigo; }
    /** @return mensaje descriptivo */
    public String getMensaje() { return mensaje; }
    /** @return línea del error (base 0 interna) */
    public int getLinea() { return linea; }
    /** @return columna del error (base 0 interna) */
    public int getColumna() { return columna; }
    /** @return lexema asociado al error */
    public String getLexema() { return lexema; }

    /**
     * Devuelve una representaci?n legible del error para consola/reportes.
     * Conserva el código, la posición y el lexema.
     */
    @Override
    public String toString() {
        return String.format("[ERR_%s] Línea %d, Columna %d: %s (lexema: %s)", codigo, linea, columna, mensaje, lexema);
    }
}
