/*
 * Especificación léxica JFlex para el análisis léxico de HYDRO (usada por la interfaz).
 * Define patrones de tokens, espacios, literales, operadores y manejo de errores léxicos.
 * Este archivo es la fuente para generar Lexer.java (no editar Lexer.java manualmente).
 */
package codigo;

import static codigo.Tokens.*;

%%
%class Lexer
%type Tokens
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

    /** Registra un token válido y limpia el error léxico previo. */
    private Tokens token(Tokens tipo) {
        lexeme = yytext();
        errorLexico = null;
        return tipo;
    }

    /** Registra un error léxico con código, mensaje y posición. */
    private Tokens error(String codigo, String mensaje) {
        lexeme = yytext();
        errorLexico = new ErrorHYDRO(codigo, mensaje, yyline, yycolumn, yytext());
        return ERROR;
    }
%}

%%

// Espacios en blanco (se ignoran)
{ESPACIO} { }

\"[^\"\r\n]*\" { return token(CADENA); }

\"[^\"\r\n]* { return error("ERR_LEX_06", "Cadena sin cerrar"); }

"'" { return error("ERR_LEX_07", "Delimitador de cadena inválido"); }

{DIGITOS}\.{DIGITO}*(\.{DIGITO}*)+ {
    return error("ERR_LEX_05", "Número con múltiples puntos decimales");
}

{DIGITOS}\.{DIGITOS} { return token(NUM_REAL); }

// Error: número real incompleto (ej. 12.)
{DIGITOS}\. {
    String texto = yytext();
    lexeme = texto.substring(0, texto.length() - 1);
    errorLexico = new ErrorHYDRO("ERR_LEX_04", "Número real incompleto", yyline, yycolumn + lexeme.length(), ".");
    return NUM_ENTERO;
}

\. { return error("ERR_LEX_03", "Número real sin parte entera"); }

// Error: identificador mal formado (empieza por d?gitos)
{DIGITOS}{LETRA}({LETRA}|{DIGITO})* {
    return error("ERR_LEX_02", "Identificador mal formado");
}

{DIGITOS} { return token(NUM_ENTERO); }

// Palabras reservadas
"HYDRO" { return token(KW_HYDRO); }
"ZONA" { return token(KW_ZONA); }
"TUBERIA" { return token(KW_TUBERIA); }
"NODO" { return token(KW_NODO); }
"SENSOR" { return token(KW_SENSOR); }
"VALVULA" { return token(KW_VALVULA); }
"COMPUERTA" { return token(KW_COMPUERTA); }
"REGLA" { return token(KW_REGLA); }
"CUANDO" { return token(KW_CUANDO); }
"ENTONCES" { return token(KW_ENTONCES); }
"ALERTA" { return token(KW_ALERTA); }
"INCIDENTE" { return token(KW_INCIDENTE); }
"ACTIVAR" { return token(KW_ACTIVAR); }
"DESACTIVAR" { return token(KW_DESACTIVAR); }
"REPORTE" { return token(KW_REPORTE); }
"FIN" { return token(KW_FIN); }

// Tipos de sensor
"PRESION" { return token(TIPO_PRESION); }
"CAUDAL" { return token(TIPO_CAUDAL); }
"TURBIDEZ" { return token(TIPO_TURBIDEZ); }
"GAS" { return token(TIPO_GAS); }
"ACUSTICO" { return token(TIPO_ACUSTICO); }
"PIEZOELECTRICO" { return token(TIPO_PIEZOELECTRICO); }

// Operadores lógicos
"Y" { return token(OP_LOGICO_Y); }
"O" { return token(OP_LOGICO_O); }
"NO" { return token(OP_LOGICO_NO); }

// Identificadores
//{LETRA}({LETRA}|{DIGITO})* { return token(ID); }

// Identificadores
{LETRA}({LETRA}|{DIGITO})* {
    String reservadaCercana = DetectorReservadaMalEscrita.sugerir(yytext());
    if (reservadaCercana != null) {
        return error("ERR_LEX_09",
            "Palabra reservada mal escrita: \"" + yytext() + "\". ¿Quiso decir \"" + reservadaCercana + "\"?");
    }
    return token(ID);
}

"!=" { return token(OP_DIFERENTE); }
"==" { return token(OP_IGUAL); }
// Operadores relacionales
">=" { return token(OP_MAYOR_IGUAL); }
"<=" { return token(OP_MENOR_IGUAL); }
// Operador de asignación
"=" { return token(OP_ASIGNACION); }
">" { return token(OP_MAYOR); }
"<" { return token(OP_MENOR); }
// Operadores aritm?ticos
"+" { return token(OP_SUMA); }
"-" { return token(OP_RESTA); }
"*" { return token(OP_MULTIPLICACION); }
"/" { return token(OP_DIVISION); }
"!" { return error("ERR_LEX_08", "Operador relacional incompleto"); }

// Delimitadores
"{" { return token(DEL_LLAVE_ABRE); }
"}" { return token(DEL_LLAVE_CIERRA); }
"(" { return token(DEL_PARENTESIS_ABRE); }
")" { return token(DEL_PARENTESIS_CIERRA); }
";" { return token(DEL_PUNTO_COMA); }
":" { return token(DEL_DOS_PUNTOS); }
"," { return token(DEL_COMA); }

. { return error("ERR_LEX_01", "Carácter no reconocido"); }
