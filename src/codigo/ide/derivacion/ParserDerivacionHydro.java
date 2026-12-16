package codigo.ide.derivacion;

import codigo.ErrorHYDRO;
import codigo.SintaxConDiagnosticos;
import codigo.sym;
import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java_cup.runtime.Symbol;

/**
 * Parser CUP que captura la derivación real usando la pila del parser en do_action().
 * No modifica la gramática ni las acciones semánticas existentes.
 */
public class ParserDerivacionHydro extends SintaxConDiagnosticos {

    private final Map<Symbol, NodoDerivacion> nodosPorSimbolo = new IdentityHashMap<Symbol, NodoDerivacion>();
    private final List<NodoDerivacion> raicesParciales = new ArrayList<NodoDerivacion>();
    private NodoDerivacion raizCompleta;
    private boolean produccion0Reducida;
    private boolean errorSintacticoRecuperable;
    private boolean errorIrrecuperable;
    private boolean capturaInvalida;
    private String mensajeCaptura = "";

    public ParserDerivacionHydro(java_cup.runtime.Scanner s) {
        super(s);
    }

    public ParserDerivacionHydro(java_cup.runtime.Scanner s, List<ErrorHYDRO> erroresLexicos) {
        super(s, erroresLexicos);
    }

    @Override
    public Symbol do_action(int act_num, java_cup.runtime.lr_parser parser, java.util.Stack stack, int top) throws Exception {
        short[][] tablaProduccion = parser != null ? parser.production_table() : production_table();
        short[] prod = tablaProduccion[act_num];
        int rhsSize = prod[1];
        CatalogoProduccionesHydro.Produccion info = CatalogoProduccionesHydro.porNumero(act_num);

        List<NodoDerivacion> hijos = new ArrayList<NodoDerivacion>();
        try {
            if (rhsSize == 0) {
                hijos.add(NodoDerivacion.epsilon());
            } else {
                for (int i = 0; i < rhsSize; i++) {
                    int index = top - rhsSize + 1 + i;
                    Symbol sym = (Symbol) stack.elementAt(index);
                    NodoDerivacion existente = nodosPorSimbolo.get(sym);
                    if (existente != null) {
                        hijos.add(existente);
                    } else if (sym.sym == codigo.sym.error) {
                        String lexErr = sym.value == null ? null : String.valueOf(sym.value);
                        hijos.add(NodoDerivacion.error("error", lexErr, sym.left, sym.right));
                    } else {
                        hijos.add(NodoDerivacion.terminal(nombreTerminal(sym.sym), valorLexema(sym), sym.left, sym.right));
                    }
                }
            }
        } catch (RuntimeException ex) {
            capturaInvalida = true;
            mensajeCaptura = "No se pudo capturar la producción " + act_num + ": " + ex.getClass().getSimpleName();
        }

        Symbol resultado = super.do_action(act_num, parser, stack, top);

        if (!capturaInvalida) {
            String lhs = info != null ? info.getLhs() : ("NT#" + prod[0]);
            String texto = info != null ? info.getTexto() : (lhs + " ::= <producción " + act_num + ">");
            NodoDerivacion nodo = NodoDerivacion.noTerminal(lhs, act_num, texto, hijos);
            nodosPorSimbolo.put(resultado, nodo);
            for (NodoDerivacion hijo : hijos) {
                if (hijo.getTipo() == NodoDerivacion.Tipo.NO_TERMINAL) {
                    removerPorIdentidad(raicesParciales, hijo);
                }
            }
            if (act_num == 0) {
                raizCompleta = nodo;
                produccion0Reducida = true;
            } else {
                raicesParciales.add(nodo);
            }
        }

        return resultado;
    }

    private static void removerPorIdentidad(List<NodoDerivacion> lista, NodoDerivacion objetivo) {
        for (int i = lista.size() - 1; i >= 0; i--) {
            if (lista.get(i) == objetivo) {
                lista.remove(i);
                return;
            }
        }
    }

    @Override
    public void syntax_error(Symbol cur_token) {
        errorSintacticoRecuperable = true;
        super.syntax_error(cur_token);
    }

