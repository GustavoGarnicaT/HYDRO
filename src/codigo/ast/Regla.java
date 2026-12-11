package codigo.ast;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Nodo AST que representa una regla HYDRO.
 * Una regla tiene nombre, una condición (CUANDO) y una lista de acciones (ENTONCES).
 */
public class Regla extends Elemento {
    /** Nombre de la regla. */
    private final String nombre;
    /** Condición que dispara la regla. */
    private final Condicion condicion;
    /** Lista inmutable de acciones a ejecutar cuando se cumple la condición. */
    private final List<Accion> acciones;

    /**
     * Crea una regla HYDRO.
     *
     * @param nombre nombre de la regla
     * @param condicion condición de la regla
     * @param acciones acciones asociadas
     * @param linea línea de origen
     * @param columna columna de origen
     */
    public Regla(String nombre, Condicion condicion, List<Accion> acciones, int linea, int columna) {
        super(linea, columna);
        this.nombre = nombre;
        this.condicion = condicion;
        this.acciones = Collections.unmodifiableList(new ArrayList<Accion>(acciones));
    }

    /** @return nombre de la regla */
    public String getNombre() { return nombre; }
    /** @return condición de la regla */
    public Condicion getCondicion() { return condicion; }
    /** @return lista inmutable de acciones */
    public List<Accion> getAcciones() { return acciones; }
}
