package codigo.semantica;

import codigo.ErrorHYDRO;
import codigo.ast.*;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * Analizador semántico de HYDRO.
 * Recorre el AST en dos pasadas:
 * 1) registra declaraciones globales y detecta duplicados (SEM_01)
 * 2) valida referencias y categorías/tipos (SEM_02, SEM_03)
 *
 * No modifica AST ni gramática. No implementa SEM_04/SEM_05.
 */
public class AnalizadorSemantico {

    private static final String CAT_ZONA = "ZONA";
    private static final String CAT_TUBERIA = "TUBERIA";
    private static final String CAT_NODO = "NODO";
    private static final String CAT_SENSOR = "SENSOR";
    private static final String CAT_VALVULA = "VALVULA";
    private static final String CAT_COMPUERTA = "COMPUERTA";
    private static final String CAT_REGLA = "REGLA";

    private static final String TIPO_DESCONOCIDO = "DESCONOCIDO";

    private TablaSimbolos tabla;
    private List<ErrorHYDRO> errores;
    private Set<String> clavesErrores;

    public ResultadoSemantico analizar(Programa programa) {
        tabla = new TablaSimbolos();
        errores = new ArrayList<ErrorHYDRO>();
        clavesErrores = new HashSet<String>();

        if (programa == null) {
            return new ResultadoSemantico(tabla, errores);
        }

        registrarDeclaraciones(programa);
        validarReferencias(programa);
        return new ResultadoSemantico(tabla, errores);
    }

    private void registrarDeclaraciones(Programa programa) {
        List<Elemento> elementos = programa.getElementos();
        if (elementos == null) return;
        for (Elemento elemento : elementos) {
            if (elemento == null) continue;
            String nombre = null;
            String categoria = null;
            String tipo = "";

            if (elemento instanceof DeclZona) {
                nombre = ((DeclZona) elemento).getNombre();
                categoria = CAT_ZONA;
            } else if (elemento instanceof DeclTuberia) {
                nombre = ((DeclTuberia) elemento).getNombre();
                categoria = CAT_TUBERIA;
            } else if (elemento instanceof DeclNodo) {
                nombre = ((DeclNodo) elemento).getNombre();
                categoria = CAT_NODO;
            } else if (elemento instanceof DeclSensor) {
                DeclSensor d = (DeclSensor) elemento;
                nombre = d.getNombre();
                categoria = CAT_SENSOR;
                tipo = d.getTipoSensor() != null ? d.getTipoSensor().name() : "";
            } else if (elemento instanceof DeclValvula) {
                nombre = ((DeclValvula) elemento).getNombre();
                categoria = CAT_VALVULA;
            } else if (elemento instanceof DeclCompuerta) {
                nombre = ((DeclCompuerta) elemento).getNombre();
                categoria = CAT_COMPUERTA;
            } else if (elemento instanceof Regla) {
                nombre = ((Regla) elemento).getNombre();
                categoria = CAT_REGLA;
            } else {
                continue;
            }

            if (nombre == null) continue;
            Simbolo existente = tabla.resolver(nombre);
            if (existente != null) {
                Simbolo duplicado = new Simbolo(nombre, categoria, tipo, TablaSimbolos.AMBITO_GLOBAL,
                        elemento.getLinea(), elemento.getColumna(), "Duplicado", false);
                tabla.declarar(duplicado);
                reportar("SEM_01",
                        "Identificador \"" + nombre + "\" ya declarado en el ámbito global (línea "
                                + (existente.getLinea() + 1) + ", columna " + (existente.getColumna() + 1) + ").",
                        elemento.getLinea(), elemento.getColumna(), nombre);
            } else {
                Simbolo simbolo = new Simbolo(nombre, categoria, tipo, TablaSimbolos.AMBITO_GLOBAL,
                        elemento.getLinea(), elemento.getColumna(), "Válido", true);
                tabla.declarar(simbolo);
            }
        }
    }

    private void validarReferencias(Programa programa) {
        List<Elemento> elementos = programa.getElementos();
        if (elementos == null) return;
        for (Elemento elemento : elementos) {
            if (elemento instanceof Regla) {
                validarRegla((Regla) elemento);
            }
        }
    }

    private void validarRegla(Regla regla) {
        if (regla == null) return;
        validarCondicion(regla.getCondicion());
        List<Accion> acciones = regla.getAcciones();
        if (acciones == null) return;
        for (Accion accion : acciones) {
            validarAccion(accion);
        }
    }

    private void validarCondicion(Condicion condicion) {
        if (condicion == null) return;
        if (condicion instanceof CondBinaria) {
            CondBinaria c = (CondBinaria) condicion;
            validarCondicion(c.getIzquierda());
            validarCondicion(c.getDerecha());
        } else if (condicion instanceof CondNo) {
            validarCondicion(((CondNo) condicion).getCondicion());
        } else if (condicion instanceof CondRel) {
            CondRel c = (CondRel) condicion;
            validarExpresionNumerica(c.getIzquierda(), "una condición relacional");
            validarExpresionNumerica(c.getDerecha(), "una condición relacional");
        }
    }

