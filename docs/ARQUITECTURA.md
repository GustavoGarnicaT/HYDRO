# Arquitectura del IDE HYDRO

## Vista general

```text
[Usuario]
   |
   v
VentanaPrincipalHydro (UI Swing)
   |  (botón Compilar / F5)
   v
ControladorCompiladorHydro
   |------------------------------|
   |                              |
   v                              v
Análisis léxico                Análisis sintáctico
Lexer (desde Lexer.flex)       LexerCup + Sintax (desde LexerCup.flex / Sintax.cup)
   |                              |
   v                              v
Tokens + errores léxicos       AST (Programa) + errores sintácticos
   |                              |
   +--------------+---------------+
                  v
          VentanaPrincipalHydro muestra:
          - Pestaña Tokens
          - Pestaña Símbolos
          - Pestaña Errores
          - Pestaña AST (ConstructorArbolAst)
          - Pestaña Análisis Sintáctico
```

## Componentes y responsabilidades

| Componente | Responsabilidad | Depende de |
|---|---|---|
| `VentanaPrincipalHydro` | Interfaz, acciones de usuario, presentaci?n de resultados | `ControladorCompiladorHydro`, `ConstructorArbolAst`, RSyntaxTextArea/FlatLaf |
| `ControladorCompiladorHydro` | Orquesta análisis y adapta resultados al formato de la UI | `Lexer`, `LexerCup`, `Sintax`, `ErrorHYDRO`, `Tokens`, AST |
| `MarcadorTokensHydro` | Resaltado visual en editor | RSyntaxTextArea |
| `ConstructorArbolAst` | Convierte AST a nodos JTree | Clases `codigo.ast.*` |
| `Lexer` / `Tokens` | Tokenizaci?n para reporte léxico | `Lexer.flex`, `Tokens` |
| `LexerCup` / `sym` | Tokenizaci?n para parser CUP | `LexerCup.flex`, `sym` |
| `Sintax` / AST | Validaci?n sintáctica y construcción del árbol | `Sintax.cup`, `codigo.ast.*` |

## Secuencia de "Compilar"
1. UI obtiene el texto del editor.
2. Controlador ejecuta léxico.
3. El controlador conserva los errores léxicos y entrega al parser los tokens válidos no dañados.
4. El parser recupera errores sintácticos independientes cuando es posible.
5. Si no hay diagnósticos: UI muestra AST.
6. Si existe cualquier diagnóstico: UI invalida AST y símbolos.

## Decisiones de diseño

- **Recuperación CUP**: `Sintax.cup` incluye producciones `error` delimitadas por `;`, por el cierre del bloque `ENTONCES` y por `FIN`. La generación actual tiene ocho conflictos de recuperación esperados, resueltos por CUP desplazando `error`; debe regenerarse con `java_cup.Main -expect 8 -parser Sintax -symbols sym -destdir src/codigo src/codigo/Sintax.cup`, nunca editando `Sintax.java` o `sym.java` manualmente.
- **Separaci?n de responsabilidades**: la UI no implementa reglas del lenguaje; el controlador encapsula la llamada al compilador.
- **Reutilizaci?n**: se usan lexer/parser/AST existentes para no cambiar el comportamiento del lenguaje.
- **Recuperación léxico?sintáctica**: el controlador entrega a CUP tokens válidos y omite únicamente el segmento delimitado que contiene un error léxico, evitando cascadas sin ocultar sentencias posteriores.
- **AST solo válido en ?xito**: se invalida ante errores para no mostrar información obsoleta.
