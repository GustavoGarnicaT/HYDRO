package codigo.ide;

import codigo.ast.Elemento;
import codigo.ast.Programa;
import codigo.ide.astgrafo.ConstructorGrafoAst;
import codigo.ide.astgrafo.GrafoAst;
import codigo.ide.astgrafo.LienzoGrafoAst;
import codigo.ide.astgrafo.NodoGrafoAst;
import codigo.ide.astgrafo.PanelGrafoAst;
import java.awt.GraphicsEnvironment;
import java.awt.event.MouseEvent;
import java.awt.event.MouseWheelEvent;
import java.awt.geom.Point2D;
import java.awt.image.BufferedImage;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.List;
import javax.swing.JTabbedPane;
import javax.swing.SwingUtilities;

/**
 * Pruebas unitarias y de integración para la visualización interactiva en grafo del AST de HYDRO.
 */
public class PruebaGrafoAstHydro {

    private static final List<String> fallos = new ArrayList<String>();
    private static int comprobaciones = 0;

    public static void main(String[] args) {
        try {
            probarProgramaMultiplesDeclaraciones();
            probarSensoresYReglas();
            probarMultiplesAcciones();
            probarAstGrandeSinSolapamientos();
            probarAstVacioEInvalido();
            probarArrastreNodosYConexiones();
            probarZoomPaneoCentradoLayoutYColapso();
            probarSeleccionYDetalleReal();
            probarRecompilacionYVentanaPrincipal();
        } catch (Throwable t) {
            fallos.add("Excepción no controlada: " + t.getClass().getName() + ": " + t.getMessage());
            t.printStackTrace(System.out);
        }

        System.out.println();
        System.out.println("==============================================");
        System.out.println("  PRUEBAS DE GRAFO INTERACTIVO AST HYDRO");
        System.out.println("==============================================");
        System.out.println("Comprobaciones: " + comprobaciones);
        System.out.println("Fallos: " + fallos.size());
        if (fallos.isEmpty()) {
            System.out.println("RESULTADO: OK");
        } else {
            System.out.println("RESULTADO: FALLOS");
            for (String fallo : fallos) {
                System.out.println(" - " + fallo);
            }
        }
        System.out.println("==============================================");
        if (!fallos.isEmpty()) {
            System.exit(1);
        }
    }

    // 1) Programa válido con múltiples declaraciones
    private static void probarProgramaMultiplesDeclaraciones() {
        String fuente = "HYDRO {\n"
                + "    ZONA z_norte;\n"
                + "    TUBERIA tub_1;\n"
                + "    NODO nodo_a;\n"
                + "    VALVULA val_1;\n"
                + "    COMPUERTA comp_1;\n"
                + "    FIN;\n"
                + "}\n";
        Programa ast = compilarAst(fuente);
        GrafoAst grafo = new ConstructorGrafoAst().construir(ast);
        afirmar("DECLS", grafo.estaDisponible(), "el grafo debe estar disponible");
        afirmar("DECLS", "Programa HYDRO".equals(grafo.getRaiz().getTitulo()), "la raíz debe ser Programa HYDRO");
        afirmar("DECLS", grafo.getRaiz().getCategoria() == NodoGrafoAst.Categoria.ESTRUCTURAL,
                "la raíz debe ser categoría ESTRUCTURAL");

        int verdes = 0;
        for (NodoGrafoAst n : grafo.getTodosNodos()) {
            if (n.getCategoria() == NodoGrafoAst.Categoria.DECLARACION) {
                verdes++;
                afirmar("DECLS", n.tienePosicion(), "toda declaración debe conservar línea/columna");
                afirmar("DECLS", n.getLexema() != null && !n.getLexema().isEmpty(), "toda declaración debe conservar nombre/lexema");
            }
        }
        afirmar("DECLS", verdes == 5, "deben existir 5 nodos de declaración");
        afirmarSinSolapamientos("DECLS", grafo);
    }