    private void validarAccion(Accion accion) {
        if (accion == null) return;
        if (accion instanceof AccionAsignacion) {
            validarAsignacion((AccionAsignacion) accion);
        } else if (accion instanceof AccionActivar) {
            validarActivarDesactivar(((AccionActivar) accion).getNombre(), accion.getLinea(), accion.getColumna(), "ACTIVAR");
        } else if (accion instanceof AccionDesactivar) {
            validarActivarDesactivar(((AccionDesactivar) accion).getNombre(), accion.getLinea(), accion.getColumna(), "DESACTIVAR");
        } else if (accion instanceof AccionIncidente) {
            validarIncidente((AccionIncidente) accion);
        }
        // AccionAlerta y AccionReporte no tienen identificadores.
    }

    private void validarAsignacion(AccionAsignacion accion) {
        String nombre = accion.getNombre();
        Simbolo destino = resolverUso(nombre, accion.getLinea(), accion.getColumna());
        if (destino != null) {
            String cat = destino.getCategoria();
            if (!CAT_SENSOR.equals(cat) && !CAT_VALVULA.equals(cat) && !CAT_COMPUERTA.equals(cat)) {
                reportar("SEM_03",
                        "No se puede asignar a \"" + nombre + "\" de categoría " + cat
                                + "; solo se permite SENSOR, VALVULA o COMPUERTA.",
                        accion.getLinea(), accion.getColumna(), nombre);
            }
        }
        validarExpresionNumerica(accion.getExpresion(), "una asignación");
    }

    private void validarActivarDesactivar(String nombre, int linea, int columna, String operacion) {
        Simbolo simbolo = resolverUso(nombre, linea, columna);
        if (simbolo == null) return;
        String cat = simbolo.getCategoria();
        if (!CAT_VALVULA.equals(cat) && !CAT_COMPUERTA.equals(cat)) {
            reportar("SEM_03",
                    "La acción " + operacion + " solo acepta VALVULA o COMPUERTA; \"" + nombre
                            + "\" es de categoría " + cat + ".",
                    linea, columna, nombre);
        }
    }

    private void validarIncidente(AccionIncidente accion) {
        String nombre = accion.getNombre();
        Simbolo simbolo = resolverUso(nombre, accion.getLinea(), accion.getColumna());
        if (simbolo == null) return;
        String cat = simbolo.getCategoria();
        if (CAT_REGLA.equals(cat)) {
            reportar("SEM_03",
                    "La acción INCIDENTE solo acepta componentes declarados; \"" + nombre
                            + "\" es una REGLA.",
                    accion.getLinea(), accion.getColumna(), nombre);
        } else if (!esComponente(cat)) {
            reportar("SEM_03",
                    "La acción INCIDENTE solo acepta componentes declarados; \"" + nombre
                            + "\" es de categoría " + cat + ".",
                    accion.getLinea(), accion.getColumna(), nombre);
        }
    }

    private boolean esComponente(String categoria) {
        return CAT_ZONA.equals(categoria) || CAT_TUBERIA.equals(categoria) || CAT_NODO.equals(categoria)
                || CAT_SENSOR.equals(categoria) || CAT_VALVULA.equals(categoria) || CAT_COMPUERTA.equals(categoria);
    }

    /**
     * Resuelve un identificador usado. Si no existe, reporta SEM_02 y devuelve null.
     */
    private Simbolo resolverUso(String nombre, int linea, int columna) {
        if (nombre == null) return null;
        Simbolo simbolo = tabla.resolver(nombre);
        if (simbolo == null) {
            reportar("SEM_02",
                    "Identificador \"" + nombre + "\" no ha sido declarado.",
                    linea, columna, nombre);
        }
        return simbolo;
    }

    /**
     * Valida que una expresión sea numérica.
     * Devuelve "NUMERICO", "DESCONOCIDO" o "INVALIDO".
     */
    private String validarExpresionNumerica(Expresion expr, String contexto) {
        if (expr == null) return TIPO_DESCONOCIDO;
        if (expr instanceof ExpEntero || expr instanceof ExpReal) {
            return "NUMERICO";
        }
        if (expr instanceof ExpId) {
            ExpId id = (ExpId) expr;
            Simbolo simbolo = resolverUso(id.getNombre(), id.getLinea(), id.getColumna());
            if (simbolo == null) {
                return TIPO_DESCONOCIDO; // SEM_02 ya reportado; evitar cascada SEM_03
            }
            if (CAT_SENSOR.equals(simbolo.getCategoria())) {
                return "NUMERICO";
            }
            reportar("SEM_03",
                    "No se puede usar \"" + id.getNombre() + "\" de categoría " + simbolo.getCategoria()
                            + " en " + contexto + "; se esperaba SENSOR o literal numérico.",
                    id.getLinea(), id.getColumna(), id.getNombre());
            return "INVALIDO";
        }
        if (expr instanceof ExpBinaria) {
            ExpBinaria bin = (ExpBinaria) expr;
            String izq = validarExpresionNumerica(bin.getIzquierda(), contexto);
            String der = validarExpresionNumerica(bin.getDerecha(), contexto);
            if ("INVALIDO".equals(izq) || "INVALIDO".equals(der)) return "INVALIDO";
            if (TIPO_DESCONOCIDO.equals(izq) || TIPO_DESCONOCIDO.equals(der)) return TIPO_DESCONOCIDO;
            return "NUMERICO";
        }
        return TIPO_DESCONOCIDO;
    }

    private void reportar(String codigo, String mensaje, int linea, int columna, String lexema) {
        String clave = codigo + "|" + linea + "|" + columna + "|" + (lexema == null ? "" : lexema) + "|" + mensaje;
        if (!clavesErrores.add(clave)) {
            return;
        }
        errores.add(new ErrorHYDRO(codigo, mensaje, linea, columna, lexema));
    }
}
