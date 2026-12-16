# Guía de explicación — Proyecto HYDRO (IDE final)

## 1. ¿Qué es HYDRO?
HYDRO es un proyecto académico de análisis de un lenguaje sencillo orientado a una red hídrica. El lenguaje permite describir elementos como zonas, tuberías, nodos, sensores, válvulas y compuertas, y definir **reglas** con una condición (`CUANDO`) y acciones (`ENTONCES`) como alertas, activación/desactivación, reportes, incidentes o asignaciones.

La aplicación final es un **IDE en Java (Swing)** que permite escribir código HYDRO, compilarlo y ver los resultados del análisis léxico, el análisis sintáctico, los errores y el AST (árbol de sintaxis abstracta).

## 2. Estructura del proyecto

```text
AnalizadorLexico_HYDRO_FINAL/
?????? build.xml
?????? manifest.mf
?????? docs/
-  ?????? GUIA_EXPLICACION_HYDRO.md
-  ?????? ARQUITECTURA.md
-  ?????? PRUEBAS.md
?????? lib/                         (dependencias locales)
-  ?????? flatlaf-3.8.jar
-  ?????? rsyntaxtextarea-4.0.2.jar
-  ?????? java-cup-11a.jar
-  ?????? jflex-full-1.9.1.jar
?????? nbproject/                   (configuración mínima de NetBeans/Ant)
-  ?????? build-impl.xml
-  ?????? genfiles.properties
-  ?????? project.properties
-  ?????? project.xml
?????? src/codigo/
   ?????? Tokens.java               (cat?logo de tokens)
   ?????? ErrorHYDRO.java           (modelo de error)
   ?????? Lexer.flex / Lexer.java   (lexer para análisis léxico)
   ?????? LexerCup.flex / LexerCup.java (lexer para el parser CUP)
   ?????? Sintax.cup / Sintax.java / sym.java (gram?tica/parser y símbolos)
   ?????? Principal.java            (utilidad de regeneración JFlex/CUP)
   ?????? ast/                      (clases del árbol de sintaxis abstracta)
   ?????? ide/                      (IDE: interfaz y controlador)
```

> Nota: la carpeta `build/` puede aparecer localmente por compilaciones previas; contiene salidas generadas y no forma parte del código fuente mantenido.

## 3. Clases importantes y responsabilidades

### Compilador / lenguaje
- **`Tokens.java`**: enumeraci?n (`enum`) con los tipos de token (palabras reservadas, tipos de sensor, identificadores, números, cadenas, operadores, separadores y `ERROR`).
- **`ErrorHYDRO.java`**: representa un error con código, mensaje, línea, columna y lexema.
- **`Lexer.flex` / `Lexer.java`**: reglas léxicas usadas por la IDE para el análisis léxico. `Lexer.java` es generado por JFlex a partir de `Lexer.flex`.
- **`LexerCup.flex` / `LexerCup.java`**: reglas léxicas usadas por el parser CUP (devuelven símbolos `sym`). `LexerCup.java` es generado por JFlex.
- **`Sintax.cup` / `Sintax.java` / `sym.java`**: gram?tica del lenguaje y parser generado por CUP. Construye el AST y reporta errores sintácticos.
- **`Principal.java`**: utilidad para regenerar archivos con JFlex/CUP (mantenimiento). No es la entrada principal del IDE.

### AST (`src/codigo/ast/`)
Modela el programa analizado:
- **Base**: `NodoAST` (posición), `Elemento`, `Condicion`, `Expresion`, `Accion`.
- **Programa**: `Programa` (lista de elementos).
- **Declaraciones**: `DeclZona`, `DeclTuberia`, `DeclNodo`, `DeclSensor`, `DeclValvula`, `DeclCompuerta`.
- **Reglas**: `Regla` (nombre, condición, acciones).
- **Condiciones**: `CondRel`, `CondBinaria`, `CondNo`, `OpRel`, `OpLogico`.
- **Expresiones**: `ExpId`, `ExpEntero`, `ExpReal`, `ExpBinaria`, `OpArit`.
- **Acciones**: `AccionAlerta`, `AccionReporte`, `AccionActivar`, `AccionDesactivar`, `AccionIncidente`, `AccionAsignacion`.

