package codigo.ide.astgrafo;

import java.awt.Canvas;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.geom.Rectangle2D;
import java.util.ArrayList;
import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;

/**
 * Modelo del grafo interactivo del AST de HYDRO y algoritmo de diseño jerárquico automático.
 */
public class GrafoAst {

    public static final class Conexion {
        private final NodoGrafoAst origen;
        private final NodoGrafoAst destino;

        public Conexion(NodoGrafoAst origen, NodoGrafoAst destino) {
            this.origen = origen;
            this.destino = destino;
        }

        public NodoGrafoAst getOrigen() { return origen; }
        public NodoGrafoAst getDestino() { return destino; }
    }

    private static final double MIN_WIDTH = 152.0;
    private static final double MAX_WIDTH = 276.0;
    private static final double NODE_HEIGHT = 60.0;
    private static final double H_GAP = 28.0;
    private static final double V_GAP = 72.0;

    private final NodoGrafoAst raiz;
    private final List<NodoGrafoAst> todosNodos;
    private final String motivoNoDisponible;

    public GrafoAst(NodoGrafoAst raiz, List<NodoGrafoAst> todosNodos, String motivoNoDisponible) {
        this.raiz = raiz;
        this.todosNodos = todosNodos == null
                ? Collections.<NodoGrafoAst>emptyList()
                : Collections.unmodifiableList(new ArrayList<NodoGrafoAst>(todosNodos));
        this.motivoNoDisponible = motivoNoDisponible;
        if (this.raiz != null) {
            calcularDimensiones();
            calcularLayoutAutomatico();
        }
    }

    public static GrafoAst noDisponible(String motivo) {
        String msg = (motivo == null || motivo.trim().isEmpty())
                ? "AST no disponible."
                : "AST no disponible: " + motivo.trim();
        return new GrafoAst(null, Collections.<NodoGrafoAst>emptyList(), msg);
    }

    public boolean estaDisponible() {
        return raiz != null && motivoNoDisponible == null;
    }

    public NodoGrafoAst getRaiz() { return raiz; }
    public List<NodoGrafoAst> getTodosNodos() { return todosNodos; }
    public String getMotivoNoDisponible() { return motivoNoDisponible; }

    public List<NodoGrafoAst> getNodosVisibles() {
        if (raiz == null) {
            return Collections.emptyList();
        }
        List<NodoGrafoAst> visibles = new ArrayList<NodoGrafoAst>();
        recolectarVisibles(raiz, visibles);
        return visibles;
    }

    private void recolectarVisibles(NodoGrafoAst nodo, List<NodoGrafoAst> visibles) {
        visibles.add(nodo);
        if (!nodo.isColapsado()) {
            for (NodoGrafoAst hijo : nodo.getHijos()) {
                recolectarVisibles(hijo, visibles);
            }
        }
    }

    public List<Conexion> getConexionesVisibles() {
        if (raiz == null) {
            return Collections.emptyList();
        }
        List<Conexion> conexiones = new ArrayList<Conexion>();
        recolectarConexiones(raiz, conexiones);
        return conexiones;
    }

    private void recolectarConexiones(NodoGrafoAst nodo, List<Conexion> conexiones) {
        if (!nodo.isColapsado()) {
            for (NodoGrafoAst hijo : nodo.getHijos()) {
                conexiones.add(new Conexion(nodo, hijo));
                recolectarConexiones(hijo, conexiones);
            }
        }
    }

    public void expandirTodo() {
        for (NodoGrafoAst n : todosNodos) {
            n.setColapsado(false);
        }
        calcularLayoutAutomatico();
    }

    /**
     * Colapsa las ramas de declaraciones/reglas manteniendo visible la raíz y su primer nivel.
     */
    public void colapsarRamas() {
        if (raiz == null) {
            return;
        }
        raiz.setColapsado(false);
        for (NodoGrafoAst nivel1 : raiz.getHijos()) {
            nivel1.setColapsado(false);
            for (NodoGrafoAst nivel2 : nivel1.getHijos()) {
                if (nivel2.tieneHijos()) {
                    nivel2.setColapsado(true);
                }
            }
        }
        calcularLayoutAutomatico();
    }