    // 2) Programa con sensores y reglas
    private static void probarSensoresYReglas() {
        String fuente = "HYDRO {\n"
                + "    SENSOR s1 : PRESION;\n"
                + "    SENSOR s2 : CAUDAL;\n"
                + "    REGLA r1 {\n"
                + "        CUANDO s1 > 50 Y NO (s2 <= 10)\n"
                + "        ENTONCES { ALERTA \"alta\"; }\n"
                + "    }\n"
                + "    FIN;\n"
                + "}\n";
        GrafoAst grafo = new ConstructorGrafoAst().construir(compilarAst(fuente));
        afirmar("SENS-REG", grafo.estaDisponible(), "el grafo con sensores y reglas debe estar disponible");

        NodoGrafoAst sensor1 = buscarPorSubtitulo(grafo, "s1 : PRESION");
        afirmar("SENS-REG", sensor1 != null, "debe existir nodo para s1 : PRESION");
        if (sensor1 != null) {
            afirmar("SENS-REG", sensor1.getCategoria() == NodoGrafoAst.Categoria.DECLARACION, "sensor debe ser DECLARACION");
            afirmar("SENS-REG", "PRESION".equals(sensor1.getTipoDato()), "tipoDato real debe ser PRESION");
            afirmar("SENS-REG", "s1".equals(sensor1.getLexema()), "lexema real debe ser s1");
        }

        NodoGrafoAst regla = buscarPorTipoYSubtitulo(grafo, "Regla", "r1");
        afirmar("SENS-REG", regla != null, "debe existir nodo Regla r1");
        if (regla != null) {
            afirmar("SENS-REG", regla.getCategoria() == NodoGrafoAst.Categoria.REGLA_CONDICION,
                    "Regla debe ser REGLA_CONDICION (morado)");
            afirmar("SENS-REG", regla.getHijos().size() == 2, "Regla debe tener Condición y Acciones");
        }
        afirmarSinSolapamientos("SENS-REG", grafo);
    }

    // 3) Programa con múltiples acciones
    private static void probarMultiplesAcciones() {
        String fuente = "HYDRO {\n"
                + "    SENSOR s1 : TURBIDEZ;\n"
                + "    VALVULA v1;\n"
                + "    REGLA r_acc {\n"
                + "        CUANDO s1 >= 5\n"
                + "        ENTONCES {\n"
                + "            ALERTA \"turbidez\";\n"
                + "            REPORTE \"log\";\n"
                + "            ACTIVAR v1;\n"
                + "            DESACTIVAR v1;\n"
                + "            INCIDENTE v1;\n"
                + "            v1 = 10 + 2;\n"
                + "        }\n"
                + "    }\n"
                + "    FIN;\n"
                + "}\n";
        GrafoAst grafo = new ConstructorGrafoAst().construir(compilarAst(fuente));
        int acciones = 0;
        for (NodoGrafoAst n : grafo.getTodosNodos()) {
            if (n.getCategoria() == NodoGrafoAst.Categoria.ACCION) {
                acciones++;
            }
        }
        afirmar("ACC", acciones == 6, "deben existir 6 nodos de categoría ACCION (naranja)");
        NodoGrafoAst asig = buscarPorTipoYSubtitulo(grafo, "AccionAsignacion", "v1");
        afirmar("ACC", asig != null && asig.getHijos().size() == 1, "AccionAsignacion debe enlazar su expresión hija");
        afirmarSinSolapamientos("ACC", grafo);
    }

    // 4) AST grande con múltiples ramas
    private static void probarAstGrandeSinSolapamientos() {
        String fuente = "HYDRO {\n"
                + "    ZONA z1; ZONA z2; TUBERIA t1; NODO n1; VALVULA v1; COMPUERTA c1;\n"
                + "    SENSOR s1 : PRESION; SENSOR s2 : CAUDAL; SENSOR s3 : GAS;\n"
                + "    REGLA r1 {\n"
                + "        CUANDO ((s1 + 2) * 3) > (s2 - 1) Y (s3 != 0 O NO (s1 < 5))\n"
                + "        ENTONCES { ALERTA \"a1\"; ACTIVAR v1; v1 = (s1 + s2) / 2; }\n"
                + "    }\n"
                + "    REGLA r2 {\n"
                + "        CUANDO s2 == 100\n"
                + "        ENTONCES { DESACTIVAR c1; INCIDENTE t1; REPORTE \"ok\"; }\n"
                + "    }\n"
                + "    FIN;\n"
                + "}\n";
        GrafoAst grafo = new ConstructorGrafoAst().construir(compilarAst(fuente));
        afirmar("GRANDE", grafo.getTodosNodos().size() > 30, "el AST grande debe tener más de 30 nodos");
        afirmar("GRANDE", grafo.getConexionesVisibles().size() == grafo.getNodosVisibles().size() - 1,
                "el árbol debe tener N-1 conexiones dirigidas");
        afirmarSinSolapamientos("GRANDE", grafo);
    }