### IDE (`src/codigo/ide/`)
- **`VentanaPrincipalHydro.java`**: ventana principal (editor, explorador, pestañas, botones, barra de estado) y acción de compilar.
- **`ControladorCompiladorHydro.java`**: ejecuta el análisis léxico y sintáctico llamando al compilador existente y devuelve resultados estructurados para la UI (interfaz de usuario).
- **`MarcadorTokensHydro.java`**: resaltado visual de palabras HYDRO en el editor (no compila).
- **`ConstructorArbolAst.java`**: convierte el AST en un árbol visual (`JTree`).

## 4. ?C?mo funciona el analizador léxico (lexer)?
El **analizador léxico** lee el texto fuente carácter por carácter y lo agrupa en **tokens** (piezas con significado): palabras reservadas (`HYDRO`, `REGLA`), identificadores, números, cadenas, operadores, etc.

En HYDRO:
- `Lexer.flex` define patrones (expresiones regulares) y qu? token devolver.
- `Tokens.java` define los nombres de tokens.
- Si encuentra algo inválido (por ejemplo `@` o una cadena sin cerrar), genera un error léxico (`ERR_LEX_*`) con línea y columna.

## 5. JFlex y archivos `.flex`
**JFlex** es la herramienta que genera un analizador léxico en Java desde un archivo `.flex`.
- `Lexer.flex` — genera `Lexer.java` (usado por la IDE para listar tokens/errores).
- `LexerCup.flex` — genera `LexerCup.java` (usado por el parser CUP).

Los `.java` generados no se editan a mano: se regeneran desde su `.flex` cuando cambia la especificación léxica.

## 6. CUP, gram?tica y parser
**CUP** es la herramienta que genera un parser (analizador sintáctico) desde una gram?tica.
- `Sintax.cup` define la gram?tica de HYDRO (estructura válida: programa, declaraciones, reglas, condiciones, acciones).
- CUP genera `Sintax.java` (parser) y `sym.java` (códigos num?ricos de símbolos).

El **parser** recibe tokens (desde `LexerCup`) y verifica si el orden/estructura cumple la gram?tica. Si cumple, construye el AST; si no, produce un error sintáctico.

## 7. AST y relaciones
El **AST (árbol de sintaxis abstracta)** es una representaci?n en objetos del programa.
- `Programa` contiene una lista de `Elemento`.
- Un `Elemento` puede ser una declaración (`Decl*`) o una `Regla`.
- Una `Regla` tiene `nombre`, una `Condicion` y una lista de `Accion`.
- Las condiciones pueden ser relacionales (`Expresion operador Expresion`), lógicas (`Y/O`) o negaci?n (`NO`).
- Las expresiones pueden ser identificadores, números o operaciones aritméticas.

Esta estructura la crea el parser (`Sintax`) y la consume la IDE para mostrar el árbol.

## 8. `ControladorCompiladorHydro`
Es el puente entre la interfaz y el compilador:
- `analizarLexico(source)`: ejecuta el lexer, recoge tokens y errores léxicos.
- `analizarSintactico(source, lexicalResult)`: ejecuta el parser CUP y devuelve AST o error sintáctico.
- Formatea mensajes para la tabla de errores y paneles.
- No duplica la gram?tica ni el lexer: reutiliza las clases existentes.

## 9. `VentanaPrincipalHydro`
Es la interfaz gr?fica principal:
- Editor de código (RSyntaxTextArea) con resaltado.
- Explorador de archivos.
- Botones/menú: Abrir, Guardar, Compilar, Limpiar salidas.
- Pestañas de salida: Léxico, Sintaxis, Errores, AST.
- Barra de estado con estado de compilación y posición del cursor.

## 10. `MarcadorTokensHydro`
Define c?mo colorear el texto HYDRO en el editor (palabras reservadas, tipos, números, cadenas, comentarios, operadores). Solo mejora la visualización; el compilador real usa `Lexer`/`LexerCup`.

