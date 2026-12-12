# Pruebas funcionales — HYDRO IDE final

## Preparaci?n
- Proyecto: `C:\Users\garni\OneDrive\Documentos\Proy_HYDRO\AnalizadorLexico_HYDRO_FINAL`
- Clase principal: `codigo.ide.VentanaPrincipalHydro`
- Compilación: `javac`/NetBeans Clean and Build.

## Casos esenciales

### P1 — Compilación de proyecto
- **Acción:** compilar todo `src` con JDK y classpath de `lib/`.
- **Esperado:** compilación exitosa (exit code 0). Puede aparecer warning preexistente de `Sintax.java` (unchecked), no bloqueante.

### P2 — Programa válido (flujo completo)
- **Entrada:**
  ```hydro
  HYDRO {
  ZONA z1;
  NODO n1;
  SENSOR s1 : PRESION;
  VALVULA v1;
  REGLA r1 {
  CUANDO s1 > 10
  ENTONCES {
  ALERTA "hola";
  ACTIVAR v1;
  v1 = 5;
  }
  }
  FIN;
  }
  ```
- **Esperado:**
  - Léxico: sin errores, tokens listados.
  - Sintaxis: `sin errores sintácticos`.
  - AST: generado (Programa con declaraciones y regla).
  - Estado: compilación correcta.

### P3 — Error léxico con continuidad sintáctica
- **Entrada:** `HYDRO { ZONA z1; @ FIN; }`
- **Esperado:**
  - Léxico: 1 error (símbolo no reconocido).
  - Sintaxis: se ejecuta sobre los tokens válidos cuando es posible; no debe reclasificar el error léxico.
  - AST: no disponible / invalidado.
  - Estado: compilación fallida por errores léxicos; el parser continúa con los tokens válidos cuando es posible.

### P4 — Error sintáctico
- **Entrada:** `HYDRO { ZONA z1 FIN; }` (falta `;`)
- **Esperado:**
  - Léxico: sin errores.
  - Sintaxis: error `SIN_01`.
  - AST: no disponible / invalidado.
  - Estado: compilación fallida por error sintáctico.

### P5 — Limpiar salidas
- **Acción:** escribir texto en editor, compilar, luego usar ?Limpiar salidas?.
- **Esperado:** se limpian paneles Léxico/Sintaxis/Errores y se invalida AST; **el código en el editor permanece**.

### P6 — UI manual (NetBeans)
- Abrir/guardar archivo.
- Cambiar tamaño de ventana.
- Ver pestañas Léxico/Sintaxis/Errores/AST.
- Confirmar que solo existe acción ?Compilar? (no botones separados léxico/sintaxis).

## Criterio de aceptaci?n
La versi?n final se considera funcional cuando P1?P4 pasan y la UI conserva el flujo unificado de compilación.
