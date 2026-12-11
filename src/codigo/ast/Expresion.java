package codigo.ast;

/**
 * Clase base abstracta para las expresiones del lenguaje HYDRO.
 * Una expresión puede ser un literal, un identificador o una operación aritmética.
 */
public abstract class Expresion extends NodoAST {

    /**
     * Crea una expresión con su posición en el código fuente.
     *
     * @param linea línea de origen
     * @param columna columna de origen
     */
    protected Expresion(int linea, int columna) {
        super(linea, columna);
    }
}
