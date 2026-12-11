package codigo;

/**
 * Enumeraci?n de los tokens reconocidos por el analizador léxico de HYDRO.
 * Cada valor representa una categoría léxica del lenguaje.
 */
public enum Tokens {
    // Palabras reservadas del lenguaje
    /** Palabra reservada HYDRO (inicio de programa). */
    KW_HYDRO,
    /** Declaración de zona. */
    KW_ZONA,
    /** Declaración de tubería. */
    KW_TUBERIA,
    /** Declaración de nodo. */
    KW_NODO,
    /** Declaración de sensor. */
    KW_SENSOR,
    /** Declaración de válvula. */
    KW_VALVULA,
    /** Declaración de compuerta. */
    KW_COMPUERTA,
    /** Declaración de regla. */
    KW_REGLA,
    /** Inicio de condición de regla (CUANDO). */
    KW_CUANDO,
    /** Inicio de bloque de acciones (ENTONCES). */
    KW_ENTONCES,
    /** Acción ALERTA. */
    KW_ALERTA,
    /** Acción/registro INCIDENTE. */
    KW_INCIDENTE,
    /** Acción ACTIVAR. */
    KW_ACTIVAR,
    /** Acción DESACTIVAR. */
    KW_DESACTIVAR,
    /** Acción REPORTE. */
    KW_REPORTE,
    /** Marcador de fin de programa (FIN). */
    KW_FIN,

    // Tipos de sensor
    /** Tipo de sensor: presi?n. */
    TIPO_PRESION,
    /** Tipo de sensor: caudal. */
    TIPO_CAUDAL,
    /** Tipo de sensor: turbidez. */
    TIPO_TURBIDEZ,
    /** Tipo de sensor: gas. */
    TIPO_GAS,
    /** Tipo de sensor: ac?stico. */
    TIPO_ACUSTICO,
    /** Tipo de sensor: piezoel?ctrico. */
    TIPO_PIEZOELECTRICO,

    // Literales e identificadores
    /** Identificador (nombre definido por el usuario). */
    ID,
    /** Literal num?rico entero. */
    NUM_ENTERO,
    /** Literal num?rico real (decimal). */
    NUM_REAL,
    /** Literal de cadena entre comillas dobles. */
    CADENA,

    // Operadores aritm?ticos y de asignación
    /** Operador suma (+). */
    OP_SUMA,
    /** Operador resta (-). */
    OP_RESTA,
    /** Operador multiplicaci?n (*). */
    OP_MULTIPLICACION,
    /** Operador divisi?n (/). */
    OP_DIVISION,
    /** Operador de asignación (=). */
    OP_ASIGNACION,

    // Operadores relacionales
    /** Operador mayor que (>). */
    OP_MAYOR,
    /** Operador menor que (<). */
    OP_MENOR,
    /** Operador mayor o igual (>=). */
    OP_MAYOR_IGUAL,
    /** Operador menor o igual (<=). */
    OP_MENOR_IGUAL,
    /** Operador igualdad (==). */
    OP_IGUAL,
    /** Operador diferente (!=). */
    OP_DIFERENTE,

    // Operadores lógicos
    /** Operador l?gico Y. */
    OP_LOGICO_Y,
    /** Operador l?gico O. */
    OP_LOGICO_O,
    /** Operador l?gico NO. */
    OP_LOGICO_NO,

    // Delimitadores
    /** Delimitador llave de apertura ({). */
    DEL_LLAVE_ABRE,
    /** Delimitador llave de cierre (}). */
    DEL_LLAVE_CIERRA,
    /** Delimitador par?ntesis de apertura ((). */
    DEL_PARENTESIS_ABRE,
    /** Delimitador par?ntesis de cierre ()). */
    DEL_PARENTESIS_CIERRA,
    /** Delimitador punto y coma (;). */
    DEL_PUNTO_COMA,
    /** Delimitador dos puntos (:). */
    DEL_DOS_PUNTOS,
    /** Delimitador coma (,). */
    DEL_COMA,

    // Error léxico
    /** Token de error léxico (símbolo o secuencia no válida). */
    ERROR
}
