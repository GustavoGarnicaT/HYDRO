package codigo.semantica;

/**
 * Representa un símbolo declarado en la tabla semántica de HYDRO.
 * Contiene información de identificación, categoría, tipo, ámbito y posición.
 * No modela inicialización (SEM_05 deshabilitado por decisión del proyecto).
 */
public class Simbolo {

    private final String nombre;
    private final String categoria;
    private final String tipo;
    private final String ambito;
    private final int linea;
    private final int columna;
    private final String estado;
    private final boolean valido;

    public Simbolo(String nombre, String categoria, String tipo, String ambito,
                   int linea, int columna, String estado, boolean valido) {
        this.nombre = nombre;
        this.categoria = categoria;
        this.tipo = tipo == null ? "" : tipo;
        this.ambito = ambito == null ? "GLOBAL" : ambito;
        this.linea = linea;
        this.columna = columna;
        this.estado = estado == null ? "" : estado;
        this.valido = valido;
    }

    public String getNombre() { return nombre; }
    public String getCategoria() { return categoria; }
    public String getTipo() { return tipo; }
    public String getAmbito() { return ambito; }
    public int getLinea() { return linea; }
    public int getColumna() { return columna; }
    public String getEstado() { return estado; }
    public boolean isValido() { return valido; }
}