    // 5) AST vacío o inválido
    private static void probarAstVacioEInvalido() {
        GrafoAst nulo = new ConstructorGrafoAst().construir(null);
        afirmar("VACIO", !nulo.estaDisponible(), "AST nulo no debe marcarse disponible");
        afirmar("VACIO", nulo.getMotivoNoDisponible().contains("AST no disponible"), "debe explicar motivo");

        Programa vacio = new Programa(new ArrayList<Elemento>(), 0, 0);
        GrafoAst grafoVacio = new ConstructorGrafoAst().construir(vacio);
        afirmar("VACIO", grafoVacio.estaDisponible(), "Programa sin elementos es un AST válido vacío");
        afirmar("VACIO", grafoVacio.getTodosNodos().size() == 2, "debe contener raíz y nodo '(sin elementos)'");

        ControladorCompiladorHydro ctrl = new ControladorCompiladorHydro();
        ControladorCompiladorHydro.ResultadoLexico lex = ctrl.analizarLexico("HYDRO { ZONA z1 FIN; }");
        ControladorCompiladorHydro.ResultadoSintactico syn = ctrl.analizarSintactico("HYDRO { ZONA z1 FIN; }", lex);
        afirmar("VACIO", !syn.isSuccess() && syn.getAst() == null, "error sintáctico no genera AST");

        PanelGrafoAst panel = new PanelGrafoAst();
        panel.mostrarNoDisponible("compilación inválida");
        afirmar("VACIO", !panel.getLienzo().getGrafo().estaDisponible(), "el panel debe mostrar estado no disponible");
        afirmar("VACIO", panel.getTextoEstado().contains("AST no disponible"), "el estado debe reflejar indisponibilidad");

        // Verificar que pintar en estado vacío no lance excepciones
        panel.setSize(700, 420);
        panel.doLayout();
        BufferedImage img = new BufferedImage(700, 420, BufferedImage.TYPE_INT_ARGB);
        panel.paint(img.getGraphics());
    }

    // 6) Arrastrar nodos y preservar conexiones (sin confundir con paneo)
    private static void probarArrastreNodosYConexiones() {
        PanelGrafoAst panel = new PanelGrafoAst();
        panel.setSize(900, 520);
        panel.doLayout();
        panel.getLienzo().setSize(600, 450);
        panel.mostrarPrograma(compilarAst("HYDRO { ZONA z1; FIN; }"));

        LienzoGrafoAst lienzo = panel.getLienzo();
        GrafoAst grafo = lienzo.getGrafo();
        NodoGrafoAst zona = buscarPorSubtitulo(grafo, "z1");
        afirmar("DRAG", zona != null, "debe encontrarse el nodo z1");
        if (zona == null) return;

        double origX = zona.getX();
        double origY = zona.getY();
        double origOffX = lienzo.getOffsetX();
        double origOffY = lienzo.getOffsetY();

        Point2D.Double centroPantalla = lienzo.mundoAPantalla(
                zona.getX() + zona.getWidth() / 2.0,
                zona.getY() + zona.getHeight() / 2.0);
        int sx = (int) Math.round(centroPantalla.x);
        int sy = (int) Math.round(centroPantalla.y);

        lienzo.dispatchEvent(new MouseEvent(lienzo, MouseEvent.MOUSE_PRESSED, System.currentTimeMillis(),
                0, sx, sy, 1, false, MouseEvent.BUTTON1));
        lienzo.dispatchEvent(new MouseEvent(lienzo, MouseEvent.MOUSE_DRAGGED, System.currentTimeMillis(),
                0, sx + 60, sy + 40, 0, false, MouseEvent.BUTTON1));
        lienzo.dispatchEvent(new MouseEvent(lienzo, MouseEvent.MOUSE_RELEASED, System.currentTimeMillis(),
                0, sx + 60, sy + 40, 1, false, MouseEvent.BUTTON1));

        afirmar("DRAG", lienzo.getNodoSeleccionado() == zona, "arrastrar un nodo debe seleccionarlo");
        afirmar("DRAG", Math.abs(zona.getX() - origX) > 20.0 && Math.abs(zona.getY() - origY) > 15.0,
                "el nodo debe moverse en coordenadas del grafo");
        afirmar("DRAG", Math.abs(lienzo.getOffsetX() - origOffX) < 0.001 && Math.abs(lienzo.getOffsetY() - origOffY) < 0.001,
                "arrastrar un nodo no debe panear el fondo");

        // La conexión padre->zona debe apuntar a la nueva posición
        Point2D.Double entrada = zona.getPuertoEntrada();
        afirmar("DRAG", Math.abs(entrada.x - (zona.getX() + zona.getWidth() / 2.0)) < 0.001
                && Math.abs(entrada.y - zona.getY()) < 0.001,
                "el puerto de conexión debe actualizarse con el nodo");

        // Renderizado completo con conexiones no debe fallar
        BufferedImage img = new BufferedImage(600, 450, BufferedImage.TYPE_INT_ARGB);
        lienzo.paint(img.getGraphics());
    }

