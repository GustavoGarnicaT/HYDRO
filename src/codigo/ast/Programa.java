package codigo.ast;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Nodo raíz del AST de un programa HYDRO.
 * Contiene la lista de elementos del programa (declaraciones y reglas) en orden de aparici?n.
 */
public class Programa extends NodoAST {
    /** Lista inmutable de elementos del programa. */
    private final List<Elemento> elementos;

    /**
     * Crea el nodo raíz del programa.
     *
     * @param elementos elementos (declaraciones/reglas) del programa
     * @param linea línea de origen
     * @param columna columna de origen
     */
    public Programa(List<Elemento> elementos, int linea, int columna) {
        super(linea, columna);
        this.elementos = Collections.unmodifiableList(new ArrayList<Elemento>(elementos));
    }

    /** @return lista inmutable de elementos del programa */
    public List<Elemento> getElementos() {
        return elementos;
    }
}
