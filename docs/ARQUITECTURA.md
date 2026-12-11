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
          - Pestaña Léxico
          - Pestaña Sintaxis
          - Pestaña Errores
          - Pestaña AST (ConstructorArbolAst)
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
3. Si hay errores léxicos: UI muestra errores e invalida AST (no hay parseo).
4. Si léxico OK: controlador ejecuta parser.
5. Si parser OK: UI muestra AST.
6. Si parser falla: UI muestra error sintáctico e invalida AST.

## Decisiones de diseño
- **Separaci?n de responsabilidades**: la UI no implementa reglas del lenguaje; el controlador encapsula la llamada al compilador.
- **Reutilizaci?n**: se usan lexer/parser/AST existentes para no cambiar el comportamiento del lenguaje.
- **Bloqueo léxico?sintáctico**: evita errores en cascada y respeta el flujo del compilador.
- **AST solo válido en ?xito**: se invalida ante errores para no mostrar información obsoleta.