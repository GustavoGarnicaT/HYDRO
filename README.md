# HYDRO

Compilador e IDE académicos para un lenguaje de dominio orientado a redes hidráulicas urbanas subterráneas.

[Repositorio en GitHub](https://github.com/GustavoGarnicaT/HYDRO)

## Contenido

- [Contexto académico](#contexto-académico)
- [Descripción general](#descripción-general)
- [Lenguaje HYDRO](#lenguaje-hydro)
- [Análisis y flujo del compilador](#análisis-y-flujo-del-compilador)
- [Diagnósticos y recuperación](#diagnósticos-y-recuperación)
- [Interfaz gráfica](#interfaz-gráfica)
- [Tecnologías y dependencias](#tecnologías-y-dependencias)
- [Requisitos e instalación](#requisitos-e-instalación)
- [Compilación y ejecución](#compilación-y-ejecución)
- [Estructura del proyecto](#estructura-del-proyecto)
- [Pruebas disponibles](#pruebas-disponibles)
- [Rutas importantes](#rutas-importantes)
- [Propósito académico](#propósito-académico)

## Contexto académico

HYDRO es un proyecto académico del **Instituto Tecnológico de Tepic**, de la carrera de **Ingeniería en Sistemas Computacionales**, para la asignatura **Lenguajes y Autómatas**. El repositorio reúne la especificación del lenguaje, sus analizadores y una interfaz para observar el proceso de compilación.

## Descripción general

HYDRO es un lenguaje de dominio específico para describir componentes de una red hidráulica urbana subterránea y reglas condicionales asociadas. El proyecto implementa una cadena de análisis léxico, sintáctico y semántico, junto con la construcción y visualización del árbol de sintaxis abstracta (AST) y de un árbol de derivación obtenido del parser.

El lenguaje contempla:

- **Zonas, tuberías y nodos**, como declaraciones de componentes de la red.
- **Sensores**, declarados con un tipo: `PRESION`, `CAUDAL`, `TURBIDEZ`, `GAS`, `ACUSTICO` o `PIEZOELECTRICO`.
- **Válvulas y compuertas**, componentes que pueden aparecer en acciones de control.
- **Reglas**, que relacionan una condición `CUANDO` con acciones dentro de `ENTONCES`.
- **Alertas, incidentes y reportes**, además de acciones `ACTIVAR`, `DESACTIVAR` y asignaciones.

El alcance comprobado en el código llega al análisis del programa y a la presentación de sus resultados en la IDE; este README no atribuye al proyecto simulación hidráulica ni generación de código ejecutable.

## Lenguaje HYDRO

Un programa se delimita con `HYDRO { ... FIN; }`. Las declaraciones usan punto y coma; una regla tiene una condición y un bloque de acciones. Por ejemplo:

```hydro
HYDRO {
    ZONA zona_centro;
    TUBERIA tuberia_principal;
    NODO nodo_1;
    SENSOR presion_1 : PRESION;
    VALVULA valvula_1;

    REGLA control_presion {
        CUANDO presion_1 > 10
        ENTONCES {
            ALERTA "Presion fuera de rango";
            ACTIVAR valvula_1;
            INCIDENTE nodo_1;
            REPORTE "Revisar el sector";
        }
    }

    FIN;
}
```

La gramática admite condiciones relacionales y lógicas (`Y`, `O`, `NO`), expresiones numéricas con suma, resta, multiplicación y división, y acciones de alerta, incidente, reporte, activación, desactivación y asignación. Las palabras reservadas se reconocen en mayúsculas, tal como están definidas en el lexer.

## Análisis y flujo del compilador

Al compilar, la aplicación sigue este flujo:

1. `ControladorCompiladorHydro` ejecuta `Lexer` para obtener los lexemas válidos y los errores léxicos.
2. `ScannerTokensHydro` adapta los tokens válidos al scanner de CUP. Cuando existe un error léxico, excluye del parser el segmento dañado de la sentencia y conserva su diagnóstico original.
3. `ParserDerivacionHydro` usa el parser CUP y registra sus reducciones reales. El parser construye objetos del AST conforme a las acciones de la gramática y captura, por separado, la derivación.
4. Si el análisis léxico y sintáctico termina sin diagnósticos, la interfaz muestra el AST y ejecuta el análisis semántico.
5. Si hay diagnósticos, se muestran con su tipo, código, posición y lexema; el AST se invalida para no presentar un resultado anterior como vigente.

`src/codigo/ast/` contiene los nodos del AST: programa, declaraciones, reglas, condiciones, expresiones y acciones. `ConstructorGrafoAst` y `PanelGrafoAst` transforman ese AST para su visualización. La derivación es una vista diferente, capturada por `ParserDerivacionHydro` y presentada mediante `PanelDerivacion`.

El análisis semántico de `AnalizadorSemantico` crea una tabla de símbolos, detecta declaraciones duplicadas y revisa referencias, categorías de componentes y usos numéricos. Se ejecuta únicamente cuando existe un AST resultado de un análisis léxico y sintáctico exitoso.

### Fuentes del analizador

- [`Lexer.flex`](src/codigo/Lexer.flex) define el analizador léxico usado para recopilar tokens y diagnósticos; su fuente generada está en [`Lexer.java`](src/codigo/Lexer.java).
- [`Sintax.cup`](src/codigo/Sintax.cup) define la gramática y las acciones que producen el AST; las clases generadas están en [`Sintax.java`](src/codigo/Sintax.java) y [`sym.java`](src/codigo/sym.java).
- [`LexerCup.flex`](src/codigo/LexerCup.flex) y [`LexerCup.java`](src/codigo/LexerCup.java) son la especificación y el lexer CUP generados. En el flujo de la IDE, CUP recibe los tokens del lexer principal a través de `ScannerTokensHydro`.
- [`Principal.java`](src/codigo/Principal.java) es una utilidad de mantenimiento para generación CUP y del lexer CUP; no es el punto de entrada de la IDE y no regenera `Lexer.java`.

Los archivos generados se conservan en el repositorio. La regeneración no forma parte de los pasos de instalación ni de ejecución de esta guía.

## Diagnósticos y recuperación

Los diagnósticos léxicos usan códigos `ERR_LEX_01` a `ERR_LEX_09`, que cubren caracteres no reconocidos, identificadores mal formados, literales numéricos incompletos o inválidos, cadenas sin cerrar, delimitadores de cadena incorrectos, operadores relacionales incompletos y palabras reservadas mal escritas. El parser reporta errores sintácticos con `SIN_01`. El análisis semántico implementa:

- `SEM_01`: identificador duplicado en el ámbito global.
- `SEM_02`: identificador usado sin declaración.
- `SEM_03`: uso incompatible con la categoría del componente o con una expresión numérica.

La recuperación sintáctica está acotada a las formas de error definidas en la gramática: por ejemplo, sincronización en punto y coma para declaraciones o acciones y recuperación en ciertos cierres de bloque. La aplicación puede continuar el análisis sintáctico con tokens válidos después de un error léxico, pero no garantiza recuperación para cualquier entrada mal formada. Cuando hay errores, el AST no se presenta como válido.

## Interfaz gráfica

La aplicación inicia en `codigo.ide.VentanaPrincipalHydro`, una interfaz Swing con editor HYDRO, numeración de líneas, resaltado de tokens, coincidencia de llaves, sangría automática y posición del cursor. Incluye acciones para abrir, guardar, compilar y limpiar las salidas; también permite compilar con `F5`.

Las pestañas de resultados son:

| Pestaña | Contenido |
|---|---|
| **Tokens** | Catálogo de tokens declarados por el lenguaje. |
| **Símbolos** | Lexemas reconocidos en el texto fuente; no es la tabla semántica. |
| **Errores** | Diagnósticos léxicos, sintácticos o semánticos, con código y ubicación. |
| **AST** | Grafo visual del AST válido más reciente. |
| **Derivación** | Árbol de derivación capturado del parser CUP, independiente del AST. |
| **Análisis Sintáctico** | Mensaje textual del análisis sintáctico. |

Al modificar el texto, los resultados previos se invalidan. Si el análisis sintáctico tiene éxito, se ejecuta también el análisis semántico y sus diagnósticos se presentan en **Errores**.

## Tecnologías y dependencias

La configuración del proyecto y los archivos JAR presentes en el repositorio confirman:

| Tecnología | Uso / versión configurada | Archivo |
|---|---|---|
| Java | JDK 24; `javac.source` y `javac.target` están en `24` | — |
| Apache NetBeans | Proyecto Java con Ant | [`nbproject/`](nbproject/) |
| Apache Ant | Automatización de compilación del proyecto NetBeans | [`build.xml`](build.xml) |
| JFlex 1.9.1 | Generación de analizadores léxicos | [`lib/jflex-full-1.9.1.jar`](lib/jflex-full-1.9.1.jar) |
| CUP 11a | Generación y ejecución del parser | [`lib/java-cup-11a.jar`](lib/java-cup-11a.jar) |
| FlatLaf 3.8 | Apariencia de la interfaz Swing | [`lib/flatlaf-3.8.jar`](lib/flatlaf-3.8.jar) |
| RSyntaxTextArea 4.0.2 | Editor de código con resaltado | [`lib/rsyntaxtextarea-4.0.2.jar`](lib/rsyntaxtextarea-4.0.2.jar) |

Los cuatro JAR listados están incluidos en `lib/` y aparecen en el classpath de `nbproject/project.properties`. `Librerias/` contiene además copias y recursos de JFlex/CUP; la configuración de compilación de la aplicación referencia los JAR de `lib/`.

## Requisitos e instalación

- **JDK 24** instalado y disponible para NetBeans y Ant.
- **Apache NetBeans** con soporte para proyectos Java y Ant.
- Git para clonar el repositorio.

Clona el repositorio y cambia al directorio del proyecto:

```powershell
git clone https://github.com/GustavoGarnicaT/HYDRO.git
cd HYDRO
```

En NetBeans, selecciona **File > Open Project** y abre la carpeta `HYDRO` que acabas de clonar. Comprueba que NetBeans reconoce el proyecto Ant y que están presentes las dependencias de `lib/`.

## Compilación y ejecución

1. En NetBeans, selecciona el proyecto **AnalizadorLexico_HYDRO_FINAL**.
2. Ejecuta **Clean and Build** (Limpiar y construir).
3. Cuando la compilación termine correctamente, el resultado esperado de Ant es `BUILD SUCCESSFUL`. Es el mensaje esperado, no un resultado de compilación ejecutada para preparar este README.
4. Ejecuta el proyecto con **Run Project** (Ejecutar proyecto). La clase principal configurada es `codigo.ide.VentanaPrincipalHydro`.

El JAR de distribución configurado es `dist/AnalizadorLexico_HYDRO_FINAL.jar`. NetBeans/Ant genera los artefactos de compilación en `build/` y la distribución en `dist/` al construir el proyecto.

## Estructura del proyecto

Árbol de los directorios y archivos relevantes existentes:

```text
HYDRO/
├── build.xml
├── manifest.mf
├── docs/
│   ├── ARQUITECTURA.md
│   ├── GUIA_EXPLICACION_HYDRO.md
│   └── PRUEBAS.md
├── lib/
│   ├── flatlaf-3.8.jar
│   ├── java-cup-11a.jar
│   ├── jflex-full-1.9.1.jar
│   └── rsyntaxtextarea-4.0.2.jar
├── Librerias/
│   ├── java-cup-11a.jar
│   ├── java_cup.jar
│   └── jflex-1.9.1/
├── nbproject/
│   ├── build-impl.xml
│   ├── genfiles.properties
│   ├── project.properties
│   └── project.xml
├── src/
│   └── codigo/
│       ├── Lexer.flex / Lexer.java
│       ├── LexerCup.flex / LexerCup.java
│       ├── Sintax.cup / Sintax.java / sym.java
│       ├── Principal.java
│       ├── Tokens.java / ErrorHYDRO.java
│       ├── ast/
│       ├── ide/
│       │   ├── astgrafo/
│       │   └── derivacion/
│       └── semantica/
└── test/
    └── codigo/ide/
        ├── PruebaDerivacionHydro.java
        ├── PruebaGrafoAstHydro.java
        ├── PruebaInterfazHydro.java
        ├── PruebaMejorasDiagnosticoHydro.java
        ├── PruebaResaltadoHydro.java
        ├── PruebaSemanticaHydro.java
        └── PruebasHydro.java
```

## Pruebas disponibles

Las clases de `test/codigo/ide/` son comprobaciones ejecutables con métodos `main` y verificaciones propias. Sus fuentes documentan estos alcances; la lista no implica que se hayan ejecutado durante la preparación de este README.

| Clase | Qué comprueba |
|---|---|
| [`PruebasHydro`](test/codigo/ide/PruebasHydro.java) | Flujo del controlador: programa válido, errores léxicos y sintácticos, declaraciones, compilaciones repetidas, sugerencias de reservadas y recuperación. |
| [`PruebaSemanticaHydro`](test/codigo/ide/PruebaSemanticaHydro.java) | Tabla de símbolos y reglas semánticas para duplicados, referencias, categorías, asignaciones y expresiones numéricas. |
| [`PruebaMejorasDiagnosticoHydro`](test/codigo/ide/PruebaMejorasDiagnosticoHydro.java) | Diagnósticos de punto y coma faltante, conservación de `SIN_01` y sugerencias ante palabras reservadas mal escritas. |
| [`PruebaDerivacionHydro`](test/codigo/ide/PruebaDerivacionHydro.java) | Catálogo de producciones, captura de derivaciones completas y parciales, errores recuperables e irrecuperables y separación entre AST y derivación. |
| [`PruebaGrafoAstHydro`](test/codigo/ide/PruebaGrafoAstHydro.java) | Construcción del grafo AST, declaraciones y acciones, selección de nodos, disposición y operaciones de vista. |
| [`PruebaResaltadoHydro`](test/codigo/ide/PruebaResaltadoHydro.java) | Clasificación visual de palabras, tipos, operadores, separadores, literales y entradas con errores léxicos. |
| [`PruebaInterfazHydro`](test/codigo/ide/PruebaInterfazHydro.java) | Integración de ventana, pestañas, tablas, diagnósticos y actualización/limpieza de resultados; se omite si el entorno es headless. |

## Rutas importantes

| Ruta | Responsabilidad |
|---|---|
| [`src/codigo/Lexer.flex`](src/codigo/Lexer.flex), [`Lexer.java`](src/codigo/Lexer.java) | Especificación y analizador léxico para los tokens y diagnósticos. |
| [`src/codigo/Sintax.cup`](src/codigo/Sintax.cup), [`Sintax.java`](src/codigo/Sintax.java), [`sym.java`](src/codigo/sym.java) | Gramática CUP, parser generado y símbolos terminales. |
| [`src/codigo/ast/`](src/codigo/ast/) | Tipos que representan el AST del programa HYDRO. |
| [`src/codigo/semantica/AnalizadorSemantico.java`](src/codigo/semantica/AnalizadorSemantico.java) | Comprobaciones semánticas y producción de diagnósticos. |
| [`src/codigo/ide/ControladorCompiladorHydro.java`](src/codigo/ide/ControladorCompiladorHydro.java) | Coordinación de análisis léxico, sintáctico y semántico. |
| [`src/codigo/ide/VentanaPrincipalHydro.java`](src/codigo/ide/VentanaPrincipalHydro.java) | Ventana Swing, editor y pestañas de resultados. |
| [`src/codigo/ide/astgrafo/`](src/codigo/ide/astgrafo/) | Construcción, representación y panel de visualización del AST. |
| [`src/codigo/ide/derivacion/`](src/codigo/ide/derivacion/) | Captura y visualización del árbol de derivación de CUP. |
| [`docs/ARQUITECTURA.md`](docs/ARQUITECTURA.md), [`docs/GUIA_EXPLICACION_HYDRO.md`](docs/GUIA_EXPLICACION_HYDRO.md), [`docs/PRUEBAS.md`](docs/PRUEBAS.md) | Documentación complementaria del diseño, explicación y comprobaciones del proyecto. |

## Propósito académico

HYDRO integra conceptos de construcción de compiladores —tokens, gramática, análisis sintáctico, AST, tabla de símbolos, semántica y recuperación de errores— en un dominio reconocible: las redes hidráulicas urbanas subterráneas. La IDE permite observar esas etapas y sus diagnósticos, con el fin de apoyar el aprendizaje práctico de Lenguajes y Autómatas en Ingeniería en Sistemas Computacionales.
