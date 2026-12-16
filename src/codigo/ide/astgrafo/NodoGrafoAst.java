package codigo.ide.astgrafo;

import java.awt.geom.Point2D;
import java.awt.geom.Rectangle2D;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Representa un nodo visual del grafo interactivo construido a partir del AST real de HYDRO.
 * Conserva únicamente información real del AST sin inventar atributos.
 */
public class NodoGrafoAst {

    public enum Categoria {
        ESTRUCTURAL("Estructural"),
        DECLARACION("Declaración"),
        REGLA_CONDICION("Regla / Condición"),
        ACCION("Acción");

        private final String etiqueta;

        Categoria(String etiqueta) {
            this.etiqueta = etiqueta;
        }

        public String getEtiqueta() {
            return etiqueta;
        }
    }

    private final int id;
    private final Categoria categoria;
    private final String tipoNodo;
    private final String titulo;
    private final String subtitulo;
    private final String lexema;
    private final String tipoDato;
    private final int linea;   // base 0 interna (-1 si no aplica)
    private final int columna; // base 0 interna (-1 si no aplica)
    private final NodoGrafoAst padre;
    private final List<NodoGrafoAst> hijos = new ArrayList<NodoGrafoAst>();

    private boolean colapsado;
    private double x;
    private double y;
    private double width = 168;
    private double height = 58;

    public NodoGrafoAst(int id,
                        Categoria categoria,
                        String tipoNodo,
                        String titulo,
                        String subtitulo,
                        String lexema,
                        String tipoDato,
                        int linea,
                        int columna,
                        NodoGrafoAst padre) {
        this.id = id;
        this.categoria = categoria;
        this.tipoNodo = tipoNodo;
        this.titulo = titulo == null ? "" : titulo;
        this.subtitulo = subtitulo;
        this.lexema = lexema;
        this.tipoDato = tipoDato;
        this.linea = linea;
        this.columna = columna;
        this.padre = padre;
    }

    public void agregarHijo(NodoGrafoAst hijo) {
        if (hijo != null) {
            hijos.add(hijo);
        }
    }

    public int getId() { return id; }
    public Categoria getCategoria() { return categoria; }
    public String getTipoNodo() { return tipoNodo; }
    public String getTitulo() { return titulo; }
    public String getSubtitulo() { return subtitulo; }
    public String getLexema() { return lexema; }
    public String getTipoDato() { return tipoDato; }
    public int getLinea() { return linea; }
    public int getColumna() { return columna; }
    public NodoGrafoAst getPadre() { return padre; }
    public List<NodoGrafoAst> getHijos() { return Collections.unmodifiableList(hijos); }

    public boolean tieneHijos() { return !hijos.isEmpty(); }
    public boolean isColapsado() { return colapsado; }
    public void setColapsado(boolean colapsado) { this.colapsado = colapsado; }

    public boolean tienePosicion() { return linea >= 0 && columna >= 0; }
    public int getLinea1() { return linea + 1; }
    public int getColumna1() { return columna + 1; }

    public double getX() { return x; }
    public double getY() { return y; }
    public double getWidth() { return width; }
    public double getHeight() { return height; }

    public void setPosicion(double x, double y) {
        this.x = x;
        this.y = y;
    }

    public void setDimension(double width, double height) {
        this.width = width;
        this.height = height;
    }

    public boolean contiene(double wx, double wy) {
        return wx >= x && wx <= x + width && wy >= y && wy <= y + height;
    }

    /** Puerto superior donde entra la conexión desde el nodo padre. */
    public Point2D.Double getPuertoEntrada() {
        return new Point2D.Double(x + width / 2.0, y);
    }

    /** Puerto inferior desde donde salen las conexiones hacia los nodos hijos. */
    public Point2D.Double getPuertoSalida() {
        return new Point2D.Double(x + width / 2.0, y + height);
    }

    /** Área clicable del botón de expandir/colapsar en la esquina inferior derecha. */
    public Rectangle2D.Double getToggleBounds() {
        double bw = 24.0;
        double bh = 16.0;
        return new Rectangle2D.Double(x + width - bw - 8.0, y + height - bh - 5.0, bw, bh);
    }

    public int contarDescendientes() {
        int total = 0;
        for (NodoGrafoAst h : hijos) {
            total += 1 + h.contarDescendientes();
        }
        return total;
    }

    public String getEtiquetaResumen() {
        if (subtitulo != null && !subtitulo.isEmpty()) {
            return titulo + " (" + subtitulo + ")";
        }
        return titulo;
    }
}
