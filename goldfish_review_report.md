# Goldfish Annotated Review Report: etapa 7, ronda 1

**Target:** `docs/designs/alarmsets.md` (líneas 1-437, parte de la idea)
**Revisores:**

| Revisor | Estado | Hallazgos |
|---|---|---|
| `egm-design` | completado | 12 importantes, 7 menores |
| `egm-structural` | completado | 4 importantes, 7 menores |
| `egm-style` | completado | 8 importantes, 14 menores |

**Ronda limpia:** NO (hay hallazgos importantes sin resolver).

Leyenda de sugerencias:
- **CORREGIR** (PROPOSE FIX): el hallazgo es válido.
- **TÚ DECIDES**: es válido, pero cambia el producto, así que necesito tu aprobación.
- **NO CORREGIR** (DECLINE): es menor y no vale el cambio.
- No hubo ningún hallazgo para CONTEST ni ESCALATE.

---

## A. Hallazgos que cambian el producto: TÚ DECIDES

### [A1] [`egm-design` #2]: el gesto del diseño no tiene salida de emergencia (Importante)
* **Alcance:** regla 5 (gesto), meta 7.
* **Problema:** el gesto se repite para siempre. Si el gesto no funciona en un teléfono (un error del detector, una zona de la pantalla que no responde o un usuario de TalkBack que no puede deslizar), la alarma queda al 100 % sin forma de apagarla una vez agotados los posponer.
* **Sugerencia:** TÚ DECIDES (es distinto de la alternativa N, que solo trata la dificultad).
* **Cambio propuesto:** después de que el tiempo del gesto se acabe **2 veces**, pasa a `EMERGENCY_HOLD` (mantener presionado 3 s), igual que los demás juegos.

### [A2] [`egm-design` #11]: se puede callar la alarma sin jugar (Importante)
* **Alcance:** regla 5, último punto.
* **Problema:** mientras suena, alguien que desbloquea con la huella puede abrir AlarmSets y apagar el interruptor de la alarma o del grupo, o borrarla. La alarma se calla sin jugar.
* **Sugerencia:** TÚ DECIDES.
* **Cambio propuesto:** mientras una alarma suena (`RINGING` o `EMERGENCY_HOLD`), su interruptor, el de su grupo y la opción de borrar quedan **bloqueados**. Al tocarlos, se abre la pantalla que suena.

### [A3] [`egm-design` #14]: una sesión de hace horas suena al encender el teléfono (Menor)
* **Alcance:** regla 9.
* **Problema:** si la batería murió a las 6:01 con la alarma sonando y cargas el teléfono a las 14:00, suena de inmediato al encenderlo.
* **Sugerencia:** TÚ DECIDES.
* **Cambio propuesto:** si la sesión tiene más de **2 horas**, no suena; se borra y llega la notificación "Tu alarma de las 6:00 no sonó". Si tiene menos, suena como dice la regla 9.

### [A4] [`egm-design` #17]: llamadas, TalkBack y posponer en la emergencia (Menor)
* **Alcance:** regla 5 y juegos.
* **Problema:** el brainstorm pedía definir qué pasa durante una llamada y un juego usable con TalkBack. Ninguna de las dos cosas está en el documento, y tampoco se dice si se puede posponer en `EMERGENCY_HOLD`.
* **Sugerencia:** TÚ DECIDES.
* **Cambios propuestos:**
  - **Durante una llamada:** la alarma solo vibra y muestra la pantalla, sin sonido. Al colgar, suena normal.
  - **Con TalkBack activo:** cualquier juego que no sea "mantener presionado" se cambia por "mantener presionado" con la misma dificultad, porque es el único que se puede usar con lector de pantalla.
  - **Posponer en `EMERGENCY_HOLD`:** sí, si quedan veces.

---

## B. Fiabilidad técnica: CORREGIR

