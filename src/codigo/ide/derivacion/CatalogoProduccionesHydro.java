package codigo.ide.derivacion;

import codigo.Sintax;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Catálogo real de producciones CUP para HYDRO (gramática en Sintax.cup).
 * Se valida contra la tabla de producciones del parser generado.
 */
public final class CatalogoProduccionesHydro {

    public static final class Produccion {
        private final int numero;
        private final String lhs;
        private final String rhsTexto;
        private final String texto;
        private final int rhsSize;

        public Produccion(int numero, String lhs, String rhsTexto, int rhsSize) {
            this.numero = numero;
            this.lhs = lhs;
            this.rhsTexto = rhsTexto;
            this.rhsSize = rhsSize;
            this.texto = lhs + " ::= " + (rhsTexto == null || rhsTexto.isEmpty() ? "ε" : rhsTexto);
        }

        public int getNumero() { return numero; }
        public String getLhs() { return lhs; }
        public String getRhsTexto() { return rhsTexto; }
        public String getTexto() { return texto; }
        public int getRhsSize() { return rhsSize; }
    }

    private static final List<Produccion> PRODUCCIONES;

    static {
        List<Produccion> p = new ArrayList<Produccion>();
        p.add(new Produccion(0, "$START", "PROGRAMA EOF", 2));
        p.add(new Produccion(1, "PROGRAMA", "KW_HYDRO DEL_LLAVE_ABRE ELEMENTOS KW_FIN DEL_PUNTO_COMA DEL_LLAVE_CIERRA", 6));
        p.add(new Produccion(2, "PROGRAMA", "KW_HYDRO DEL_LLAVE_ABRE ELEMENTOS error KW_FIN DEL_PUNTO_COMA DEL_LLAVE_CIERRA", 7));
        p.add(new Produccion(3, "ELEMENTOS", "ELEMENTO ELEMENTOS", 2));
        p.add(new Produccion(4, "ELEMENTOS", "", 0));
        p.add(new Produccion(5, "ELEMENTOS", "error DEL_PUNTO_COMA ELEMENTOS", 3));
        p.add(new Produccion(6, "ELEMENTO", "DECLARACION", 1));
        p.add(new Produccion(7, "ELEMENTO", "REGLA_DECL", 1));
        p.add(new Produccion(8, "ELEMENTO", "ID ID DEL_PUNTO_COMA", 3));
        p.add(new Produccion(9, "ELEMENTO", "ID ID DEL_DOS_PUNTOS TIPO_SENSOR DEL_PUNTO_COMA", 5));
        p.add(new Produccion(10, "ELEMENTO", "ID ID error", 3));
        p.add(new Produccion(11, "DECLARACION", "KW_ZONA ID DEL_PUNTO_COMA", 3));
        p.add(new Produccion(12, "DECLARACION", "KW_ZONA ID error", 3));
        p.add(new Produccion(13, "DECLARACION", "KW_TUBERIA ID DEL_PUNTO_COMA", 3));
        p.add(new Produccion(14, "DECLARACION", "KW_TUBERIA ID error", 3));
        p.add(new Produccion(15, "DECLARACION", "KW_NODO ID DEL_PUNTO_COMA", 3));
        p.add(new Produccion(16, "DECLARACION", "KW_NODO ID error", 3));
        p.add(new Produccion(17, "DECLARACION", "KW_SENSOR ID DEL_DOS_PUNTOS TIPO_SENSOR DEL_PUNTO_COMA", 5));
        p.add(new Produccion(18, "DECLARACION", "KW_SENSOR ID DEL_DOS_PUNTOS TIPO_SENSOR error", 5));
        p.add(new Produccion(19, "DECLARACION", "KW_VALVULA ID DEL_PUNTO_COMA", 3));
        p.add(new Produccion(20, "DECLARACION", "KW_VALVULA ID error", 3));
        p.add(new Produccion(21, "DECLARACION", "KW_COMPUERTA ID DEL_PUNTO_COMA", 3));
        p.add(new Produccion(22, "DECLARACION", "KW_COMPUERTA ID error", 3));
        p.add(new Produccion(23, "TIPO_SENSOR", "TIPO_PRESION", 1));
        p.add(new Produccion(24, "TIPO_SENSOR", "TIPO_CAUDAL", 1));
        p.add(new Produccion(25, "TIPO_SENSOR", "TIPO_TURBIDEZ", 1));
        p.add(new Produccion(26, "TIPO_SENSOR", "TIPO_GAS", 1));
        p.add(new Produccion(27, "TIPO_SENSOR", "TIPO_ACUSTICO", 1));
        p.add(new Produccion(28, "TIPO_SENSOR", "TIPO_PIEZOELECTRICO", 1));
        p.add(new Produccion(29, "REGLA_DECL", "KW_REGLA ID DEL_LLAVE_ABRE KW_CUANDO CONDICION KW_ENTONCES DEL_LLAVE_ABRE ACCIONES DEL_LLAVE_CIERRA DEL_LLAVE_CIERRA", 10));
        p.add(new Produccion(30, "REGLA_DECL", "KW_REGLA ID DEL_LLAVE_ABRE KW_CUANDO CONDICION KW_ENTONCES DEL_LLAVE_ABRE ACCIONES error DEL_LLAVE_CIERRA DEL_LLAVE_CIERRA", 11));
        p.add(new Produccion(31, "ACCIONES", "ACCION ACCIONES", 2));
        p.add(new Produccion(32, "ACCIONES", "", 0));
        p.add(new Produccion(33, "ACCIONES", "error DEL_PUNTO_COMA ACCIONES", 3));
        p.add(new Produccion(34, "ACCION", "KW_ALERTA CADENA DEL_PUNTO_COMA", 3));
        p.add(new Produccion(35, "ACCION", "KW_ALERTA CADENA error", 3));
        p.add(new Produccion(36, "ACCION", "KW_INCIDENTE ID DEL_PUNTO_COMA", 3));
        p.add(new Produccion(37, "ACCION", "KW_INCIDENTE ID error", 3));
        p.add(new Produccion(38, "ACCION", "KW_ACTIVAR ID DEL_PUNTO_COMA", 3));
        p.add(new Produccion(39, "ACCION", "KW_ACTIVAR ID error", 3));
        p.add(new Produccion(40, "ACCION", "KW_DESACTIVAR ID DEL_PUNTO_COMA", 3));
        p.add(new Produccion(41, "ACCION", "KW_DESACTIVAR ID error", 3));
        p.add(new Produccion(42, "ACCION", "KW_REPORTE CADENA DEL_PUNTO_COMA", 3));
        p.add(new Produccion(43, "ACCION", "KW_REPORTE CADENA error", 3));
        p.add(new Produccion(44, "ACCION", "ID OP_ASIGNACION EXPRESION DEL_PUNTO_COMA", 4));
        p.add(new Produccion(45, "ACCION", "ID OP_ASIGNACION EXPRESION error", 4));
        p.add(new Produccion(46, "ACCION", "ID ID DEL_PUNTO_COMA", 3));
        p.add(new Produccion(47, "ACCION", "ID CADENA DEL_PUNTO_COMA", 3));
        p.add(new Produccion(48, "CONDICION", "CONDICION_O", 1));
        p.add(new Produccion(49, "CONDICION_O", "CONDICION_O OP_LOGICO_O CONDICION_Y", 3));
        p.add(new Produccion(50, "CONDICION_O", "CONDICION_Y", 1));
        p.add(new Produccion(51, "CONDICION_Y", "CONDICION_Y OP_LOGICO_Y CONDICION_NO", 3));
        p.add(new Produccion(52, "CONDICION_Y", "CONDICION_NO", 1));
        p.add(new Produccion(53, "CONDICION_NO", "OP_LOGICO_NO CONDICION_NO", 2));
        p.add(new Produccion(54, "CONDICION_NO", "CONDICION_REL", 1));
        p.add(new Produccion(55, "CONDICION_REL", "EXPRESION OPERADOR_RELACIONAL EXPRESION", 3));
        p.add(new Produccion(56, "CONDICION_REL", "DEL_PARENTESIS_ABRE CONDICION DEL_PARENTESIS_CIERRA", 3));
        p.add(new Produccion(57, "OPERADOR_RELACIONAL", "OP_MAYOR", 1));
        p.add(new Produccion(58, "OPERADOR_RELACIONAL", "OP_MENOR", 1));
        p.add(new Produccion(59, "OPERADOR_RELACIONAL", "OP_MAYOR_IGUAL", 1));
        p.add(new Produccion(60, "OPERADOR_RELACIONAL", "OP_MENOR_IGUAL", 1));
        p.add(new Produccion(61, "OPERADOR_RELACIONAL", "OP_IGUAL", 1));
        p.add(new Produccion(62, "OPERADOR_RELACIONAL", "OP_DIFERENTE", 1));
        p.add(new Produccion(63, "EXPRESION", "EXPRESION OP_SUMA TERMINO", 3));
        p.add(new Produccion(64, "EXPRESION", "EXPRESION OP_RESTA TERMINO", 3));
        p.add(new Produccion(65, "EXPRESION", "TERMINO", 1));
        p.add(new Produccion(66, "TERMINO", "TERMINO OP_MULTIPLICACION FACTOR", 3));
        p.add(new Produccion(67, "TERMINO", "TERMINO OP_DIVISION FACTOR", 3));
        p.add(new Produccion(68, "TERMINO", "FACTOR", 1));
        p.add(new Produccion(69, "FACTOR", "ID", 1));
        p.add(new Produccion(70, "FACTOR", "NUM_ENTERO", 1));
        p.add(new Produccion(71, "FACTOR", "NUM_REAL", 1));
        p.add(new Produccion(72, "FACTOR", "DEL_PARENTESIS_ABRE EXPRESION DEL_PARENTESIS_CIERRA", 3));
        PRODUCCIONES = Collections.unmodifiableList(p);
    }

