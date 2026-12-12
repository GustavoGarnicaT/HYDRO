package codigo.ide;

import codigo.sym;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Genera sugerencias conservadoras para palabras fijas de HYDRO. */
final class SugeridorReservadasHydro {

    private static final Map<Integer, String> PALABRAS = crearPalabras();

    private SugeridorReservadasHydro() {
    }

    /**
     * Obtiene una sugerencia solo si la palabra era válida en el estado CUP,
     * hay una única mejor coincidencia y la distancia es conservadora.
     */
    static String sugerir(String identificador, List<Integer> esperados) {
        if (identificador == null || identificador.isEmpty() || esperados == null || esperados.isEmpty()) {
            return null;
        }

        String mejorPalabra = null;
        int mejorDistancia = Integer.MAX_VALUE;
        boolean empate = false;
        for (Integer terminal : esperados) {
            String candidata = PALABRAS.get(terminal);
            if (candidata == null) {
                continue;
            }
            int distancia = distanciaDamerauLevenshtein(identificador, candidata);
            if (distancia < mejorDistancia) {
                mejorDistancia = distancia;
                mejorPalabra = candidata;
                empate = false;
            } else if (distancia == mejorDistancia && !candidata.equals(mejorPalabra)) {
                empate = true;
            }
        }
        if (mejorPalabra == null || empate || mejorDistancia > umbral(identificador.length())) {
            return null;
        }
        return mejorPalabra;
    }

    private static int umbral(int longitud) {
        if (longitud <= 4) return 1;
        return longitud <= 7 ? 2 : Math.max(2, longitud / 4);
    }

    /** Distancia de Damerau-Levenshtein para inserciones, borrados, cambios y transposiciones. */
    static int distanciaDamerauLevenshtein(String a, String b) {
        int[][] d = new int[a.length() + 1][b.length() + 1];
        for (int i = 0; i <= a.length(); i++) d[i][0] = i;
        for (int j = 0; j <= b.length(); j++) d[0][j] = j;
        for (int i = 1; i <= a.length(); i++) {
            for (int j = 1; j <= b.length(); j++) {
                int costo = a.charAt(i - 1) == b.charAt(j - 1) ? 0 : 1;
                int valor = Math.min(Math.min(d[i - 1][j] + 1, d[i][j - 1] + 1), d[i - 1][j - 1] + costo);
                if (i > 1 && j > 1 && a.charAt(i - 1) == b.charAt(j - 2)
                        && a.charAt(i - 2) == b.charAt(j - 1)) {
                    valor = Math.min(valor, d[i - 2][j - 2] + 1);
                }
                d[i][j] = valor;
            }
        }
        return d[a.length()][b.length()];
    }

    private static Map<Integer, String> crearPalabras() {
        LinkedHashMap<Integer, String> r = new LinkedHashMap<Integer, String>();
        r.put(sym.KW_HYDRO, "HYDRO"); r.put(sym.KW_ZONA, "ZONA"); r.put(sym.KW_TUBERIA, "TUBERIA");
        r.put(sym.KW_NODO, "NODO"); r.put(sym.KW_SENSOR, "SENSOR"); r.put(sym.KW_VALVULA, "VALVULA");
        r.put(sym.KW_COMPUERTA, "COMPUERTA"); r.put(sym.KW_REGLA, "REGLA"); r.put(sym.KW_CUANDO, "CUANDO");
        r.put(sym.KW_ENTONCES, "ENTONCES"); r.put(sym.KW_ALERTA, "ALERTA"); r.put(sym.KW_INCIDENTE, "INCIDENTE");
        r.put(sym.KW_ACTIVAR, "ACTIVAR"); r.put(sym.KW_DESACTIVAR, "DESACTIVAR"); r.put(sym.KW_REPORTE, "REPORTE");
        r.put(sym.KW_FIN, "FIN"); r.put(sym.TIPO_PRESION, "PRESION"); r.put(sym.TIPO_CAUDAL, "CAUDAL");
        r.put(sym.TIPO_TURBIDEZ, "TURBIDEZ"); r.put(sym.TIPO_GAS, "GAS"); r.put(sym.TIPO_ACUSTICO, "ACUSTICO");
        r.put(sym.TIPO_PIEZOELECTRICO, "PIEZOELECTRICO"); r.put(sym.OP_LOGICO_Y, "Y");
        r.put(sym.OP_LOGICO_O, "O"); r.put(sym.OP_LOGICO_NO, "NO");
        return r;
    }
}
