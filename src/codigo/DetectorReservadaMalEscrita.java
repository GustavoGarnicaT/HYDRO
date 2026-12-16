package codigo;

public final class DetectorReservadaMalEscrita {

    private static final String[] PALABRAS = {
        "HYDRO", "ZONA", "TUBERIA", "NODO", "SENSOR", "VALVULA", "COMPUERTA",
        "REGLA", "CUANDO", "ENTONCES", "ALERTA", "INCIDENTE", "ACTIVAR", "DESACTIVAR", "REPORTE", "FIN",
        "PRESION", "CAUDAL", "TURBIDEZ", "GAS", "ACUSTICO", "PIEZOELECTRICO",
        "Y", "O", "NO"
    };

    private DetectorReservadaMalEscrita() {}

    /** Devuelve la reservada/tipo sugerido solo si es una errata segura; si no, null. */
    public static String sugerir(String lexema) {
        if (lexema == null || lexema.isEmpty()) return null;
        // Solo MAYÚSCULAS A-Z: evita falsos positivos con IDs de usuario (zona_norte, s1, mi_sensor, ZONA1)
        for (int i = 0; i < lexema.length(); i++) {
            char c = lexema.charAt(i);
            if (c < 'A' || c > 'Z') return null;
        }
        for (String p : PALABRAS) {
            if (p.equals(lexema)) return null; // reservada exacta (ya la reconoce el lexer)
        }
        String mejor = null;
        int mejorDist = Integer.MAX_VALUE;
        boolean empate = false;
        for (String candidata : PALABRAS) {
            int dist = distanciaDamerauLevenshtein(lexema, candidata);
            if (dist < mejorDist) {
                mejorDist = dist;
                mejor = candidata;
                empate = false;
            } else if (dist == mejorDist) {
                empate = true;
            }
        }
        // Conservador: solo 1 edición y una única candidata
        if (mejor == null || empate || mejorDist != 1) return null;
        return mejor;
    }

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
}