### [B1] [`egm-design` #1, `egm-structural` N7, `egm-style` #2]: el vigilante no puede dispararse cada 15 s y el cálculo de silencio está mal (Importante)
* **Problema:**
  * Android limita `setExactAndAllowWhileIdle` a una vez por minuto, o hasta cada 15 min en reposo profundo.
  * Además, con los números actuales el silencio máximo sería de unos 35 s, no 20.
* **Cambios:**
  * El vigilante usa `setAlarmClock`, que no tiene ese límite y despierta al teléfono. Su hora aparece por un momento como "próxima alarma" del sistema; el chequeo de salud lo ignora.
  * Señal de vida cada 3 s, vencida a los 10 s, y vigilante cada 10 s. Peor caso de silencio: unos 20 s (10 + 10).
  * Se agrega un **manejador de fallos** (`Thread.setDefaultUncaughtExceptionHandler`): justo antes de que la app se cierre por un error, programa el vigilante para dentro de 2 s. En el caso normal, el silencio baja a unos 2-5 s.
  * Los números se confirman con la documentación actual antes de la fase 1.

### [B2] [`egm-design` #3]: la pantalla de emergencia usa las piezas del diseño que pueden estar fallando (Importante)
* **Cambio:** la pantalla de `EMERGENCY_HOLD` es **mínima y fija**: no usa piezas del diseño ni código de juegos. Si la app falla estando en `EMERGENCY_HOLD`, se usa el diseño base.

### [B3] [`egm-design` #4]: en Android 15 o más, `mediaPlayback` no puede arrancar tras reiniciar (Importante)
* **Cambio:** agregarlo a la pregunta abierta. Si no se puede usar `systemExempted`, el receptor de arranque no inicia el servicio: programa una `setAlarmClock` para dentro de 5 s y el servicio arranca desde ese disparo.

### [B4] [`egm-design` #5]: abrir la pantalla que suena con una acción de texto obliga a exportarla (Importante)
* **Cambio:** se abre con un `ComponentName` explícito, armado desde el nombre de la clase como texto. Así no se importa `ui/` y no se exporta nada. `AlarmReceiver`, `RingingService` y `RingActivity` quedan con `exported=false`.

### [B5] [`egm-design` #6]: sin permiso de notificaciones no aparece la pantalla que suena (Importante)
* **Cambio:**
  * Abrir la app mientras una alarma suena lleva directo a la pantalla que suena.
  * El aviso de permisos dice: "Sin notificaciones no aparece la pantalla de la alarma ni el aviso de alarmas que no sonaron".

### [B6] [`egm-design` #7, `egm-style` #4]: la detección de "no sonó" no es inmediata (Importante)
* **Cambio:** decir con claridad que se detecta **la próxima vez que se abre la app o se reinicia el teléfono**. También se ajusta el texto de "lo que no resuelve".

### [B7] [`egm-design` #8]: falta el modelo de concurrencia (Importante)
* **Cambio:** un único punto de orden. `reconcile()` y todas las transiciones de `RingSessionController` corren en un solo hilo dedicado (`Dispatchers.Default.limitedParallelism(1)`), cada una dentro de una transacción de Room. Los receptores usan `goAsync()`. La señal de vida escribe solo su columna, también en ese hilo.

### [B8] [`egm-design` #9]: copia de seguridad y restauración sin definir (Importante)
* **Cambio:**
  * Se copian las alarmas, los grupos y los ajustes, en los dominios `device_database` y `device_sharedpref`/`device_file`, con reglas para API 24-30 y 31+.
  * Al detectar una restauración se borran las sesiones, `scheduled_ids` y el registro, se reconcilia y se repite la parte de permisos del primer uso.
  * Limitación declarada: tras restaurar, nada suena hasta abrir la app por primera vez.

### [B9] [`egm-design` #10]: la regla de "antes del primer desbloqueo" es demasiado estrecha (Importante)
* **Cambio:**
  * La regla cubre también `AlarmSetsApp` y todo lo que Hilt cree para los receptores y servicios: nada de DataStore normal, `filesDir`, WorkManager por defecto ni tonos del sistema.
  * En D4: antes del primer desbloqueo, el tono elegido puede no estar disponible, así que suena el de respaldo. Es lo esperado y se prueba.