    private CatalogoProduccionesHydro() {}

    public static List<Produccion> obtenerTodas() {
        return PRODUCCIONES;
    }

    public static int total() {
        return PRODUCCIONES.size();
    }

    public static Produccion porNumero(int numero) {
        if (numero < 0 || numero >= PRODUCCIONES.size()) return null;
        return PRODUCCIONES.get(numero);
    }

    /**
     * Valida el catálogo contra la tabla real del parser CUP generado.
     */
    public static List<String> validarContraParser(Sintax parser) {
        List<String> errores = new ArrayList<String>();
        short[][] tabla = parser.production_table();
        if (tabla == null) {
            errores.add("La tabla de producciones del parser es null.");
            return errores;
        }
        if (tabla.length != PRODUCCIONES.size()) {
            errores.add("Cantidad de producciones distinta: catálogo=" + PRODUCCIONES.size() + " parser=" + tabla.length);
        }
        int n = Math.min(tabla.length, PRODUCCIONES.size());
        for (int i = 0; i < n; i++) {
            int rhsReal = tabla[i].length > 1 ? tabla[i][1] : -1;
            int rhsCatalogo = PRODUCCIONES.get(i).getRhsSize();
            if (rhsReal != rhsCatalogo) {
                errores.add("Producción " + i + " RHS distinto: catálogo=" + rhsCatalogo + " parser=" + rhsReal);
            }
        }
        return errores;
    }
}
