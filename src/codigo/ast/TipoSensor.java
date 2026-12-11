package codigo.ast;

/**
 * Tipos de sensor permitidos en las declaraciones HYDRO.
 * Estos valores corresponden a los tipos reconocidos por la gram?tica del lenguaje.
 */
public enum TipoSensor {
    /** Sensor de presi?n. */
    PRESION,
    /** Sensor de caudal. */
    CAUDAL,
    /** Sensor de turbidez. */
    TURBIDEZ,
    /** Sensor de gas. */
    GAS,
    /** Sensor ac?stico. */
    ACUSTICO,
    /** Sensor piezoel?ctrico. */
    PIEZOELECTRICO
}