    private void calcularDimensiones() {
        Canvas metricCanvas = new Canvas();
        FontMetrics fmTitulo = metricCanvas.getFontMetrics(new Font("Segoe UI", Font.BOLD, 12));
        FontMetrics fmSub = metricCanvas.getFontMetrics(new Font("Segoe UI", Font.PLAIN, 11));
        FontMetrics fmTipo = metricCanvas.getFontMetrics(new Font("Segoe UI", Font.BOLD, 9));

        for (NodoGrafoAst n : todosNodos) {
            int wTitulo = fmTitulo.stringWidth(n.getTitulo());
            int wSub = (n.getSubtitulo() != null && !n.getSubtitulo().isEmpty())
                    ? fmSub.stringWidth(n.getSubtitulo())
                    : 0;
            int wTipo = fmTipo.stringWidth(n.getCategoria().getEtiqueta().toUpperCase()) + 40;
            int contenido = Math.max(wTitulo, Math.max(wSub + (n.tieneHijos() ? 24 : 0), wTipo));
            double ancho = Math.max(MIN_WIDTH, Math.min(MAX_WIDTH, contenido + 34.0));
            n.setDimension(ancho, NODE_HEIGHT);
        }
    }

    /**
     * Calcula el diseño jerárquico automático por niveles evitando solapamientos.
     */
    public void calcularLayoutAutomatico() {
        if (raiz == null) {
            return;
        }
        Map<NodoGrafoAst, Double> anchosSubarbol = new IdentityHashMap<NodoGrafoAst, Double>();
        calcularAnchoSubarbol(raiz, anchosSubarbol);
        double totalWidth = anchosSubarbol.get(raiz);
        posicionarSubarbol(raiz, -totalWidth / 2.0, 0, anchosSubarbol);
    }

    private double calcularAnchoSubarbol(NodoGrafoAst nodo, Map<NodoGrafoAst, Double> anchos) {
        if (nodo.isColapsado() || !nodo.tieneHijos()) {
            anchos.put(nodo, nodo.getWidth());
            return nodo.getWidth();
        }
        double sumaHijos = 0.0;
        List<NodoGrafoAst> hijos = nodo.getHijos();
        for (int i = 0; i < hijos.size(); i++) {
            if (i > 0) {
                sumaHijos += H_GAP;
            }
            sumaHijos += calcularAnchoSubarbol(hijos.get(i), anchos);
        }
        double ancho = Math.max(nodo.getWidth(), sumaHijos);
        anchos.put(nodo, ancho);
        return ancho;
    }

    private double posicionarSubarbol(NodoGrafoAst nodo,
                                      double leftX,
                                      int nivel,
                                      Map<NodoGrafoAst, Double> anchos) {
        double anchoSubarbol = anchos.get(nodo);
        double y = nivel * (NODE_HEIGHT + V_GAP);

        if (nodo.isColapsado() || !nodo.tieneHijos()) {
            double x = leftX + (anchoSubarbol - nodo.getWidth()) / 2.0;
            nodo.setPosicion(x, y);
            return x + nodo.getWidth() / 2.0;
        }

        List<NodoGrafoAst> hijos = nodo.getHijos();
        double sumaHijos = 0.0;
        for (int i = 0; i < hijos.size(); i++) {
            if (i > 0) {
                sumaHijos += H_GAP;
            }
            sumaHijos += anchos.get(hijos.get(i));
        }

        double cursorX = leftX + (anchoSubarbol - sumaHijos) / 2.0;
        double primerCentro = 0.0;
        double ultimoCentro = 0.0;
        for (int i = 0; i < hijos.size(); i++) {
            NodoGrafoAst hijo = hijos.get(i);
            double anchoHijo = anchos.get(hijo);
            double centroHijo = posicionarSubarbol(hijo, cursorX, nivel + 1, anchos);
            if (i == 0) {
                primerCentro = centroHijo;
            }
            if (i == hijos.size() - 1) {
                ultimoCentro = centroHijo;
            }
            cursorX += anchoHijo + H_GAP;
        }

        double centroPadre = (primerCentro + ultimoCentro) / 2.0;
        nodo.setPosicion(centroPadre - nodo.getWidth() / 2.0, y);
        return centroPadre;
    }

    public Rectangle2D.Double getLimitesVisibles() {
        List<NodoGrafoAst> visibles = getNodosVisibles();
        if (visibles.isEmpty()) {
            return new Rectangle2D.Double(0, 0, 1, 1);
        }
        double minX = Double.POSITIVE_INFINITY;
        double minY = Double.POSITIVE_INFINITY;
        double maxX = Double.NEGATIVE_INFINITY;
        double maxY = Double.NEGATIVE_INFINITY;
        for (NodoGrafoAst n : visibles) {
            minX = Math.min(minX, n.getX());
            minY = Math.min(minY, n.getY());
            maxX = Math.max(maxX, n.getX() + n.getWidth());
            maxY = Math.max(maxY, n.getY() + n.getHeight());
        }
        return new Rectangle2D.Double(minX, minY, Math.max(1.0, maxX - minX), Math.max(1.0, maxY - minY));
    }
}
