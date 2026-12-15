package codigo;

import java_cup.runtime.Symbol;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * Extensión no generada de {@link Sintax} que conserva el contexto LR del
 * primer error. No altera la gramática ni el comportamiento de recuperación
 * de CUP; solamente publica los terminales aceptados por el estado que falló.
 */
public class SintaxConDiagnosticos extends Sintax {

    /** Límite defensivo frente a una gramática o entrada patológica. */
    private static final int MAX_DIAGNOSTICOS = 32;
    private final List<ContextoError> errores = new ArrayList<ContextoError>();
    private final Set<String> iniciosErrorLexico;

    /** Contexto inmutable capturado antes de que CUP altere su pila al recuperar. */
    public static final class ContextoError {
        private final Symbol simbolo;
        private final List<Integer> terminalesEsperados;
        private final Symbol ultimoTerminalAceptado;
        private final boolean faltaPuntoComa;
        private final boolean posiblePalabraReservadaMalEscrita;

        private ContextoError(Symbol simbolo, List<Integer> terminalesEsperados,
                Symbol ultimoTerminalAceptado, boolean faltaPuntoComa,
                boolean posiblePalabraReservadaMalEscrita) {
            this.simbolo = simbolo;
            this.terminalesEsperados = terminalesEsperados;
            this.ultimoTerminalAceptado = ultimoTerminalAceptado;
            this.faltaPuntoComa = faltaPuntoComa;
            this.posiblePalabraReservadaMalEscrita = posiblePalabraReservadaMalEscrita;
        }
        public Symbol getSimbolo() { return simbolo; }
        public int getTerminalInesperado() { return simbolo != null ? simbolo.sym : -1; }
        public List<Integer> getTerminalesEsperados() { return terminalesEsperados; }
        /** Último terminal desplazado antes de que CUP iniciara la recuperación. */
        public Symbol getUltimoTerminalAceptado() { return ultimoTerminalAceptado; }
        public boolean isFaltaPuntoComa() { return faltaPuntoComa; }
        /** La pila estaba en la forma {@code ID ID}, base de {@code ID ID error}. */
        public boolean isPosiblePalabraReservadaMalEscrita() {
            return posiblePalabraReservadaMalEscrita;
        }
    }

    public SintaxConDiagnosticos(java_cup.runtime.Scanner scanner) {
        this(scanner, Collections.<ErrorHYDRO>emptyList());
    }

    /** Los límites léxicos evitan sugerir sobre fragmentos separados por un error léxico. */
    public SintaxConDiagnosticos(java_cup.runtime.Scanner scanner, List<ErrorHYDRO> erroresLexicos) {
        super(scanner);
        iniciosErrorLexico = new HashSet<String>();
        if (erroresLexicos != null) {
            for (ErrorHYDRO error : erroresLexicos) {
                if (error != null && error.getLinea() >= 0 && error.getColumna() >= 0) {
                    iniciosErrorLexico.add(clave(error.getLinea(), error.getColumna()));
                }
            }
        }
    }

    /**
     * La recuperación se sincroniza en delimitadores explícitos de la
     * gramática. Una sola ficha de comprobación evita que CUP descarte una
     * declaración errónea posterior solo porque no puede validar tres fichas
     * por adelantado. El algoritmo CUP conserva su avance obligatorio y el
     * límite de 32 diagnósticos evita ciclos de recuperación patológicos.
     */
    @Override
    protected int error_sync_size() {
        return 1;
    }

    @Override
    public void syntax_error(Symbol simbolo) {
        if (errores.size() >= MAX_DIAGNOSTICOS) {
            done_parsing();
            return;
        }
        Symbol copia = simbolo == null ? null
                : new Symbol(simbolo.sym, simbolo.left, simbolo.right, simbolo.value);
        errores.add(new ContextoError(copia, calcularTerminalesEsperados(),
                copiar(ultimoTerminalAceptado()), false, pilaConDosIdentificadores()));
        if (errorSintactico == null) {
            String lexema = copia != null && copia.value != null ? copia.value.toString() : "#";
            errorSintactico = new ErrorHYDRO("SIN_01", "Token inesperado \"" + lexema + "\".",
                    copia != null ? copia.left : -1, copia != null ? copia.right : -1, lexema);
        }
    }

    @Override
    public void registrarIdentificadorRecuperado(Symbol simbolo, boolean enAccion) {
        if (errores.size() >= MAX_DIAGNOSTICOS) {
            done_parsing();
            return;
        }
        if (simbolo == null || esFragmentoJuntoAErrorLexico(simbolo)) {
            return;
        }
        errores.add(new ContextoError(copiar(simbolo), terminalesEsperadosParaFormaRecuperada(enAccion),
                copiar(ultimoTerminalAceptado()), false, false));
        if (errorSintactico == null) {
            String lexema = simbolo.value == null ? "#" : simbolo.value.toString();
            errorSintactico = new ErrorHYDRO("SIN_01", "Token inesperado \"" + lexema + "\".",
                    simbolo.left, simbolo.right, lexema);
        }
    }

