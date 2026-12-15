package codigo.ide;

import codigo.ast.DeclCompuerta;
import codigo.ast.DeclNodo;
import codigo.ast.DeclSensor;
import codigo.ast.DeclTuberia;
import codigo.ast.DeclValvula;
import codigo.ast.DeclZona;
import codigo.ast.Elemento;
import codigo.ast.Programa;
import codigo.ast.Regla;
import codigo.semantica.TablaSimbolos;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Extrae la tabla de símbolos a partir del AST válido de HYDRO.
 * Solo considera declaraciones realmente presentes en el AST y conserva el
 * orden de aparición en el código fuente. No realiza validación semántica ni
 * comprobación de duplicados en la extracción básica; para la tabla semántica
 * validada se usa {@link #extraer(codigo.semantica.TablaSimbolos)}.
 */
public class ExtractorSimbolos {

    /**
     * Símbolo declarado en el programa HYDRO.
     * La línea y la columna se conservan en base 0 (convención interna del
     * compilador); la interfaz las presenta en base 1.
     */
    public static class Simbolo {
        /** Identificador declarado. */
        private final String identificador;
        /** Categoría de declaración (ZONA, TUBERIA, etc.). */
        private final String categoria;
        /** Tipo declarado cuando aplica (por ejemplo, el tipo de un SENSOR). */
        private final String tipo;
        /** Ámbito donde se declaró (GLOBAL en HYDRO). */
        private final String ambito;
        /** Estado semántico visual (Válido/Duplicado). */
        private final String estado;
        /** Línea de la declaración (base 0 interna). */
        private final int linea;
        /** Columna de la declaración (base 0 interna). */
        private final int columna;

        /**
         * Crea un símbolo declarado (compatibilidad con API previa).
         *
         * @param identificador nombre declarado
         * @param categoria categoría de la declaración
         * @param tipo tipo declarado, o cadena vacía si no aplica
         * @param linea línea de la declaración (base 0)
         * @param columna columna de la declaración (base 0)
         */
        public Simbolo(String identificador, String categoria, String tipo, int linea, int columna) {
            this(identificador, categoria, tipo, "GLOBAL", "", linea, columna);
        }

        /**
         * Crea un símbolo declarado con información semántica.
         */
        public Simbolo(String identificador, String categoria, String tipo, String ambito,
                       String estado, int linea, int columna) {
            this.identificador = identificador;
            this.categoria = categoria;
            this.tipo = tipo;
            this.ambito = ambito == null ? "GLOBAL" : ambito;
            this.estado = estado == null ? "" : estado;
            this.linea = linea;
            this.columna = columna;
        }

        /** @return identificador declarado */
        public String getIdentificador() { return identificador; }
        /** @return categoría de la declaración */
        public String getCategoria() { return categoria; }
        /** @return tipo declarado (cadena vacía si no aplica) */
        public String getTipo() { return tipo; }
        /** @return Ámbito de la declaración */
        public String getAmbito() { return ambito; }
        /** @return estado semántico visual */
        public String getEstado() { return estado; }
        /** @return línea de la declaración (base 0) */
        public int getLinea() { return linea; }
        /** @return columna de la declaración (base 0) */
        public int getColumna() { return columna; }
    }

    /**
     * Recorre los elementos del programa y construye la lista de símbolos.
     * Si no hay AST válido, devuelve una lista vacía.
     *
     * @param programa AST raíz generado por el parser
     * @return símbolos en el mismo orden en que fueron declarados
     */
    public List<Simbolo> extraer(Programa programa) {
        if (programa == null || programa.getElementos() == null) {
            return Collections.emptyList();
        }

        List<Simbolo> simbolos = new ArrayList<Simbolo>();
        for (Elemento elemento : programa.getElementos()) {
            Simbolo simbolo = convertir(elemento);
            if (simbolo != null) {
                simbolos.add(simbolo);
            }
        }
        return Collections.unmodifiableList(simbolos);
    }

    /**
     * Convierte una tabla semántica validada a la representación usada por la GUI.
     * Conserva duplicados visuales y el orden de aparición.
     */
    public List<Simbolo> extraer(TablaSimbolos tabla) {
        if (tabla == null || tabla.getSimbolos() == null) {
            return Collections.emptyList();
        }
        List<Simbolo> simbolos = new ArrayList<Simbolo>();
        for (codigo.semantica.Simbolo s : tabla.getSimbolos()) {
            if (s == null) continue;
            simbolos.add(new Simbolo(
                    s.getNombre(),
                    s.getCategoria(),
                    s.getTipo(),
                    s.getAmbito(),
                    s.getEstado(),
                    s.getLinea(),
                    s.getColumna()));
        }
        return Collections.unmodifiableList(simbolos);
    }

    /**
     * Convierte un elemento del AST en un símbolo de declaración.
     * Las reglas también forman parte de la tabla, pero no tienen tipo.
     */
    private Simbolo convertir(Elemento elemento) {
        if (elemento == null) {
            return null;
        }
        if (elemento instanceof DeclZona) {
            DeclZona d = (DeclZona) elemento;
            return new Simbolo(d.getNombre(), "ZONA", "", d.getLinea(), d.getColumna());
        }
        if (elemento instanceof DeclTuberia) {
            DeclTuberia d = (DeclTuberia) elemento;
            return new Simbolo(d.getNombre(), "TUBERIA", "", d.getLinea(), d.getColumna());
        }
        if (elemento instanceof DeclNodo) {
            DeclNodo d = (DeclNodo) elemento;
            return new Simbolo(d.getNombre(), "NODO", "", d.getLinea(), d.getColumna());
        }
        if (elemento instanceof DeclSensor) {
            DeclSensor d = (DeclSensor) elemento;
            String tipo = (d.getTipoSensor() != null) ? d.getTipoSensor().name() : "";
            return new Simbolo(d.getNombre(), "SENSOR", tipo, d.getLinea(), d.getColumna());
        }
        if (elemento instanceof DeclValvula) {
            DeclValvula d = (DeclValvula) elemento;
            return new Simbolo(d.getNombre(), "VALVULA", "", d.getLinea(), d.getColumna());
        }
        if (elemento instanceof DeclCompuerta) {
            DeclCompuerta d = (DeclCompuerta) elemento;
            return new Simbolo(d.getNombre(), "COMPUERTA", "", d.getLinea(), d.getColumna());
        }
        if (elemento instanceof Regla) {
            Regla r = (Regla) elemento;
            return new Simbolo(r.getNombre(), "REGLA", "", r.getLinea(), r.getColumna());
        }
        // Cualquier otro tipo de elemento no representa una declaración de símbolo.
        return null;
    }
}
