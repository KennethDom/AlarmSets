# Reporte de la etapa 5: revisión de alcance

**Documento:** `docs/designs/alarmsets.md` (líneas 1-742)
**Contexto base:** `concepts_brief.md`, `docs/designs/feature_concept.md`

## Estado de los revisores

| Revisor | Estado |
| --- | --- |
| `egm-zoom-out` | completado |
| `egm-inventive-catalyst` (modo REVIEW) | completado |

**Veredicto de alcance:** todavía no se aprueba; antes hay que corregir el bloqueante y los hallazgos importantes. El diseño tiene suficiente contexto, ataca el problema de raíz y sigue las decisiones del brainstorm. El núcleo (una sola regla `shouldRing` y un reconciliador que reprograma todo) es simple y está bien elegido. Revisores de contradicciones: no hay concesiones falsas en el motor, en la escalada ni en la estructura de juegos y diseños.

## Hallazgos priorizados

### 1. El diseño activo no se puede leer antes del primer desbloqueo (Bloqueante)
* **Revisor:** zoom-out
* **Alcance:** tabla de valores por defecto (juego = `design_default`), línea 167 y archivo 15 (DataStore), línea 206, líneas 228 y 426.
* **Problema:** toda alarma nueva usa el gesto del diseño, que se resuelve al sonar leyendo `designId` de DataStore. DataStore vive en almacenamiento normal, que **no se puede leer tras reiniciar hasta el primer desbloqueo**, justo el caso de la meta 1 y del recorrido 8. Además, Hilt podría construir DataStore en componentes "direct boot" y hacer que la app se cierre con error.
* **Recomendación:** guardar en almacenamiento protegido del dispositivo todo lo que necesita el camino de la alarma (el id del diseño o de su gesto), ya sea en Room o en un DataStore creado con `createDeviceProtectedStorageContext()`. Escribir la regla: nada en `engine/`, `platform/` ni en la pantalla que suena lee almacenamiento normal. Agregar a la lista de pruebas "reiniciar sin desbloquear con una alarma en `design_default`".

### 2. Alarmas borradas que siguen sonando (Importante)
* **Revisores:** zoom-out y contradicciones (repetido en ambos)
* **Alcance:** regla 3 del reconciliador (línea 179), archivo 21, recorrido 7 y archivo 13 (borrado en cascada).
* **Problema:** el reconciliador solo conoce las alarmas que **siguen** en la base de datos. Al borrar una alarma o un grupo entero, sus filas desaparecen y nunca se cancela su programación en Android, así que **sonarían igual**.
* **Recomendación:** (a) guardar los ids programados la última vez y cancelar los que sobren, o (b) cancelar antes de borrar. En los dos casos, `AlarmReceiver` comprueba `shouldRing` contra la base de datos al disparar y no hace nada si falla. Esa sola comprobación vuelve inofensivo cualquier disparo viejo. Prueba: "borrar alarma no deja disparo huérfano".

### 3. Dirección de dependencias entre capas sin definir (Importante)
* **Revisor:** zoom-out
* **Alcance:** D1 (línea 236), archivos 14, 21, 22 y 52.
* **Problema:** data llama a engine, engine lee data y llama a platform, y platform llama a engine: es un ciclo. La única regla escrita es "engine/platform no importan ui/games/designs". Prueba de que la frontera se filtra: el test del reconciliador necesita Robolectric.
* **Recomendación:** una sola dirección: `ui → data → engine ← platform`. El motor define dos interfaces pequeñas (lectura de alarmas y programador), que implementan data y platform. Así el reconciliador se prueba con objetos falsos simples, sin Robolectric.

