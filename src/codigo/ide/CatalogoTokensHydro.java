package codigo.ide;

import codigo.Tokens;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Catálogo estático de todos los tokens declarados en {@link Tokens}.
 * La información de patrón y acción se basa en las especificaciones léxicas
 * reales de Lexer.flex / LexerCup.flex (sin inventar reglas).
 */
public final class CatalogoTokensHydro {

    public static final class Entrada {
        private final int numero;
        private final String token;
        private final String patron;
        private final String ejemplo;
        private final String accion;

        public Entrada(int numero, String token, String patron, String ejemplo, String accion) {
            this.numero = numero;
            this.token = token;
            this.patron = patron;
            this.ejemplo = ejemplo;
            this.accion = accion;
        }

        public int getNumero() { return numero; }
        public String getToken() { return token; }
        public String getPatron() { return patron; }
        public String getEjemplo() { return ejemplo; }
        public String getAccion() { return accion; }
    }

    private static final List<Entrada> ENTRADAS = crearEntradas();

    private CatalogoTokensHydro() {
    }

    public static List<Entrada> obtenerEntradas() {
        return ENTRADAS;
    }

    public static int totalDeclarados() {
        return Tokens.values().length;
    }

    private static List<Entrada> crearEntradas() {
        List<Entrada> l = new ArrayList<Entrada>();
        int n = 1;
        // Palabras reservadas
        l.add(new Entrada(n++, "KW_HYDRO", "\"HYDRO\"", "HYDRO", "Reconoce palabra reservada HYDRO y devuelve KW_HYDRO."));
        l.add(new Entrada(n++, "KW_ZONA", "\"ZONA\"", "ZONA", "Reconoce palabra reservada ZONA y devuelve KW_ZONA."));
        l.add(new Entrada(n++, "KW_TUBERIA", "\"TUBERIA\"", "TUBERIA", "Reconoce palabra reservada TUBERIA y devuelve KW_TUBERIA."));
        l.add(new Entrada(n++, "KW_NODO", "\"NODO\"", "NODO", "Reconoce palabra reservada NODO y devuelve KW_NODO."));
        l.add(new Entrada(n++, "KW_SENSOR", "\"SENSOR\"", "SENSOR", "Reconoce palabra reservada SENSOR y devuelve KW_SENSOR."));
        l.add(new Entrada(n++, "KW_VALVULA", "\"VALVULA\"", "VALVULA", "Reconoce palabra reservada VALVULA y devuelve KW_VALVULA."));
        l.add(new Entrada(n++, "KW_COMPUERTA", "\"COMPUERTA\"", "COMPUERTA", "Reconoce palabra reservada COMPUERTA y devuelve KW_COMPUERTA."));
        l.add(new Entrada(n++, "KW_REGLA", "\"REGLA\"", "REGLA", "Reconoce palabra reservada REGLA y devuelve KW_REGLA."));
        l.add(new Entrada(n++, "KW_CUANDO", "\"CUANDO\"", "CUANDO", "Reconoce palabra reservada CUANDO y devuelve KW_CUANDO."));
        l.add(new Entrada(n++, "KW_ENTONCES", "\"ENTONCES\"", "ENTONCES", "Reconoce palabra reservada ENTONCES y devuelve KW_ENTONCES."));
        l.add(new Entrada(n++, "KW_ALERTA", "\"ALERTA\"", "ALERTA", "Reconoce palabra reservada ALERTA y devuelve KW_ALERTA."));
        l.add(new Entrada(n++, "KW_INCIDENTE", "\"INCIDENTE\"", "INCIDENTE", "Reconoce palabra reservada INCIDENTE y devuelve KW_INCIDENTE."));
        l.add(new Entrada(n++, "KW_ACTIVAR", "\"ACTIVAR\"", "ACTIVAR", "Reconoce palabra reservada ACTIVAR y devuelve KW_ACTIVAR."));
        l.add(new Entrada(n++, "KW_DESACTIVAR", "\"DESACTIVAR\"", "DESACTIVAR", "Reconoce palabra reservada DESACTIVAR y devuelve KW_DESACTIVAR."));
        l.add(new Entrada(n++, "KW_REPORTE", "\"REPORTE\"", "REPORTE", "Reconoce palabra reservada REPORTE y devuelve KW_REPORTE."));
        l.add(new Entrada(n++, "KW_FIN", "\"FIN\"", "FIN", "Reconoce palabra reservada FIN y devuelve KW_FIN."));

        // Tipos de sensor
        l.add(new Entrada(n++, "TIPO_PRESION", "\"PRESION\"", "PRESION", "Reconoce tipo de sensor PRESION y devuelve TIPO_PRESION."));
        l.add(new Entrada(n++, "TIPO_CAUDAL", "\"CAUDAL\"", "CAUDAL", "Reconoce tipo de sensor CAUDAL y devuelve TIPO_CAUDAL."));
        l.add(new Entrada(n++, "TIPO_TURBIDEZ", "\"TURBIDEZ\"", "TURBIDEZ", "Reconoce tipo de sensor TURBIDEZ y devuelve TIPO_TURBIDEZ."));
        l.add(new Entrada(n++, "TIPO_GAS", "\"GAS\"", "GAS", "Reconoce tipo de sensor GAS y devuelve TIPO_GAS."));
        l.add(new Entrada(n++, "TIPO_ACUSTICO", "\"ACUSTICO\"", "ACUSTICO", "Reconoce tipo de sensor ACUSTICO y devuelve TIPO_ACUSTICO."));
        l.add(new Entrada(n++, "TIPO_PIEZOELECTRICO", "\"PIEZOELECTRICO\"", "PIEZOELECTRICO", "Reconoce tipo de sensor PIEZOELECTRICO y devuelve TIPO_PIEZOELECTRICO."));

        // Literales e identificadores
        l.add(new Entrada(n++, "ID", "{LETRA}({LETRA}|{DIGITO})*  (LETRA=[a-zA-Z_], DIGITO=[0-9])", "sensor_presion", "Si coincide con palabra reservada cercana (distancia 1, A-Z), reporta ERR_LEX_09; si no, devuelve ID."));
        l.add(new Entrada(n++, "NUM_ENTERO", "{DIGITOS}  (DIGITOS=[0-9]+)", "30", "Reconoce número entero y devuelve NUM_ENTERO."));
        l.add(new Entrada(n++, "NUM_REAL", "{DIGITOS}\\.{DIGITOS}", "3.14", "Reconoce número real con parte entera y decimal y devuelve NUM_REAL."));
        l.add(new Entrada(n++, "CADENA", "\\\"[^\\\"\\r\\n]*\\\"", "\"POSIBLE_FUGA\"", "Reconoce cadena entre comillas dobles (sin salto de línea) y devuelve CADENA."));

        // Operadores aritméticos y de asignación
        l.add(new Entrada(n++, "OP_SUMA", "\"+\"", "+", "Reconoce operador suma y devuelve OP_SUMA."));
        l.add(new Entrada(n++, "OP_RESTA", "\"-\"", "-", "Reconoce operador resta y devuelve OP_RESTA."));
        l.add(new Entrada(n++, "OP_MULTIPLICACION", "\"*\"", "*", "Reconoce operador multiplicación y devuelve OP_MULTIPLICACION."));
        l.add(new Entrada(n++, "OP_DIVISION", "\"/\"", "/", "Reconoce operador división y devuelve OP_DIVISION."));
        l.add(new Entrada(n++, "OP_ASIGNACION", "\"=\"", "=", "Reconoce operador de asignación y devuelve OP_ASIGNACION."));

        // Operadores relacionales
        l.add(new Entrada(n++, "OP_MAYOR", "\">\"", ">", "Reconoce operador mayor que y devuelve OP_MAYOR."));
        l.add(new Entrada(n++, "OP_MENOR", "\"<\"", "<", "Reconoce operador menor que y devuelve OP_MENOR."));
        l.add(new Entrada(n++, "OP_MAYOR_IGUAL", "\">=\"", ">=", "Reconoce operador mayor o igual y devuelve OP_MAYOR_IGUAL."));
        l.add(new Entrada(n++, "OP_MENOR_IGUAL", "\"<=\"", "<=", "Reconoce operador menor o igual y devuelve OP_MENOR_IGUAL."));
        l.add(new Entrada(n++, "OP_IGUAL", "\"==\"", "==", "Reconoce operador de igualdad y devuelve OP_IGUAL."));
        l.add(new Entrada(n++, "OP_DIFERENTE", "\"!=\"", "!=", "Reconoce operador diferente y devuelve OP_DIFERENTE."));

        // Operadores lógicos
        l.add(new Entrada(n++, "OP_LOGICO_Y", "\"Y\"", "Y", "Reconoce operador lógico Y y devuelve OP_LOGICO_Y."));
        l.add(new Entrada(n++, "OP_LOGICO_O", "\"O\"", "O", "Reconoce operador lógico O y devuelve OP_LOGICO_O."));
        l.add(new Entrada(n++, "OP_LOGICO_NO", "\"NO\"", "NO", "Reconoce operador lógico NO y devuelve OP_LOGICO_NO."));

        // Delimitadores
        l.add(new Entrada(n++, "DEL_LLAVE_ABRE", "\"{\"", "{", "Reconoce llave de apertura y devuelve DEL_LLAVE_ABRE."));
        l.add(new Entrada(n++, "DEL_LLAVE_CIERRA", "\"}\"", "}", "Reconoce llave de cierre y devuelve DEL_LLAVE_CIERRA."));
        l.add(new Entrada(n++, "DEL_PARENTESIS_ABRE", "\"(\"", "(", "Reconoce paréntesis de apertura y devuelve DEL_PARENTESIS_ABRE."));
        l.add(new Entrada(n++, "DEL_PARENTESIS_CIERRA", "\")\"", ")", "Reconoce paréntesis de cierre y devuelve DEL_PARENTESIS_CIERRA."));
        l.add(new Entrada(n++, "DEL_PUNTO_COMA", "\";\"", ";", "Reconoce punto y coma y devuelve DEL_PUNTO_COMA."));
        l.add(new Entrada(n++, "DEL_DOS_PUNTOS", "\":\"", ":", "Reconoce dos puntos y devuelve DEL_DOS_PUNTOS."));
        l.add(new Entrada(n++, "DEL_COMA", "\",\"", ",", "Reconoce coma y devuelve DEL_COMA."));

        // Error léxico
        l.add(new Entrada(n++, "ERROR", "Patrones de error léxico (p. ej. . , cadena sin cerrar, símbolo no reconocido)", "@", "Registra error léxico (ERR_LEX_01..ERR_LEX_09 según regla) y devuelve ERROR; el token inválido no se agrega como token válido."));

        return Collections.unmodifiableList(l);
    }
}
