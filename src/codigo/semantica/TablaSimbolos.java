package codigo.semantica;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Tabla de símbolos semántica de HYDRO.
 * Mantiene resolución por ámbito (solo GLOBAL) y una lista visual en orden
 * de aparición que puede incluir duplicados marcados como no válidos.
 */
public class TablaSimbolos {

    public static final String AMBITO_GLOBAL = "GLOBAL";

    private final Ambito global = new Ambito(AMBITO_GLOBAL, null);
    private final List<Simbolo> simbolosEnOrden = new ArrayList<Simbolo>();

    public Ambito getGlobal() { return global; }

    /**
     * Declara un símbolo. El primer símbolo con un nombre queda activo para
     * resolución; los duplicados se registran en la lista visual pero no
     * reemplazan al original.
     */
    public boolean declarar(Simbolo simbolo) {
        if (simbolo == null) return false;
        simbolosEnOrden.add(simbolo);
        if (!simbolo.isValido()) {
            return false;
        }
        return global.definir(simbolo);
    }

    public Simbolo resolver(String nombre) {
        return global.resolver(nombre);
    }

    public List<Simbolo> getSimbolos() {
        return Collections.unmodifiableList(new ArrayList<Simbolo>(simbolosEnOrden));
    }
}
