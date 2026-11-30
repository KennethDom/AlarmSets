# Reporte de la etapa 6: prueba de comprensión

**Documento:** `docs/designs/alarmsets.md`
**Rango de la idea:** líneas 1-366 · **Rango de implementación:** líneas 367-855
**Revisor:** `egm-comprehension` (lector sin contexto; solo leyó el documento). Estado: completado.

Las dos secciones de paráfrasis se copian tal cual las escribió el revisor, en inglés, como exige la etapa.

---

**What this proposes**

FeatureRange (lines 1-366): AlarmSets is an offline Android alarm app for Google Play, built with Kotlin, Compose and Material 3, running on minSdk 24 and targeting targetSdk 37. Alarms belong to groups that the user turns on or off by hand with one tap, and a range wizard can create 2 to 50 alarms at once. To turn an alarm off, the user solves a mini-game (math, tic-tac-toe, press-and-hold, balloons, or the gesture of the active design) at one of three difficulties. When the game's time runs out, the alarm gets louder and the game gets easier, ending at a 3-second press-and-hold that is always available. The alarm never goes quiet on its own. Under the hood, a pure `engine/` holds a single `shouldRing` rule and a reconciler that recalculates and reschedules every alarm after any change. The engine reaches storage and Android only through three interfaces (`AlarmStore`, `AlarmScheduler`, `RingOutput`). All data lives in device-protected storage so alarms work before the first unlock. A watchdog alarm recovers from a game crash, and a `scheduled_ids` table detects alarms that never fired and sends one notification for each.

DetailedRange (lines 367-855): This part lists about 55 files to create or change, built in five phases (engine, groups, games, designs, onboarding and polish). It covers Gradle and the manifest, Room entities and DAOs, the engine models and ports, the reconciler, the ring-session state machine, the platform implementations (scheduler, receivers, foreground service, health check, battery helper), the game and design registries, the screens, the tests (engine, games, a Konsist architecture test, migrations), and a manual checklist on a real phone.

**How the existing system works, per this document**

The document says almost nothing about what exists today. From the "modify/delete" entries I can tell the project is the default Android Studio Compose template: it has `MainActivity` showing a sample screen, a theme in `ui/theme/`, `ExampleUnitTest` and `ExampleInstrumentedTest`, and a version catalog without Room, Hilt and the other libraries. I had to infer this from lines 404-410, 474-477, 709 and 816. It is never stated directly.

---

## Hallazgos

| # | Severidad | Hallazgo | Recomendación |
|---|---|---|---|
| 1 | Importante | **Respaldo y vigilante contradictorios:**<br>• La línea 140 dice que un diseño desconocido usa "mantener presionado 5 s", pero la 703 dice que usa el diseño base, con su gesto "deslizar".<br>• No se dice cuánto dura `hold` tras el vigilante ni en qué estado queda.<br>• No se explica de dónde sale el "siguiente disparo del vigilante" si ya está en `EMERGENCY_HOLD`.<br>• No se define cómo se sabe que "no hay servicio vivo". | Un solo respaldo (id, duración y estado resultante); decir si el vigilante sigue activo en hold y qué señal indica "sin servicio". |
| 2 | Importante | **Sesión sonando cuando se reinicia el teléfono:** Android borra las alarmas al reiniciar, incluido el vigilante, y nada dice qué pasa con una sesión en `RINGING`, `SNOOZED` o `QUEUED` al arrancar. | Regla al arrancar: qué se hace con cada sesión guardada. |
| 3 | Importante | **Los 3 toques no cuadran:**<br>• Abrir el editor cuesta un toque en el botón flotante más elegir "Nueva alarma".<br>• El grupo se elige dentro de "Más opciones".<br>• Los días ya vienen rellenos, así que no está claro por qué cuentan como un toque. | Escribir la secuencia exacta desde la pantalla principal, por ejemplo con un "+" en cada grupo. |
| 4 | Importante | **El gesto del diseño casi no está especificado:**<br>• Es el juego por defecto de toda alarma nueva, pero solo se describe "deslizar".<br>• No se dicen sus dificultades ni dónde vive su código.<br>• Un solo deslizamiento contradice "obligar a despertar". | Definir el contrato del gesto y en qué paquete vive. |
| 5 | Importante | **Se cita información que no está en el documento:** "tablas del brainstorm", "decisión 4/6 del brainstorm", "etapa 5". | Copiar el contenido o enlazar el documento. |
| 6 | Importante | **Herramientas sin definir:** unslop, app-store-compliance, context7 y EGM aparecen sin explicación, y las fases 4 y 5 dependen de ellas. | Agregar un glosario corto con enlaces. |
| 7 | Importante | **El gato no cuadra con "siempre puedes ganar":**<br>• "Bloquea el 85 %" no está definido.<br>• La prueba acepta empates infinitos.<br>• "En cualquier dificultad" es ambiguo. | Definir "bloquear" y si ganar significa "en algún momento, tras reinicios"; alinear la prueba con la promesa. |
| 8 | Importante | **Matemáticas incompleto:** en fácil y normal no se dice cuántas operaciones son ni qué operaciones se usan. | Dar las operaciones y su cantidad por dificultad. |
| 9 | Menor | **Volumen:** si la alarma empieza en fácil o normal, llega a la salida de emergencia sin pasar por el 100 %. No se dice si dificultad y volumen se reinician tras posponer. | Definir el escalón inicial y qué pasa tras posponer. |
| 10 | Menor | **Estados distintos:** los estados guardados no coinciden con los del controlador, y falta `onWatchdog` en la lista de transiciones. | Una sola lista de estados y de transiciones. |
| 11 | Menor | **Choques sin definir:**<br>• ¿Chocan entre sí dos alarmas sin grupo?<br>• ¿Qué pasa si encender un grupo con 1 toque produce un choque? | Aclararlo. |
| 12 | Menor | **Detección de "no sonó" desordenada:**<br>• Aparece como paso 6, pero se ejecuta primero.<br>• No se explica por qué las alarmas editadas o canceladas no cuentan como perdidas.<br>• El motivo se llama a veces `TIME_SET` y a veces `TIME_CHANGED`. | Reordenar los pasos, explicarlo y usar un solo nombre. |
| 13 | Menor | **Días por defecto sin grupo:** no se dicen para una alarma sin grupo. | Definirlos. |
| 14 | Menor | **Términos sin explicar:** `CLAUDE.md` y "gato". | Definirlos en el texto. |
| 15 | Menor | **Orden de los grupos:** el campo `orden` existe, pero ninguna pantalla permite reordenarlos. | Describir cómo se reordenan o quitar el campo. |

