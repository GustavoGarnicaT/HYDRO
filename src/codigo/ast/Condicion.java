package codigo.ast;

/**
 * Clase base abstracta para las condiciones usadas en una regla HYDRO.
 * Una condición aparece en la cl?usula CUANDO y puede ser relacional, lógica o negaci?n.
 */
public abstract class Condicion extends NodoAST {

    /**
     * Crea una condición con su posición en el código fuente.
     *
     * @param linea línea de origen
     * @param columna columna de origen
     */
    protected Condicion(int linea, int columna) {
        super(linea, columna);
    }
}
