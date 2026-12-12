package codigo.ide;

import codigo.Tokens;
import codigo.sym;
import java_cup.runtime.Scanner;
import java_cup.runtime.Symbol;
import codigo.ErrorHYDRO;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Adaptador CUP sobre los tokens válidos producidos por el análisis léxico
 * autoritativo. Los fragmentos con error léxico no se entregan al parser: su
 * diagnóstico ya fue registrado como léxico y no debe convertirse en uno
 * sintáctico.
 */
final class ScannerTokensHydro implements Scanner {

    private final List<ControladorCompiladorHydro.TokenAnalizado> tokens;
    private int indice;
    private final int lineaEof;
    private final int columnaEof;

    ScannerTokensHydro(List<ControladorCompiladorHydro.TokenAnalizado> tokens, String fuente) {
        this(tokens, fuente, Collections.<ErrorHYDRO>emptyList());
    }

    /**
     * Excluye solamente el segmento de sentencia que contiene un error léxico:
     * desde el primer carácter no blanco de su línea hasta el siguiente ';'.
     * Así CUP no concatena fragmentos válidos separados por el carácter inválido.
     */
    ScannerTokensHydro(List<ControladorCompiladorHydro.TokenAnalizado> tokens, String fuente,
            List<ErrorHYDRO> erroresLexicos) {
        this.tokens = filtrarSegmentosDanados(tokens, fuente, erroresLexicos);
        int[] posicion = posicionFinal(fuente);
        lineaEof = posicion[0];
        columnaEof = posicion[1];
    }

    private static List<ControladorCompiladorHydro.TokenAnalizado> filtrarSegmentosDanados(
            List<ControladorCompiladorHydro.TokenAnalizado> origen, String fuente,
            List<ErrorHYDRO> erroresLexicos) {
        if (origen == null || origen.isEmpty() || fuente == null || erroresLexicos == null
                || erroresLexicos.isEmpty()) return origen == null ? Collections.<ControladorCompiladorHydro.TokenAnalizado>emptyList() : origen;
        ArrayList<int[]> segmentos = new ArrayList<int[]>();
        for (ErrorHYDRO error : erroresLexicos) {
            int posicion = aIndice(fuente, error);
            if (posicion < 0) continue;
            int inicio = posicion;
            while (inicio > 0 && fuente.charAt(inicio - 1) != '\n' && fuente.charAt(inicio - 1) != '\r'
                    && fuente.charAt(inicio - 1) != ';' && fuente.charAt(inicio - 1) != '{'
                    && fuente.charAt(inicio - 1) != '}') inicio--;
            while (inicio < fuente.length() && Character.isWhitespace(fuente.charAt(inicio))
                    && fuente.charAt(inicio) != '\n' && fuente.charAt(inicio) != '\r') inicio++;
            int fin = posicion;
            while (fin < fuente.length() && fuente.charAt(fin) != ';'
                    && fuente.charAt(fin) != '\n' && fuente.charAt(fin) != '\r') fin++;
            if (fin < fuente.length() && fuente.charAt(fin) == ';') fin++;
            segmentos.add(new int[]{inicio, fin});
        }
        if (segmentos.isEmpty()) return origen;
        ArrayList<ControladorCompiladorHydro.TokenAnalizado> filtrados = new ArrayList<ControladorCompiladorHydro.TokenAnalizado>();
        boolean finPendiente = false;
        for (ControladorCompiladorHydro.TokenAnalizado token : origen) {
            int posicion = aIndice(fuente, token.getLinea(), token.getColumna());
            boolean danado = false;
            for (int[] segmento : segmentos) {
                if (posicion >= segmento[0] && posicion < segmento[1]) { danado = true; break; }
            }
            // FIN cierra el programa, no la sentencia léxicamente dañada.
            if (token.getToken() == Tokens.KW_FIN) { danado = false; finPendiente = true; }
            else if (token.getToken() == Tokens.DEL_PUNTO_COMA && finPendiente) { danado = false; finPendiente = false; }
            if (!danado) filtrados.add(token);
        }
        return filtrados;
    }

    private static int aIndice(String fuente, ErrorHYDRO error) {
        return error == null ? -1 : aIndice(fuente, error.getLinea(), error.getColumna());
    }

