package codigo.ast;

/**
 * Clase base abstracta para todas las acciones que pueden ejecutarse en una regla HYDRO.
 * Forma parte del AST (árbol de Sintaxis Abstracta) y permite tratar de forma uniforme
 * acciones como ALERTA, ACTIVAR, DESACTIVAR, REPORTE, INCIDENTE y asignaciones.
 */
public abstract class Accion extends NodoAST {

    /**
     * Crea una acción con su posición en el código fuente.
     *
     * @param linea línea donde inicia la acción (base 0 interna del compilador)
     * @param columna columna donde inicia la acción (base 0 interna del compilador)
     */
    protected Accion(int linea, int columna) {
        super(linea, columna);
    }
}