### 4. Comprobar la frontera de capas a mano es la regla más crítica sin protección (Importante)
* **Revisor:** contradicciones
* **Alcance:** D1 (línea 236), alternativa G, línea 726 y archivo 55.
* **Problema:** el propio documento dice que la frontera `engine/platform` es lo más crítico, pero queda a cargo de revisiones humanas.
* **Recomendación:** seguir con un solo módulo y agregar una **prueba de arquitectura** automática (Konsist o ArchUnit) dentro de `testDebugUnitTest` que falle si `engine..` o `platform..` importan `ui..`, `games..` o `designs..`. Da lo único bueno de la alternativa G sin cambiar D1.

### 5. Olvidar encender un grupo: la concesión se puede evitar (Importante)
* **Revisor:** contradicciones
* **Alcance:** "admite que no resuelve" (línea 28), alternativa A y mejoras futuras.
* **Problema:** el riesgo no viene del control manual, sino de que el estado "apagado" no tiene fin.
* **Recomendación:** al apagar un grupo (sigue siendo 1 toque), ofrecer "Apagado hasta: indefinido / mañana / el lunes / fecha". Se guarda `pausadoHasta` en el grupo. **No es programación por días** (la alternativa A descartada): es una decisión explícita con fecha de fin. La pantalla principal muestra "pausado hasta lun".

### 6. Detectar alarmas que el teléfono mató (Importante)
* **Revisor:** contradicciones
* **Alcance:** línea 29, pantalla de estado, registro de eventos, archivos 29 y 48.
* **Problema:** **evitar** que la marca mate la app no depende de nosotros, pero **detectarlo** sí. Hoy solo se ve si el usuario abre la pantalla de estado.
* **Recomendación:** en cada `reconcile()` comparar lo esperado con lo programado en Android, y buscar en el registro alarmas "programadas" que nunca "sonaron". Si hay diferencias, mostrar un banner rojo en la pantalla principal ("Una alarma no sonó: toca para arreglar") y en ese momento mostrar la guía de batería. Requiere un evento "cancelada" para no dar falsas alarmas.

### 7. El respaldo ante un juego que falla no es posible en Compose (Importante)
* **Revisor:** zoom-out
* **Alcance:** línea 140, archivo 46 (línea 656) y archivo 32.
* **Problema:** Compose no permite atrapar un error dentro de un juego. Si un juego falla mientras corre, **se cierra la app entera** y con ella el servicio que suena. Lo único realizable es el respaldo para un id desconocido.
* **Recomendación:** limitar la promesa a "id desconocido → mantener presionado". Proteger los juegos con las pruebas de lógica pura y con una prueba manual de cada juego en cada dificultad. Aislar la pantalla que suena en otro proceso queda fuera de alcance.

### 8. Varias alarmas sonando o pospuestas a la vez: el modelo está en singular (Importante)
* **Revisor:** zoom-out
* **Alcance:** SesiónDeSonido (líneas 158-163), regla 6 (línea 193) y archivo 22.
* **Problema:** la sesión se describe como una sola, pero puede haber varias pospuestas y una fila de espera. No existe un estado "en fila" guardado en disco, así que una alarma en fila se perdería si Android cierra la app. Tampoco se dice quién controla el temporizador cuando no hay pantalla visible.
* **Recomendación:** una fila de sesión por alarma activa, con un estado `EnFila`. `RingingService` controla el tiempo (`elapsedRealtime`) y `RingActivity` solo lo muestra.

### 9. Permiso de ahorro de batería y tabla de marcas (Importante)
* **Revisores:** zoom-out y contradicciones (repetido en ambos)
* **Alcance:** línea 230, archivo 5 (`REQUEST_IGNORE_BATTERY_OPTIMIZATIONS`), archivo 29 y línea 216.
* **Problema:**
  * `setAlarmClock()` ya suena durante Doze, así que en Android estándar la exclusión no ayuda.
  * Play restringe ese permiso, lo que añade riesgo a la meta 9.
  * La tabla por marca apunta a pantallas no documentadas que cambian seguido.
  * Además, contradice la regla "sin nombres de fabricantes en el código".