---

# Segunda pasada (única revisión adicional permitida)

**Revisor:** `egm-comprehension`, completado. **Rango de la idea:** 1-429 · **Rango de implementación:** 430-941.

**Paráfrasis del revisor (resumen):** entendió la app completa sin ayuda: grupos manuales, asistente de rango, juegos con escalada de volumen y dificultad hasta "mantener presionado 3 s", reconciliador único, sesiones guardadas en disco, vigilante con señal de vida y almacenamiento protegido. También entendió que hoy el proyecto es la plantilla vacía. **No hay bloqueantes.**

## Hallazgos y cómo se corrigieron

| # | Severidad | Hallazgo | Corrección |
|---|---|---|---|
| 1 | Importante | No se decía qué salidas hacen sonar la alarma en fila | Regla 6 y archivo 22: **cualquier salida** (resuelta, pospuesta, alarma o grupo apagado) hace sonar la `QUEUED` más antigua |
| 2 | Importante | Tras un fallo podía haber hasta ~65 s de silencio sin decirlo | El vigilante se dispara **cada 15 s**; silencio máximo ~20 s, anotado como riesgo aceptado |
| 3 | Importante | No se explicaba cómo distingue el receptor un disparo del vigilante | Por la acción del `Intent` (`action.FIRE` / `action.WATCHDOG`); el código negativo solo evita choques |
| 4 | Importante | Reinicio con varias sesiones vencidas a la vez: orden sin definir | Regla 9: suena una y el resto queda en fila, con un orden definido |
| 5 | Importante | "Abrir la app" se ejecutaba en cada arranque del proceso | `reconcile(APP_OPEN)` pasa a `MainActivity.onStart`; `AlarmSetsApp` ya no lo llama |
| 6 | Menor | Referencias a reglas y fases antes de definirlas | Agregadas indicaciones de dónde se definen en las preguntas abiertas |
| 7 | Menor | Parecía que el id del gesto se guardaba | Solo se guarda `designId`; el gesto sale del registro |
| 8 | Menor | La nota del diagrama estaba en la caja equivocada | Movida a la caja del reconciliador |
| 9 | Menor | Módulos de Hilt mezclados | `DataModule` y `PlatformModule` separados; platform no importa data |
| 10 | Menor | La fila del gesto en la tabla parecía "fácil"; "operaciones seguidas" era ambiguo | Fila aclarada; "problemas separados, uno tras otro" |
| 11 | Menor | La bajada de nivel del gato tras 2 empates no tenía relación definida con la sesión | Es interna del juego; si se acaba el tiempo, manda la regla 5 |
| 12 | Menor | Frase entre comillas sin origen | Reescrita |
| 13 | Menor | `onProgress` y el camino de `onSolved` sin explicar | Explicados en el archivo 31 |
| 14 | Menor | El motor no tenía de dónde sacar la hora del último arranque; la señal de vida usaba la hora del reloj | `lastBootElapsed()` en `AlarmScheduler`; señal de vida con `elapsedRealtime` |
| 15 | Menor | "Cierre" mezclaba fallo y cierre forzado | Separados: el fallo lo cubre el vigilante; el cierre forzado, la regla 8 |
| 16 | Menor | Preguntas abiertas incompletas | Agregados el tipo de servicio y el plan si Play rechaza el permiso |
| 17 | Menor | "Elegir la hora" como 1 toque | Se aclara: ruedita de Material 3 |
| 18 | Menor | Límites del asistente sin definir | Más de 50 → botón desactivado con mensaje; 1 → se crea |
| 19 | Menor | El primer uso no ofrecía crear alarmas | Termina con el asistente de rango abierto para ese grupo |
| 20 | Menor | context7 sin enlace; prueba de migración v1 vaga | Enlace agregado; la prueba v1 abre la base y comprueba el esquema |

**Estado:** límite de revisión adicional alcanzado. Todos los hallazgos corregidos en el documento.
