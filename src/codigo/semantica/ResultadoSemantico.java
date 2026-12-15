package codigo.semantica;

import codigo.ErrorHYDRO;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Resultado de la fase de análisis semántico.
 * Contiene tabla de símbolos y diagnósticos semánticos.
 */
public class ResultadoSemantico {

    private final TablaSimbolos tablaSimbolos;
    private final List<ErrorHYDRO> errores;

    public ResultadoSemantico(TablaSimbolos tablaSimbolos, List<ErrorHYDRO> errores) {
        this.tablaSimbolos = tablaSimbolos;
        this.errores = errores == null
                ? Collections.<ErrorHYDRO>emptyList()
                : Collections.unmodifiableList(new ArrayList<ErrorHYDRO>(errores));
    }

    public TablaSimbolos getTablaSimbolos() { return tablaSimbolos; }
    public List<ErrorHYDRO> getErrores() { return errores; }
    public boolean tieneErrores() { return !errores.isEmpty(); }
}