    private static int aIndice(String fuente, int lineaObjetivo, int columnaObjetivo) {
        if (lineaObjetivo < 0 || columnaObjetivo < 0) return -1;
        int linea = 0, columna = 0;
        for (int i = 0; i < fuente.length(); i++) {
            if (linea == lineaObjetivo && columna == columnaObjetivo) return i;
            if (fuente.charAt(i) == '\n') { linea++; columna = 0; } else columna++;
        }
        return linea == lineaObjetivo && columna == columnaObjetivo ? fuente.length() : -1;
    }

    @Override
    public Symbol next_token() {
        if (tokens == null || indice >= tokens.size()) {
            return new Symbol(sym.EOF, lineaEof, columnaEof, null);
        }
        ControladorCompiladorHydro.TokenAnalizado token = tokens.get(indice++);
        return new Symbol(convertir(token.getToken()), token.getLinea(), token.getColumna(), token.getLexema());
    }

    private static int convertir(Tokens token) {
        switch (token) {
            case KW_HYDRO: return sym.KW_HYDRO; case KW_ZONA: return sym.KW_ZONA;
            case KW_TUBERIA: return sym.KW_TUBERIA; case KW_NODO: return sym.KW_NODO;
            case KW_SENSOR: return sym.KW_SENSOR; case KW_VALVULA: return sym.KW_VALVULA;
            case KW_COMPUERTA: return sym.KW_COMPUERTA; case KW_REGLA: return sym.KW_REGLA;
            case KW_CUANDO: return sym.KW_CUANDO; case KW_ENTONCES: return sym.KW_ENTONCES;
            case KW_ALERTA: return sym.KW_ALERTA; case KW_INCIDENTE: return sym.KW_INCIDENTE;
            case KW_ACTIVAR: return sym.KW_ACTIVAR; case KW_DESACTIVAR: return sym.KW_DESACTIVAR;
            case KW_REPORTE: return sym.KW_REPORTE; case KW_FIN: return sym.KW_FIN;
            case TIPO_PRESION: return sym.TIPO_PRESION; case TIPO_CAUDAL: return sym.TIPO_CAUDAL;
            case TIPO_TURBIDEZ: return sym.TIPO_TURBIDEZ; case TIPO_GAS: return sym.TIPO_GAS;
            case TIPO_ACUSTICO: return sym.TIPO_ACUSTICO; case TIPO_PIEZOELECTRICO: return sym.TIPO_PIEZOELECTRICO;
            case ID: return sym.ID; case NUM_ENTERO: return sym.NUM_ENTERO; case NUM_REAL: return sym.NUM_REAL;
            case CADENA: return sym.CADENA; case OP_SUMA: return sym.OP_SUMA; case OP_RESTA: return sym.OP_RESTA;
            case OP_MULTIPLICACION: return sym.OP_MULTIPLICACION; case OP_DIVISION: return sym.OP_DIVISION;
            case OP_ASIGNACION: return sym.OP_ASIGNACION; case OP_MAYOR: return sym.OP_MAYOR;
            case OP_MENOR: return sym.OP_MENOR; case OP_MAYOR_IGUAL: return sym.OP_MAYOR_IGUAL;
            case OP_MENOR_IGUAL: return sym.OP_MENOR_IGUAL; case OP_IGUAL: return sym.OP_IGUAL;
            case OP_DIFERENTE: return sym.OP_DIFERENTE; case OP_LOGICO_Y: return sym.OP_LOGICO_Y;
            case OP_LOGICO_O: return sym.OP_LOGICO_O; case OP_LOGICO_NO: return sym.OP_LOGICO_NO;
            case DEL_LLAVE_ABRE: return sym.DEL_LLAVE_ABRE; case DEL_LLAVE_CIERRA: return sym.DEL_LLAVE_CIERRA;
            case DEL_PARENTESIS_ABRE: return sym.DEL_PARENTESIS_ABRE; case DEL_PARENTESIS_CIERRA: return sym.DEL_PARENTESIS_CIERRA;
            case DEL_PUNTO_COMA: return sym.DEL_PUNTO_COMA; case DEL_DOS_PUNTOS: return sym.DEL_DOS_PUNTOS;
            case DEL_COMA: return sym.DEL_COMA;
            default: throw new IllegalArgumentException("Token no entregable al parser: " + token);
        }
    }

    private static int[] posicionFinal(String fuente) {
        int linea = 0;
        int columna = 0;
        if (fuente != null) {
            for (int i = 0; i < fuente.length(); i++) {
                if (fuente.charAt(i) == '\n') { linea++; columna = 0; } else { columna++; }
            }
        }
        return new int[]{linea, columna};
    }
}
