package codigo.ide.derivacion;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Resultado de captura de derivación real del parser CUP.
 * Puede representar una derivación completa o parcial.
 */
public class ArbolDerivacion {

    private final NodoDerivacion raiz;
    private final boolean completa;
    private final boolean errorSintactico;
    private final boolean errorLexico;
    private final boolean errorIrrecuperable;
    private final String mensajeEstado;
    private final List<String> diagnosticos;

    public ArbolDerivacion(NodoDerivacion raiz,
                           boolean completa,
                           boolean errorSintactico,
                           boolean errorLexico,
                           String mensajeEstado,
                           List<String> diagnosticos) {
        this(raiz, completa, errorSintactico, errorLexico, !completa && errorSintactico, mensajeEstado, diagnosticos);
    }

    public ArbolDerivacion(NodoDerivacion raiz,
                           boolean completa,
                           boolean errorSintactico,
                           boolean errorLexico,
                           boolean errorIrrecuperable,
                           String mensajeEstado,
                           List<String> diagnosticos) {
        this.raiz = raiz;
        this.completa = completa;
        this.errorSintactico = errorSintactico;
        this.errorLexico = errorLexico;
        this.errorIrrecuperable = errorIrrecuperable;
        this.mensajeEstado = mensajeEstado == null ? "" : mensajeEstado;
        this.diagnosticos = diagnosticos == null ? new ArrayList<String>() : new ArrayList<String>(diagnosticos);
    }

    public NodoDerivacion getRaiz() { return raiz; }
    public boolean isCompleta() { return completa; }
    public boolean isErrorSintactico() { return errorSintactico; }
    public boolean isErrorLexico() { return errorLexico; }
    public boolean isErrorIrrecuperable() { return errorIrrecuperable; }
    public String getMensajeEstado() { return mensajeEstado; }
    public List<String> getDiagnosticos() { return Collections.unmodifiableList(diagnosticos); }

    public boolean tieneRaiz() { return raiz != null; }

    public boolean isRecuperada() {
        return completa && errorSintactico && !errorIrrecuperable;
    }

    public boolean esExitosa() {
        return completa && !errorSintactico && !errorLexico && !errorIrrecuperable && raiz != null;
    }

    public int contarNodos() {
        return raiz == null ? 0 : raiz.contarNodos();
    }
}