    // 7) Zoom, paneo de fondo, centrado, ajuste, restaurar layout y colapso
    private static void probarZoomPaneoCentradoLayoutYColapso() {
        PanelGrafoAst panel = new PanelGrafoAst();
        panel.setSize(900, 520);
        panel.doLayout();
        LienzoGrafoAst lienzo = panel.getLienzo();
        lienzo.setSize(620, 450);
        panel.mostrarPrograma(compilarAst("HYDRO { ZONA z1; REGLA r1 { CUANDO s1 > 1 ENTONCES { ALERTA \"a\"; } } FIN; }"));

        double zoomInicial = lienzo.getZoom();
        lienzo.dispatchEvent(new MouseWheelEvent(lienzo, MouseWheelEvent.MOUSE_WHEEL, System.currentTimeMillis(),
                0, 300, 200, 0, false, MouseWheelEvent.WHEEL_UNIT_SCROLL, 1, -1));
        afirmar("VISTA", lienzo.getZoom() > zoomInicial, "la rueda del ratón hacia arriba debe hacer zoom in");

        // Paneo arrastrando fondo vacío
        double offXAntes = lienzo.getOffsetX();
        double offYAntes = lienzo.getOffsetY();
        lienzo.dispatchEvent(new MouseEvent(lienzo, MouseEvent.MOUSE_PRESSED, System.currentTimeMillis(),
                0, 8, 8, 1, false, MouseEvent.BUTTON1));
        lienzo.dispatchEvent(new MouseEvent(lienzo, MouseEvent.MOUSE_DRAGGED, System.currentTimeMillis(),
                0, 48, 38, 0, false, MouseEvent.BUTTON1));
        lienzo.dispatchEvent(new MouseEvent(lienzo, MouseEvent.MOUSE_RELEASED, System.currentTimeMillis(),
                0, 48, 38, 1, false, MouseEvent.BUTTON1));
        afirmar("VISTA", Math.abs((lienzo.getOffsetX() - offXAntes) - 40.0) < 0.001
                && Math.abs((lienzo.getOffsetY() - offYAntes) - 30.0) < 0.001,
                "arrastrar el fondo debe desplazar el lienzo");

        // Mover un nodo y luego restaurar layout automático
        NodoGrafoAst zona = buscarPorSubtitulo(lienzo.getGrafo(), "z1");
        double layoutX = zona.getX();
        zona.setPosicion(layoutX + 500, zona.getY() + 250);
        lienzo.restaurarLayout();
        afirmar("VISTA", Math.abs(zona.getX() - layoutX) < 1.0, "restaurarLayout debe devolver el nodo a su posición jerárquica");

        // Centrar y ajustar
        lienzo.centrarGrafo();
        lienzo.ajustarAPantalla();
        afirmar("VISTA", lienzo.getZoom() >= 0.20 && lienzo.getZoom() <= 2.50, "zoom dentro de rango válido");

        // Expandir y colapsar ramas
        int visiblesExpandidos = lienzo.getGrafo().getNodosVisibles().size();
        lienzo.colapsarRamas();
        int visiblesColapsados = lienzo.getGrafo().getNodosVisibles().size();
        afirmar("VISTA", visiblesColapsados < visiblesExpandidos, "colapsarRamas debe reducir nodos visibles");
        lienzo.expandirTodo();
        afirmar("VISTA", lienzo.getGrafo().getNodosVisibles().size() == visiblesExpandidos,
                "expandirTodo debe restaurar todos los nodos visibles");
    }