* **Recomendación:**
  * Quitar el permiso y usar `Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS`, que no lo necesita, junto con la alarma de prueba y un texto de ayuda.
  * Dejar la tabla por marca fuera de la primera versión, o guardarla como datos con nombres de paquete, sin marcas.
  * Limitar la regla de la línea 216 a los textos visibles, la tienda y las capturas.

### 10. Registro con Hilt multibinding sin beneficio real (Importante)
* **Revisor:** zoom-out
* **Alcance:** D2, línea 207 y archivos 32, 37 y 39.
* **Problema:** para 4 juegos y 2 o 3 diseños fijos, `@IntoMap` es un mecanismo extra que no ahorra nada: igual hay que tocar el módulo.
* **Recomendación:** mantener Hilt (D2), pero cada registro es un `mapOf(...)` simple dentro de un solo `@Provides`.

### 11. Copia de seguridad: no se puede excluir una tabla (Importante)
* **Revisor:** zoom-out
* **Alcance:** línea 405, archivo 11 y línea 300.
* **Problema:** la copia de Android trabaja con archivos completos. No puede excluir solo el registro de eventos, y además restauraría sesiones de sonido viejas del otro teléfono.
* **Recomendación:** aceptar que el registro se copia y, en el primer arranque tras restaurar, borrar las sesiones y el registro. O poner el registro en su propio archivo. Las reglas de copia deben usar el dominio protegido (`device_database`).

### 12. Volumen bajo: el aviso está escondido (Menor)
* **Revisores:** contradicciones y zoom-out
* **Alcance:** D3 (línea 238) y archivo 25.
* **Problema:** el aviso de volumen bajo solo aparece en la pantalla de estado. Además, el volumen no es un permiso, así que no pertenece a `PermissionGate`.
* **Recomendación:**
  * Mostrar el aviso en el banner de la pantalla principal y, si se quiere, al guardar una alarma, con un botón al panel de volumen y la opción "no volver a avisar".
  * Llamar al componente "chequeo de salud".
  * No se cambia D3.

### 13. `getNextAlarmClock()` devuelve alarmas de otras apps (Menor)
* **Revisor:** zoom-out
* **Alcance:** línea 232 y archivo 48.
* **Problema:** si otra app tiene una alarma antes, la comparación marcaría un error que no existe.
* **Recomendación:** comparar solo si la alarma que devuelve Android es de AlarmSets.

### 14. Tipo de servicio en primer plano: se puede decidir ya (Menor)
* **Revisor:** zoom-out
* **Alcance:** pregunta abierta (línea 64), línea 227 y archivo 5.
* **Recomendación:** decidir entre `systemExempted` (permitido a apps con permiso de alarma exacta) y `mediaPlayback`, y agregar la declaración de servicio en primer plano de Play Console a la meta 9.

### 15. Detalles para simplificar (Menor)
* **Revisor:** zoom-out
* **Problemas y recomendaciones:**
  * Archivo 11: mover la base de datos de una copia previa no tiene sentido en la versión 1. Quitarlo.
  * Archivo 15: `lastDaysUsedPerGroup` duplica un dato que ya está en la base de datos. Sacarlo con una consulta.
  * Archivo 12: el índice en `(hour, minute)` es una optimización prematura. Dejar solo el de `groupId`.
  * Reglas repetidas entre el plan técnico y el plan detallado (tiempos, pasos de volumen, regla de choques) y nombres mezclados (`juegoId` y `dismissGameId`, `encendida` y `enabled`). Dejar las reglas solo en el plan técnico y usar nombres en inglés en el código.
  * Archivo 56: el documento se lista a sí mismo como pendiente. Quitarlo.

## Lo que pasó la revisión
* El contexto es suficiente y el problema de raíz está bien atacado.
* Un solo módulo, el reconciliador que reprograma todo, `java.time` con desugaring, solo tonos del sistema y la lista de lo que queda fuera son mínimos y adecuados.
* El orden por fases, con prueba en un teléfono real tras la fase 1, está bien.
* No hay concesiones falsas en la escalada de "nunca se calla sola", con su salida de emergencia de 3 s.