    @Override
    public void unrecovered_syntax_error(Symbol cur_token) throws Exception {
        errorIrrecuperable = true;
        super.unrecovered_syntax_error(cur_token);
    }

    public ArbolDerivacion getArbolDerivacion(boolean huboErrorLexico) {
        List<String> diagnosticos = new ArrayList<String>();
        for (ContextoError err : getErrores()) {
            diagnosticos.add(formatearContextoError(err));
        }
        if (capturaInvalida && !mensajeCaptura.isEmpty()) {
            diagnosticos.add(mensajeCaptura);
        }

        boolean tieneErroresSintacticos = errorSintacticoRecuperable || errorIrrecuperable || !getErrores().isEmpty();
        boolean completa = produccion0Reducida && !errorIrrecuperable && raizCompleta != null;

        NodoDerivacion raiz = completa ? raizCompleta : null;
        if (raiz == null) {
            if (!raicesParciales.isEmpty()) {
                List<NodoDerivacion> visibles = new ArrayList<NodoDerivacion>();
                int inicio = Math.max(0, raicesParciales.size() - 25);
                for (int i = inicio; i < raicesParciales.size(); i++) {
                    visibles.add(raicesParciales.get(i));
                }
                raiz = NodoDerivacion.noTerminal("DERIVACIÓN_PARCIAL", -1,
                        "No se completó la producción inicial (producción 0). Se muestran subárboles reales capturados.", visibles);
            } else {
                raiz = NodoDerivacion.noTerminal("SIN_DERIVACIÓN", -1,
                        "No se capturaron reducciones reales del parser.", new ArrayList<NodoDerivacion>());
            }
        }

        String estado;
        if (completa && !tieneErroresSintacticos && !huboErrorLexico) {
            estado = "Derivación completa capturada desde el parser CUP.";
        } else if (completa && tieneErroresSintacticos && !huboErrorLexico) {
            estado = "Derivación completa con recuperación de errores sintácticos (compilación fallida).";
        } else if (completa && !tieneErroresSintacticos && huboErrorLexico) {
            estado = "Derivación completada tras excluir segmentos con error léxico (compilación fallida).";
        } else if (completa) {
            estado = "Derivación con errores léxicos y sintácticos recuperados (compilación fallida).";
        } else if (errorIrrecuperable && huboErrorLexico) {
            estado = "Derivación parcial por error léxico y sintáctico irrecuperable.";
        } else if (errorIrrecuperable) {
            estado = "Derivación parcial por error sintáctico irrecuperable.";
        } else if (huboErrorLexico) {
            estado = "Derivación parcial con error léxico: no se completó la producción inicial.";
        } else {
            estado = "Derivación parcial/incompleta: no se alcanzó la producción inicial.";
        }

        return new ArbolDerivacion(raiz, completa, tieneErroresSintacticos, huboErrorLexico, errorIrrecuperable, estado, diagnosticos);
    }

    private static String formatearContextoError(ContextoError err) {
        if (err == null) return "Error sintáctico";
        Symbol s = err.getSimbolo();
        String pos = (s != null && s.left >= 0 && s.right >= 0)
                ? " [" + (s.left + 1) + ":" + (s.right + 1) + "]" : "";
        if (err.isFaltaPuntoComa()) {
            return "Falta ';' esperado" + pos;
        }
        String lex = (s != null && s.value != null) ? String.valueOf(s.value) : "#";
        return "Token inesperado \"" + lex + "\"" + pos;
    }

    private static String valorLexema(Symbol sym) {
        if (sym == null) return "";
        if (sym.value == null) return sym.sym == codigo.sym.EOF ? "<EOF>" : "";
        return String.valueOf(sym.value);
    }

    public static String nombreTerminal(int id) {
        try {
            for (Field f : sym.class.getFields()) {
                if (f.getType() == int.class && f.getInt(null) == id) {
                    return f.getName();
                }
            }
        } catch (Exception ignored) {
        }
        return "SYM#" + id;
    }
}