    // 8) Selección y detalle real del nodo
    private static void probarSeleccionYDetalleReal() {
        PanelGrafoAst panel = new PanelGrafoAst();
        panel.setSize(900, 520);
        panel.doLayout();
        LienzoGrafoAst lienzo = panel.getLienzo();
        lienzo.setSize(620, 450);
        panel.mostrarPrograma(compilarAst("HYDRO {\n    SENSOR s_presion : PRESION;\n    FIN;\n}\n"));

        NodoGrafoAst sensor = buscarPorSubtitulo(lienzo.getGrafo(), "s_presion : PRESION");
        lienzo.seleccionarNodo(sensor);
        String detalleSensor = panel.getTextoDetalle();
        afirmar("DET", detalleSensor.contains("DeclSensor"), "detalle debe mostrar tipo real DeclSensor");
        afirmar("DET", detalleSensor.contains("s_presion"), "detalle debe mostrar nombre/lexema s_presion");
        afirmar("DET", detalleSensor.contains("PRESION"), "detalle debe mostrar tipo de sensor PRESION");
        afirmar("DET", detalleSensor.contains("Línea: 2"), "detalle debe mostrar línea real base 1");
        afirmar("DET", detalleSensor.contains("Padre: Declaraciones y reglas"), "detalle debe mostrar padre");

        // Nodo estructural sin posición en AST no debe inventar línea/columna
        NodoGrafoAst grupo = buscarPorTipoYSubtitulo(lienzo.getGrafo(), "Contenedor estructural", "1 elemento(s)");
        lienzo.seleccionarNodo(grupo);
        String detalleGrupo = panel.getTextoDetalle();
        afirmar("DET", detalleGrupo.contains("No disponible"), "nodo agrupador no debe inventar posición");
        afirmar("DET", !detalleGrupo.contains("Lexema asociado:"), "nodo agrupador sin lexema no debe inventar lexema");

        // Clic en fondo vacío limpia selección
        lienzo.dispatchEvent(new MouseEvent(lienzo, MouseEvent.MOUSE_PRESSED, System.currentTimeMillis(),
                0, 4, 4, 1, false, MouseEvent.BUTTON1));
        lienzo.dispatchEvent(new MouseEvent(lienzo, MouseEvent.MOUSE_RELEASED, System.currentTimeMillis(),
                0, 4, 4, 1, false, MouseEvent.BUTTON1));
        afirmar("DET", lienzo.getNodoSeleccionado() == null, "clic en fondo vacío debe limpiar selección");
    }

