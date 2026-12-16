/*
 * Especificación léxica JFlex para el parser CUP de HYDRO.
 * Genera tokens de tipo Symbol (sym.*) usados por Sintax.java.
 * Este archivo es la fuente para generar LexerCup.java.
 */
package codigo;

import java_cup.runtime.Symbol;

%%
%public
%class LexerCup
%type java_cup.runtime.Symbol
%cup
%line
%column

// Patrones básicos
LETRA=[a-zA-Z_]
DIGITO=[0-9]
DIGITOS=[0-9]+
ESPACIO=[ \t\r\n]+

%{
    /** Último lexema reconocido por el analizador. */
    public String lexeme;
    /** Último error léxico detectado (si aplica). */
    public ErrorHYDRO errorLexico;
    /** Lista de errores léxicos detectados durante el análisis. */
    public java.util.ArrayList<ErrorHYDRO> erroresLexicos = new java.util.ArrayList<ErrorHYDRO>();

    /** Crea un símbolo válido para el parser CUP. */
    private Symbol symbol(int type) {
        lexeme = yytext();
        return new Symbol(type, yyline, yycolumn, yytext());
    }

    /** Registra un error léxico y devuelve un símbolo de error al parser. */
    private Symbol error(String codigo, String mensaje) {
        lexeme = yytext();
        errorLexico = new ErrorHYDRO(codigo, mensaje, yyline, yycolumn, yytext());
        erroresLexicos.add(errorLexico);
        return new Symbol(sym.error, yyline, yycolumn, yytext());
    }
%}

%%

// Espacios en blanco (se ignoran)
{ESPACIO} { }

\"[^\"\r\n]*\" { return symbol(sym.CADENA); }

\"[^\"\r\n]* { return error("ERR_LEX_06", "Cadena sin cerrar"); }

"'" { return error("ERR_LEX_07", "Delimitador de cadena inválido"); }

{DIGITOS}\.{DIGITO}*(\.{DIGITO}*)+ {
    return error("ERR_LEX_05", "Número con múltiples puntos decimales");
}

{DIGITOS}\.{DIGITOS} { return symbol(sym.NUM_REAL); }

// Error: número real incompleto (ej. 12.)
{DIGITOS}\. {
    String texto = yytext();
    lexeme = texto.substring(0, texto.length() - 1);
    errorLexico = new ErrorHYDRO("ERR_LEX_04", "Número real incompleto", yyline, yycolumn + lexeme.length(), ".");
    erroresLexicos.add(errorLexico);
    return new Symbol(sym.NUM_ENTERO, yyline, yycolumn, lexeme);
}

\. { return error("ERR_LEX_03", "Número real sin parte entera"); }

// Error: identificador mal formado (empieza por d?gitos)
{DIGITOS}{LETRA}({LETRA}|{DIGITO})* {
    return error("ERR_LEX_02", "Identificador mal formado");
}

{DIGITOS} { return symbol(sym.NUM_ENTERO); }

// Palabras reservadas
"HYDRO" { return symbol(sym.KW_HYDRO); }
"ZONA" { return symbol(sym.KW_ZONA); }
"TUBERIA" { return symbol(sym.KW_TUBERIA); }
"NODO" { return symbol(sym.KW_NODO); }
"SENSOR" { return symbol(sym.KW_SENSOR); }
"VALVULA" { return symbol(sym.KW_VALVULA); }
"COMPUERTA" { return symbol(sym.KW_COMPUERTA); }
"REGLA" { return symbol(sym.KW_REGLA); }
"CUANDO" { return symbol(sym.KW_CUANDO); }
"ENTONCES" { return symbol(sym.KW_ENTONCES); }
"ALERTA" { return symbol(sym.KW_ALERTA); }
"INCIDENTE" { return symbol(sym.KW_INCIDENTE); }
"ACTIVAR" { return symbol(sym.KW_ACTIVAR); }
"DESACTIVAR" { return symbol(sym.KW_DESACTIVAR); }
"REPORTE" { return symbol(sym.KW_REPORTE); }
"FIN" { return symbol(sym.KW_FIN); }

// Tipos de sensor
"PRESION" { return symbol(sym.TIPO_PRESION); }
"CAUDAL" { return symbol(sym.TIPO_CAUDAL); }
"TURBIDEZ" { return symbol(sym.TIPO_TURBIDEZ); }
"GAS" { return symbol(sym.TIPO_GAS); }
"ACUSTICO" { return symbol(sym.TIPO_ACUSTICO); }
"PIEZOELECTRICO" { return symbol(sym.TIPO_PIEZOELECTRICO); }

// Operadores lógicos
"Y" { return symbol(sym.OP_LOGICO_Y); }
"O" { return symbol(sym.OP_LOGICO_O); }
"NO" { return symbol(sym.OP_LOGICO_NO); }

// Identificadores
//{LETRA}({LETRA}|{DIGITO})* { return symbol(sym.ID); }

// Identificadores
{LETRA}({LETRA}|{DIGITO})* {
    String reservadaCercana = DetectorReservadaMalEscrita.sugerir(yytext());
    if (reservadaCercana != null) {
        return error("ERR_LEX_09",
            "Palabra reservada mal escrita: \"" + yytext() + "\". ¿Quiso decir \"" + reservadaCercana + "\"?");
    }
    return symbol(sym.ID);
}


"!=" { return symbol(sym.OP_DIFERENTE); }
"==" { return symbol(sym.OP_IGUAL); }
// Operadores relacionales
">=" { return symbol(sym.OP_MAYOR_IGUAL); }
"<=" { return symbol(sym.OP_MENOR_IGUAL); }
// Operador de asignación
"=" { return symbol(sym.OP_ASIGNACION); }
">" { return symbol(sym.OP_MAYOR); }
"<" { return symbol(sym.OP_MENOR); }
// Operadores aritm?ticos
"+" { return symbol(sym.OP_SUMA); }
"-" { return symbol(sym.OP_RESTA); }
"*" { return symbol(sym.OP_MULTIPLICACION); }
"/" { return symbol(sym.OP_DIVISION); }
"!" { return error("ERR_LEX_08", "Operador relacional incompleto"); }

// Delimitadores
"{" { return symbol(sym.DEL_LLAVE_ABRE); }
"}" { return symbol(sym.DEL_LLAVE_CIERRA); }
"(" { return symbol(sym.DEL_PARENTESIS_ABRE); }
")" { return symbol(sym.DEL_PARENTESIS_CIERRA); }
";" { return symbol(sym.DEL_PUNTO_COMA); }
":" { return symbol(sym.DEL_DOS_PUNTOS); }
"," { return symbol(sym.DEL_COMA); }

// Cualquier otro carácter no reconocido
. { return error("ERR_LEX_01", "Carácter no reconocido"); }