    @Override
    public void registrarFaltaPuntoComa(Symbol simbolo) {
        if (errores.size() >= MAX_DIAGNOSTICOS) {
            done_parsing();
            return;
        }
        // La forma recuperada ELEMENTO ::= ID ID error ya publica el diagnóstico
        // de identificador inesperado. Su "falta ;" sintética resulta engañosa
        // cuando la causa real es una palabra reservada mal escrita seguida de
        // otro componente inválido; además, una falta de ';' genuina ya la
        // informa syntax_error() con la posición correcta.
        if (esFormaRecuperadaIdIdError()) {
            return;
        }
        if (simbolo == null || simbolo.left < 0 || simbolo.right < 0 || simbolo.value == null) return;
        String texto = simbolo.value.toString();
        if (texto.isEmpty()) return;
        Symbol puntoComa = new Symbol(sym.DEL_PUNTO_COMA, simbolo.left,
                simbolo.right + texto.length(), ";");
        errores.add(new ContextoError(puntoComa,
                Collections.singletonList(Integer.valueOf(sym.DEL_PUNTO_COMA)), copiar(simbolo), true, false));
    }

    /** Dos símbolos ID consecutivos en la pila anticipan {@code ID ID error}. */
    private boolean pilaConDosIdentificadores() {
        if (stack == null || stack.size() < 2) {
            return false;
        }
        Object cima = stack.peek();
        Object anterior = stack.elementAt(stack.size() - 2);
        return cima instanceof Symbol && anterior instanceof Symbol
                && ((Symbol) cima).sym == sym.ID
                && ((Symbol) anterior).sym == sym.ID;
    }

    /** Indica si la reducción en curso es {@code ELEMENTO ::= ID ID error}. */
    private boolean esFormaRecuperadaIdIdError() {
        if (stack == null || stack.size() < 3) {
            return false;
        }
        Object cima = stack.peek();
        Object segundo = stack.elementAt(stack.size() - 2);
        Object primero = stack.elementAt(stack.size() - 3);
        return cima instanceof Symbol && segundo instanceof Symbol && primero instanceof Symbol
                && ((Symbol) cima).sym == sym.error
                && ((Symbol) segundo).sym == sym.ID
                && ((Symbol) primero).sym == sym.ID;
    }

    /**
     * Devuelve una instantánea de los terminales que CUP podía aceptar antes
     * del símbolo inesperado. El estado se lee mediante la API protegida real
     * de lr_parser (stack y get_action), no mediante reflexión privada.
     */
    public List<ContextoError> getErrores() {
        return Collections.unmodifiableList(errores);
    }

    /** @return categoría CUP del símbolo que desencadenó el primer error. */
    @Override
    public void unrecovered_syntax_error(Symbol simbolo) throws java.lang.Exception {
        if (errores.isEmpty()) {
            syntax_error(simbolo);
        }
        throw new Exception("SIN_01");
    }

    @SuppressWarnings("unchecked")
    private List<Integer> calcularTerminalesEsperados() {
        if (stack == null || stack.empty()) {
            return Collections.emptyList();
        }
        Object cima = stack.peek();
        if (!(cima instanceof Symbol)) {
            return Collections.emptyList();
        }

        int estado = ((Symbol) cima).parse_state;
        ArrayList<Integer> resultado = new ArrayList<Integer>();
        for (int terminal = sym.EOF; terminal <= sym.DEL_COMA; terminal++) {
            // En CUP, la acción 0 representa error; shift/reduce/accept son
            // acciones distintas de cero.
            if (terminal != sym.error && get_action(estado, terminal) != 0) {
                resultado.add(Integer.valueOf(terminal));
            }
        }
        return Collections.unmodifiableList(resultado);
    }

    /** Busca el último terminal real de la pila, sin confundir no terminales CUP. */
    @SuppressWarnings("unchecked")
    private Symbol ultimoTerminalAceptado() {
        if (stack == null) return null;
        for (int indice = stack.size() - 1; indice >= 0; indice--) {
            Object candidato = stack.elementAt(indice);
            if (!(candidato instanceof Symbol)) continue;
            Symbol simbolo = (Symbol) candidato;
            if (simbolo.sym >= sym.EOF && simbolo.sym <= sym.DEL_COMA) return simbolo;
        }
        return null;
    }

    private static Symbol copiar(Symbol simbolo) {
        return simbolo == null ? null
                : new Symbol(simbolo.sym, simbolo.left, simbolo.right, simbolo.value);
    }

    private boolean esFragmentoJuntoAErrorLexico(Symbol simbolo) {
        if (simbolo.value == null || simbolo.left < 0 || simbolo.right < 0) return false;
        int fin = simbolo.right + simbolo.value.toString().length();
        return iniciosErrorLexico.contains(clave(simbolo.left, fin));
    }

    private static String clave(int linea, int columna) {
        return linea + ":" + columna;
    }

    private static List<Integer> terminalesEsperadosParaFormaRecuperada(boolean enAccion) {
        ArrayList<Integer> terminales = new ArrayList<Integer>();
        if (enAccion) {
            terminales.add(Integer.valueOf(sym.KW_ALERTA));
            terminales.add(Integer.valueOf(sym.KW_INCIDENTE));
            terminales.add(Integer.valueOf(sym.KW_ACTIVAR));
            terminales.add(Integer.valueOf(sym.KW_DESACTIVAR));
            terminales.add(Integer.valueOf(sym.KW_REPORTE));
        } else {
            terminales.add(Integer.valueOf(sym.KW_ZONA));
            terminales.add(Integer.valueOf(sym.KW_TUBERIA));
            terminales.add(Integer.valueOf(sym.KW_NODO));
            terminales.add(Integer.valueOf(sym.KW_SENSOR));
            terminales.add(Integer.valueOf(sym.KW_VALVULA));
            terminales.add(Integer.valueOf(sym.KW_COMPUERTA));
            terminales.add(Integer.valueOf(sym.KW_REGLA));
        }
        return Collections.unmodifiableList(terminales);
    }
}