    // 9) Recompilación con distinto código fuente en VentanaPrincipalHydro
    private static void probarRecompilacionYVentanaPrincipal() throws Exception {
        if (GraphicsEnvironment.isHeadless()) {
            PanelGrafoAst panel = new PanelGrafoAst();
            panel.mostrarPrograma(compilarAst("HYDRO { ZONA z1; FIN; }"));
            afirmar("RECOMP-HEADLESS", buscarPorSubtitulo(panel.getLienzo().getGrafo(), "z1") != null, "debe mostrar z1");
            panel.mostrarNoDisponible("sin análisis");
            afirmar("RECOMP-HEADLESS", !panel.getLienzo().getGrafo().estaDisponible(), "debe invalidarse al limpiar");
            panel.mostrarPrograma(compilarAst("HYDRO { VALVULA v9; FIN; }"));
            afirmar("RECOMP-HEADLESS", buscarPorSubtitulo(panel.getLienzo().getGrafo(), "v9") != null, "debe actualizarse a v9");
            return;
        }

        final VentanaPrincipalHydro[] ref = new VentanaPrincipalHydro[1];
        SwingUtilities.invokeAndWait(() -> ref[0] = new VentanaPrincipalHydro());
        VentanaPrincipalHydro v = ref[0];
        try {
            Field fPestanas = VentanaPrincipalHydro.class.getDeclaredField("pestanasSalida");
            Field fPanelAst = VentanaPrincipalHydro.class.getDeclaredField("panelGrafoAst");
            Field fEditor = VentanaPrincipalHydro.class.getDeclaredField("editor");
            Method mCompilar = VentanaPrincipalHydro.class.getDeclaredMethod("ejecutarCompilacion");
            Method mLimpiar = VentanaPrincipalHydro.class.getDeclaredMethod("limpiarSalidas", boolean.class);
            fPestanas.setAccessible(true);
            fPanelAst.setAccessible(true);
            fEditor.setAccessible(true);
            mCompilar.setAccessible(true);
            mLimpiar.setAccessible(true);

            JTabbedPane pestanas = (JTabbedPane) fPestanas.get(v);
            PanelGrafoAst panelAst = (PanelGrafoAst) fPanelAst.get(v);
            org.fife.ui.rsyntaxtextarea.RSyntaxTextArea editor =
                    (org.fife.ui.rsyntaxtextarea.RSyntaxTextArea) fEditor.get(v);

            int idxAst = pestanas.indexOfTab("AST");
            int idxDer = pestanas.indexOfTab("Derivación");
            afirmar("RECOMP", idxAst >= 0 && pestanas.getComponentAt(idxAst) == panelAst,
                    "la pestaña AST debe contener PanelGrafoAst");
            afirmar("RECOMP", idxDer >= 0 && idxDer != idxAst, "Derivación debe seguir en pestaña independiente");

            // Compilación 1
            SwingUtilities.invokeAndWait(() -> {
                editor.setText("HYDRO { ZONA z_uno; FIN; }");
                try {
                    mCompilar.invoke(v);
                } catch (Exception ex) {
                    throw new RuntimeException(ex);
                }
            });
            afirmar("RECOMP", buscarPorSubtitulo(panelAst.getLienzo().getGrafo(), "z_uno") != null,
                    "primera compilación debe mostrar z_uno");

            // Cambio en el código invalida el grafo
            SwingUtilities.invokeAndWait(() -> editor.setText("HYDRO { VALVULA v_dos; FIN; }"));
            afirmar("RECOMP", !panelAst.getLienzo().getGrafo().estaDisponible(),
                    "editar el código fuente debe invalidar el grafo AST previo");

            // Compilación 2
            SwingUtilities.invokeAndWait(() -> {
                try {
                    mCompilar.invoke(v);
                } catch (Exception ex) {
                    throw new RuntimeException(ex);
                }
            });
            afirmar("RECOMP", buscarPorSubtitulo(panelAst.getLienzo().getGrafo(), "v_dos") != null
                    && buscarPorSubtitulo(panelAst.getLienzo().getGrafo(), "z_uno") == null,
                    "segunda compilación debe reemplazar el grafo anterior por v_dos");

            // Limpiar salidas invalida el grafo
            SwingUtilities.invokeAndWait(() -> {
                try {
                    mLimpiar.invoke(v, Boolean.FALSE);
                } catch (Exception ex) {
                    throw new RuntimeException(ex);
                }
            });
            afirmar("RECOMP", !panelAst.getLienzo().getGrafo().estaDisponible(),
                    "limpiar salidas debe invalidar el grafo AST");
        } finally {
            SwingUtilities.invokeAndWait(v::dispose);
        }
    }

    private static Programa compilarAst(String fuente) {
        ControladorCompiladorHydro ctrl = new ControladorCompiladorHydro();
        ControladorCompiladorHydro.ResultadoLexico lex = ctrl.analizarLexico(fuente);
        ControladorCompiladorHydro.ResultadoSintactico syn = ctrl.analizarSintactico(fuente, lex);
        return syn.getAst();
    }

    private static NodoGrafoAst buscarPorSubtitulo(GrafoAst g, String subtitulo) {
        if (g == null) return null;
        for (NodoGrafoAst n : g.getTodosNodos()) {
            if (subtitulo.equals(n.getSubtitulo())) return n;
        }
        return null;
    }

    private static NodoGrafoAst buscarPorTipoYSubtitulo(GrafoAst g, String tipo, String subtitulo) {
        if (g == null) return null;
        for (NodoGrafoAst n : g.getTodosNodos()) {
            if (tipo.equals(n.getTipoNodo()) && subtitulo.equals(n.getSubtitulo())) return n;
        }
        return null;
    }

    private static void afirmarSinSolapamientos(String grupo, GrafoAst grafo) {
        List<NodoGrafoAst> visibles = grafo.getNodosVisibles();
        for (int i = 0; i < visibles.size(); i++) {
            NodoGrafoAst a = visibles.get(i);
            for (int j = i + 1; j < visibles.size(); j++) {
                NodoGrafoAst b = visibles.get(j);
                boolean solapanX = a.getX() < b.getX() + b.getWidth() && a.getX() + a.getWidth() > b.getX();
                boolean solapanY = a.getY() < b.getY() + b.getHeight() && a.getY() + a.getHeight() > b.getY();
                afirmar(grupo, !(solapanX && solapanY),
                        "nodos solapados en layout automático: " + a.getEtiquetaResumen() + " vs " + b.getEtiquetaResumen());
            }
        }
    }

    private static void afirmar(String grupo, boolean condicion, String detalle) {
        comprobaciones++;
        if (!condicion) {
            fallos.add("[" + grupo + "] " + detalle);
        }
    }
}