---

# Segunda pasada (única revisión adicional permitida)

## Estado de los revisores

| Revisor | Estado |
| --- | --- |
| `egm-zoom-out` | completado |
| `egm-inventive-catalyst` (modo REVIEW) | completado |

## Hallazgos de la primera pasada

| # | Estado |
| --- | --- |
| 1 Diseño activo antes del desbloqueo | Resuelto |
| 2 Alarmas borradas que sonaban | Resuelto |
| 3 Dirección de dependencias | Resuelto en el papel, roto en detalles (ver N1) → corregido |
| 4 Prueba de arquitectura | Resuelto |
| 5 "Apagado hasta…" | Cerrado por decisión del autor (alternativa K) |
| 6 Detectar alarmas que no sonaron | Parcial (ver N3) → corregido |
| 7 Error dentro de un juego | Resuelto en la promesa; ampliado con el vigilante (ver C1) |
| 8 Varias sesiones a la vez | Resuelto |
| 9 Permiso de batería y tabla de marcas | Resuelto según la decisión del autor (alternativa M) |
| 10 Multibinding | Resuelto |
| 11 Copia de seguridad | Detección de restauración fallaba (ver N2) → corregido |
| 12 Aviso de volumen bajo | Resuelto |
| 13 `getNextAlarmClock()` | Resuelto |
| 14 Tipo de servicio en primer plano | Resuelto |
| 15 Detalles | Casi todo resuelto; quedan reglas repetidas en los archivos 20 y 23 (aceptado: manda el plan técnico, según CLAUDE.md) |

## Hallazgos nuevos y cómo se corrigieron

| # | Severidad | Hallazgo | Corrección aplicada |
| --- | --- | --- | --- |
| C1 | Importante | Si un juego falla mientras suena, la alarma queda en silencio y nada lo detecta | **Vigilante:** alarma de respaldo con `setExactAndAllowWhileIdle` al fin del tiempo del juego + 5 s. Si la sesión sigue en `RINGING` sin servicio, vuelve a sonar con `hold`. Pruebas en los archivos 50 y 52, y prueba manual 13. (Se descartó el botón de apagar en la notificación: sería otra forma de esquivar el juego.) |
| N1 | Importante | El motor llamaba a `platform` y `platform` a `ui`, rompiendo D1 | Nueva interfaz `RingOutput` en el motor (sonido y notificación "no sonó"), implementada por `AndroidRingOutput`; `RingActivity` se abre con la acción `com.app.alarmsets.action.RING` |
| N2 | Importante | La marca de instalación se copiaba en la nube, así que nunca detectaba una restauración | Marca como archivo en `noBackupFilesDir`; restauración = falta la marca y la base de datos no está vacía |
| N3 | Importante | Detectar "no sonó" con el registro de 500 entradas daba falsos avisos | Detección con `scheduled_ids` (`at`, `firedAt`); se ignoran cambios manuales de hora y alarmas anteriores al último arranque; el registro queda solo para diagnóstico |
| N4 | Menor | La alternativa G seguía diciendo "revisiones de código" | Ahora dice `ArchitectureTest` |
| N5 | Menor | Faltaba `ScheduledIdDao` | Agregado |
| N6 | Menor | Contradicción sobre nombres de marca en la tabla de batería | Pueden estar en nombres de paquete técnicos, nunca en la interfaz |
| N7 | Menor | `nextSystemAlarmIsOurs()` ensanchaba la interfaz del motor | Movido a `HealthCheck` |
| N8 | Menor | No se decía qué hora gana entre posponer y el próximo disparo | Gana la más temprana |
| N9 | Menor | "La alarma más reciente" sin orden definido | La de `id` más alto |
| C2 | Menor | La alternativa G contradecía D1 | Igual que N4 |

**Estado:** el límite de una revisión adicional está alcanzado. Todos los hallazgos de la segunda pasada se corrigieron en el documento; no quedan bloqueantes ni importantes abiertos.