### [B10] [`egm-design` #12, `egm-structural` M2]: faltan alternativas técnicas (Importante)
* **Cambio:** agregar estas alternativas:
  * **O.** Vigilante con `setExactAndAllowWhileIdle`.
  * **P.** Pantalla que suena en un proceso separado.
  * **Q.** Programar solo lo que cambia, en vez de reprogramar todo.
  * **R.** Sesiones solo en memoria.

### [B11] [`egm-structural` M1]: falta una sección de riesgos (Importante)
* **Cambio:** nueva sección "Riesgos y mitigaciones" con una tabla que reúna:
  * los fallos aceptados: silencio tras un fallo, cierre forzado, gesto fácil, rechazo de Play, olvidar un grupo;
  * la seguridad: componentes no exportados, almacenamiento protegido sin cifrar, exportar el registro solo por acción del usuario;
  * los límites: unas 500 alarmas en Android (la app pone un tope de 200 alarmas), registro de 500 entradas y 50 por asistente, en una sola transacción.

---

## C. Redacción y estructura: CORREGIR

| # | Revisor | Cambio |
|---|---|---|
| C1 | style #1 | "La alarma nunca se calla sola" → "**La alarma no se calla porque el usuario no responda**". Las excepciones (fallo y cierre forzado) se dicen al lado y en la sección de riesgos. Se quitan las repeticiones. |
| C2 | style #3 | "obligan a despertar lo suficiente" → "juegos configurables; el gesto por defecto es el más fácil". |
| C3 | style #5, design #18 | Meta 3 en pasos medibles: "'+' → selector de hora (TimePicker de Material 3, 2 gestos) → Guardar". Se quita "ruedita". |
| C4 | style #6 | Dos términos fijos: **fallo** (crash) y **cierre forzado** (force stop). |
| C5 | style #7 | "No molestar": suena mientras el usuario no haya bloqueado las alarmas en sus ajustes. |
| C6 | style #8 | Los diseños cambian "colores, tipografía, formas y algunas piezas de pantalla", no "la apariencia completa". |
| C7 | structural M3, M4, N6 | Reordenar: "Requisitos no funcionales" después de "Fuera de alcance"; "Preguntas abiertas" al final, antes de las alternativas; "Glosario" y "Mejoras futuras" como secciones propias. |
| C8 | structural N1, style #23 | La alternativa N pasa después de M. |
| C9 | structural N2, style #12 | Línea en blanco antes de "Si el respaldo también fallara". |
| C10 | structural N4, style #19 | Quitar "(se completan una por una)". |
| C11 | structural N5, style #17 | En vez de "archivo 29" y "archivo 50b", nombrar `BatteryOptimizationHelper` y `ArchitectureTest`. |
| C12 | style #11, #13, #14, #15, #16, #18, #20, #24 | Ajustes de redacción ("respaldo del juego", "la sesión se guarda", glosario para "desugaring", afirmaciones calibradas). |
| C13 | design #16 | Android 12: si se revoca el permiso de alarma exacta, se atrapa el error, se anota "falló" y el estado se pone en rojo. |
| C14 | design #13 | Guardar el contador de arranques (`BOOT_COUNT`) junto con la señal de vida. |

## D. NO CORREGIR (menores)

| # | Revisor | Motivo |
|---|---|---|
| D1 | structural N3 | Dos estilos de viñeta: es cosmético; no cambia la lectura. |
| D2 | style #9 | "Rechazada por el autor": se mantiene a propósito, porque distingue lo que decidió el autor de lo que decidieron los revisores. |
| D3 | style #10 | "Gato" explicado dos veces: la explicación junto a la meta ayuda en la primera lectura. |
| D4 | style #21, #22 | Comparación con Alarmy y detalles de registro: menor. |
