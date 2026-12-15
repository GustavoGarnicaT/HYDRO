package codigo.semantica;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Ámbito léxico de HYDRO. Actualmente el lenguaje usa solo un ámbito global,
 * pero la estructura permite validar duplicados y resolver nombres.
 */
public class Ambito {

    private final String nombre;
    private final Ambito padre;
    private final Map<String, Simbolo> simbolos = new LinkedHashMap<String, Simbolo>();

    public Ambito(String nombre, Ambito padre) {
        this.nombre = nombre;
        this.padre = padre;
    }

    public String getNombre() { return nombre; }
    public Ambito getPadre() { return padre; }

    /** Define un símbolo en este ámbito. Devuelve false si ya existía. */
    public boolean definir(Simbolo simbolo) {
        if (simbolo == null || simbolo.getNombre() == null) {
            return false;
        }
        if (simbolos.containsKey(simbolo.getNombre())) {
            return false;
        }
        simbolos.put(simbolo.getNombre(), simbolo);
        return true;
    }

    public Simbolo resolverLocal(String nombre) {
        if (nombre == null) return null;
        return simbolos.get(nombre);
    }

    public Simbolo resolver(String nombre) {
        Simbolo local = resolverLocal(nombre);
        if (local != null) return local;
        return padre != null ? padre.resolver(nombre) : null;
    }

    public List<Simbolo> getSimbolos() {
        return Collections.unmodifiableList(new ArrayList<Simbolo>(simbolos.values()));
    }
}
