package codigo.ast;

/**
 * Clase base abstracta para los elementos de nivel superior de un programa HYDRO.
 * Un elemento puede ser una declaración (zona, sensor, etc.) o una regla.
 */
public abstract class Elemento extends NodoAST {

    /**
     * Crea un elemento con su posición en el código fuente.
     *
     * @param linea línea de origen
     * @param columna columna de origen
     */
    protected Elemento(int linea, int columna) {
        super(linea, columna);
    }
}