## 11. `ConstructorArbolAst`
Recorre el AST y lo convierte en nodos de `JTree` para mostrarlo de forma jerárquica (programa — declaraciones/reglas — condición/acciones — expresiones).

## 12. Bot?n "Compilar" (flujo completo)
Al presionar **Compilar** (`ejecutarCompilacion()`):
1. Toma el texto actual del editor.
2. Ejecuta **análisis léxico**.
3. Muestra tokens en la pestaña **Léxico**.
4. Si hay errores léxicos:
   - Muestra errores en **Errores**.
   - No ejecuta sintaxis.
   - Invalida/limpia el AST.
   - Marca estado: compilación fallida por errores léxicos.
5. Entrega al parser el flujo de tokens válidos y ejecuta **análisis sintáctico** incluso si existen diagnósticos léxicos.
6. Muestra los diagnósticos léxicos y sintácticos recuperados en orden de fuente.
7. Si la sintaxis es correcta:
   - Toma el AST y lo muestra en **AST**.
   - Limpia errores.
   - Marca estado: compilación correcta.
8. Si hay error sintáctico:
   - Muestra el error en **Errores**.
   - Invalida el AST.
   - Marca estado: compilación fallida por error sintáctico.

## 13. Manejo de errores
- **Léxicos**: los detecta el lexer (ej. símbolo no válido, cadena sin cerrar). Se muestran con código `ERR_LEX_*`, línea/columna y lexema.
- **Sintácticos**: los detecta el parser (estructura inválida, token inesperado). Se muestran con código (ej. `SIN_01`).
- La tabla **Errores** concentra los diagnósticos; los paneles Léxico/Sintaxis muestran detalle textual.
- Si hay error léxico, se conserva como diagnóstico léxico y el parser continúa con los tokens válidos para detectar errores sintácticos independientes cuando es posible.

## 14. C?mo compilar y ejecutar en NetBeans
1. Abrir NetBeans.
2. Usar la opci?n de menú **File > Open Project** (Abrir proyecto) y seleccionar la carpeta `AnalizadorLexico_HYDRO_FINAL`.
3. Verificar que las librer?as en `lib/` están presentes.
4. Ejecutar **Clean and Build** (Limpiar y construir).
5. Ejecutar **Run** (Ejecutar). Clase principal: `codigo.ide.VentanaPrincipalHydro`.

Requisitos: JDK 24 o superior (el proyecto está configurado con `javac.source=24` y `javac.target=24` en `project.properties`) y NetBeans con soporte Ant/Java.

## 15. Ejemplos pr?cticos

### Ejemplo válido
```hydro
HYDRO {
ZONA z1;
NODO n1;
SENSOR s1 : PRESION;
VALVULA v1;
REGLA r1 {
  CUANDO s1 > 10
  ENTONCES {
    ALERTA "Presion alta";
    ACTIVAR v1;
  }
}
FIN;
}
```
Resultado esperado: léxico correcto, sintaxis correcta, AST generado.

### Ejemplo con error léxico
```hydro
HYDRO { ZONA z1; @ FIN; }
```
Resultado esperado: error léxico, sintaxis no ejecutada, AST no disponible.

### Ejemplo con error sintáctico
```hydro
HYDRO { ZONA z1 FIN; }
```
Resultado esperado: léxico correcto, error sintáctico `SIN_01`, AST no disponible.

## 16. Guion breve para exposición (3 a 5 minutos)
1. **Qué es HYDRO**: lenguaje para modelar una red hídrica y reglas.
2. **Arquitectura**: código fuente — lexer — parser — AST — IDE.
3. **Demostraci?n válida**: escribir/abrir programa, presionar Compilar, mostrar Léxico/Sintaxis/AST.
4. **Demostraci?n de error léxico**: introducir `@`, compilar y mostrar el diagnóstico léxico junto con los errores sintácticos recuperables, si existen.
5. **Demostraci?n de error sintáctico**: quitar `;`, compilar y mostrar `SIN_01` sin AST.
6. **Cierre**: el IDE reutiliza el compilador existente y separa responsabilidades (UI, controlador, compilador, AST).
