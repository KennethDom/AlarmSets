# AlarmSets: alarmas en grupos con juegos para apagarlas

*   **Autor:** KennethDom
*   **Estado:** Propuesto
*   **Fecha:** 2026-11-30

--------------------------------------------------------------------------------

## Visión general

AlarmSets es una app de alarmas para Android (Kotlin, Jetpack Compose y Material 3; funciona desde Android 7, minSdk 24, y apunta a la versión más reciente, targetSdk 37). Se publicará en Google Play. Funciona sin internet y no tiene cuentas, anuncios ni pagos.

La idea central: las alarmas viven en **grupos** con un interruptor manual (Escuela, Trabajo, Fin de semana). Así la lista principal es corta y encender o apagar muchas alarmas es un solo toque. Para apagar una alarma hay que resolver un **minijuego** de dificultad configurable. La alarma no se calla porque el usuario no responda, pero siempre tiene una salida de emergencia. Los **diseños** propios cambian los colores, la tipografía, las formas y algunas piezas de pantalla.

**Estado actual del proyecto:** hoy el repositorio es la plantilla vacía de Android Studio para Compose: `MainActivity` con una pantalla de ejemplo, el tema en `ui/theme/`, dos pruebas de ejemplo (`ExampleUnitTest` y `ExampleInstrumentedTest`) y un catálogo de versiones sin Room, Hilt ni las demás librerías. No hay nada de alarmas que reutilizar. Todo lo de este documento es nuevo.

**Documentos relacionados:** el brainstorm original con todas las decisiones del autor está en [`../../concepts_brief.md`](../../concepts_brief.md), y los reportes de revisión en la raíz del repositorio (`zoom_out_report.md`, `comprehension_report.md`, `goldfish_review_report.md`). Este documento copia lo necesario, así que se puede leer sin ellos.

## El problema

Las apps de reloj que trae el teléfono muestran todas las alarmas en una sola lista. Quien pone muchas alarmas seguidas (6:00, 6:05, 6:10 … 6:30) termina con una lista larga. Para encender una alarma de las 17:00 hay que bajar mucho. Y para dejar de despertarse el fin de semana hay que apagar las alarmas una por una, y el lunes volver a encenderlas una por una.

Además, quien tiene el sueño pesado apaga la alarma medio dormido sin darse cuenta.

**Solución:**
1. Grupos con un interruptor que controla todas sus alarmas.
2. Un asistente que crea muchas alarmas de una vez a partir de un rango ("de 6:00 a 6:30, cada 5 min").
3. Juegos configurables para apagar la alarma; el gesto por defecto es el más fácil.
4. Una regla de tiempo que evita tanto quedarse atrapado como que la alarma se calle porque el usuario no responde.

**Lo que este diseño admite que no resuelve:**
- Si el usuario **olvida encender un grupo** (por ejemplo "Escuela" el lunes), no sonará. El autor eligió control manual. Este diseño solo lo mitiga mostrando la próxima alarma en la pantalla principal.
- Algunas marcas de teléfonos pueden **matar la app para ahorrar batería**. Ninguna app lo evita al 100 %. Este diseño pide la exclusión del ahorro de batería y ofrece una alarma de prueba. Además, **detecta** una alarma que debió sonar y no sonó, pero solo **la próxima vez que se abre la app o se reinicia el teléfono**, y entonces avisa con una notificación. No evita que esa alarma se pierda.

## Metas

1. **Las alarmas suenan a la hora exacta**:
   - con la pantalla bloqueada y en modo de ahorro de energía (Doze);
   - después de reiniciar el teléfono, incluso antes del primer desbloqueo;
   - tras cambios de hora o de zona horaria;
   - tras actualizar la app.
2. **1 toque** para encender o apagar un grupo desde la pantalla principal.
3. **Máximo 3 toques** para crear una alarma dentro de un grupo, desde la pantalla principal: **"+" en el encabezado del grupo → selector de hora (TimePicker de Material 3: un gesto para la hora y otro para los minutos) → Guardar**. El selector cuenta como un paso. El grupo ya viene elegido y el resto usa los valores por defecto (días copiados, juego, dificultad, posponer y tono).
4. **Crear de 2 a 50 alarmas de una vez** con el asistente de rango al crear un grupo. El rango es opcional.
5. **Que se vea qué va a sonar:**
   - cada tarjeta de grupo de la pantalla principal dice su siguiente alarma ("Siguiente: mañana a las 6:30 a. m.") o "Apagado" (decisión del autor del 30-11-2026: sin el banner "Próxima alarma");
   - cada alarma que no sonará porque su grupo está apagado se ve atenuada y con el motivo.
6. **4 juegos para apagar la alarma** (matemáticas, gato —es decir tres en raya o tic-tac-toe—, mantener presionado y globos), con 3 dificultades, más el gesto del diseño activo, que no tiene dificultad.
7. **La alarma no se calla porque el usuario no responda.** Al acabarse el tiempo del juego, sube el volumen y baja la dificultad, hasta llegar a una salida de emergencia: mantener presionado 3 s. Las únicas excepciones son un **fallo** de la app (unos segundos de silencio) y un **cierre forzado** (ver "Riesgos y mitigaciones").
8. **Entre 2 y 3 diseños** al lanzar, elegibles al inicio y cambiables después.
9. **La app pasa la revisión de Google Play** como app de alarmas:
   - permisos de alarma exacta y de pantalla completa declarados;
   - tipo de servicio en primer plano declarado y exclusión del ahorro de batería justificada;
   - formulario de seguridad de datos con "no se recopilan datos";
   - sin nombres de otras marcas.

## Fuera de alcance

- Cuentas de usuario, sincronización en la nube, internet, anuncios y pagos.
- Grupos que se activan solos según el día. El autor eligió control manual.
- Más de 3 diseños en la primera versión.
- Widgets de pantalla de inicio, Wear OS, alarmas por ubicación y alarmas con música de Spotify u otros servicios.
- Estadísticas de sueño.
- Juegos que usen la cámara o sensores (escanear código QR, sacudir el teléfono). Podrían llegar en una versión futura.

## Requisitos no funcionales

- **Privacidad:** no se recopila ni se envía ningún dato. El registro de eventos se queda en el teléfono y solo sale si el usuario lo exporta a mano. Formulario de seguridad de datos de Play: "no se recopilan datos".
- **Fiabilidad:** que la alarma suene a la hora es más importante que cualquier otra función. Ningún cambio de diseño ni de juego puede tocar `engine/` o `platform/` sin pruebas de esas carpetas.
- **Actualizaciones:** Play no permite volver a una versión anterior. Un error solo se corrige publicando otra versión. Por eso las migraciones de la base de datos se prueban y nunca se usa `fallbackToDestructiveMigration`.
- **Copia de seguridad:** se copian las alarmas, los grupos y los ajustes (dominios `device_database` y `device_sharedpref`/`device_file`, con reglas para Android 7-11 en `backup_rules.xml` y para Android 12 o más en `data_extraction_rules.xml`). Al detectar una restauración se borran las sesiones, `scheduled_ids` y el registro, se reconcilia y se repite la parte de permisos del primer uso. **Limitación:** tras restaurar, nada suena hasta abrir la app por primera vez.

## Recorridos clave del usuario

### Recorrido 1: Primer uso
*   **Dado** que el usuario abre la app por primera vez,
*   **cuando** elige su uso ("Estudiante") y un diseño, y concede los permisos (notificaciones, pantalla completa y exclusión del ahorro de batería),
*   **entonces** la app aplica el diseño y muestra el estado de permisos en verde. No crea grupos ni pregunta cómo apagar la alarma (decisión del autor, 2026-12-03): el usuario agrega sus grupos y alarmas después, y las alarmas nuevas usan el gesto del diseño. Si algún permiso se niega, aparece un aviso en la pantalla principal explicando qué no funcionará.

### Recorrido 2: Crear un grupo con un rango
*   **Dado** que el usuario está en la pantalla principal,
*   **cuando** crea el grupo "Trabajo", indica de 6:00 a 6:30 cada 5 min, de lunes a viernes, con el juego de matemáticas en dificultad normal, y toca "Crear",
*   **entonces** el grupo aparece con 7 alarmas (6:00, 6:05 … 6:30) en lista vertical, cada una editable. Si alguna coincide en hora **y** día con una alarma encendida de otro grupo encendido, la app avisa antes de crearlas y deja continuar o cancelar.

### Recorrido 3: Fin de semana
*   **Dado** que "Escuela" (de lunes a viernes) y "Fin de semana" (sábado y domingo) existen,
*   **cuando** el usuario apaga "Escuela" con un toque y enciende "Fin de semana" con otro,
*   **entonces** ninguna alarma de "Escuela" suena: las que estaban pospuestas se cancelan. Las de "Fin de semana" quedan programadas. La pantalla principal muestra la próxima alarma real.

### Recorrido 4: Apagar la alarma con un juego
*   **Dado** que una alarma con el juego de matemáticas en dificultad difícil empieza a sonar con el teléfono bloqueado,
*   **cuando** aparece la pantalla completa con el contador de 60 s y el usuario resuelve las 3 operaciones,
*   **entonces** la alarma se apaga y, si es repetitiva, se programa la siguiente.

### Recorrido 5: El usuario no responde
*   **Dado** que una alarma suena y el usuario no toca el teléfono,
*   **cuando** se acaba el tiempo del juego,
*   **entonces** la alarma sigue sonando: sube el volumen (40 % → 70 % → 100 %) y el juego baja un nivel (difícil → normal → fácil). Luego queda "mantener presionado 3 s". Si el juego es el gesto del diseño, el gesto se repite con más volumen y, si se acaba el tiempo 2 veces, también queda "mantener presionado 3 s". La alarma no se calla por falta de respuesta.

### Recorrido 6: Posponer
*   **Dado** que una alarma suena y permite posponer 3 veces cada 5 min,
*   **cuando** el usuario toca "Posponer",
*   **entonces** se calla y vuelve a sonar en 5 min. Después de la tercera vez el botón de posponer desaparece y solo queda resolver el juego.

### Recorrido 7: Borrar un grupo
*   **Dado** que el grupo "Escuela" tiene 7 alarmas,
*   **cuando** el usuario lo borra,
*   **entonces** aparece "¿Seguro? Se borrarán el grupo Escuela y sus 7 alarmas". Al confirmar, se borran y se cancelan todas. Al cancelar, no pasa nada.

### Recorrido 8: El teléfono se reinicia
*   **Dado** que hay alarmas programadas,
*   **cuando** el teléfono se reinicia y el usuario no lo desbloquea,
*   **entonces** las alarmas vuelven a programarse solas y suenan a su hora.

## Plan técnico (arquitectura)

### Panorama

```text
 ┌──────────────────────── UI (Jetpack Compose) ─────────────────────────┐
 │ Inicio (grupos) · Editor de alarma · Asistente de grupo · Ajustes     │
 │ Primer uso · Estado de permisos · Pantalla de alarma sonando + juego  │
 └──────────────┬─────────────────────────────────────────┬──────────────┘
                │ ViewModels                              │ (lee el diseño activo)
                ▼                                         ▼
 ┌─────────────────────────────┐          ┌──────────────────────────────┐
 │ Repositorio de alarmas      │          │ Diseños (DesignSpec)         │
 │  - crear/editar/borrar      │          │ Juegos (registro de juegos)  │
 │  - aviso de choques         │          └──────────────────────────────┘
 └──────────────┬──────────────┘
                │ todo cambio termina llamando a ▼
 ┌─────────────────────────────┐   lee    ┌──────────────────────────────┐
 │ Reconciliador               │◄─────────│ Base de datos Room           │
 │  calcula "qué debe sonar"   │          │ (almacenamiento direct-boot) │
 │  y reprograma TODO          │          └──────────────────────────────┘
 │ también lo llaman: reinicio,│
 │ cambio de hora/zona, actua- │
 │ lización, abrir la app      │
 └──────────────┬──────────────┘
                ▼
 ┌─────────────────────────────┐  a la hora   ┌──────────────────────────┐
 │ Programador de plataforma   │─────────────►│ Receptor de alarma       │
 │  AlarmManager.setAlarmClock │              │  → Servicio "sonando"    │
 └─────────────────────────────┘              │    (primer plano, sonido)│
                                              │  → Pantalla completa     │
                                              │    con el juego          │
                                              └──────────────────────────┘
```

El motor de la alarma (reconciliador, programador, receptor y servicio que suena) **no depende de los diseños ni de los juegos**.

**Un solo respaldo:** cuando algo falla en la pantalla que suena, la sesión pasa al estado `EMERGENCY_HOLD`, es decir "mantener presionado 3 s" sin límite de tiempo y con el volumen al 100 %. Es la misma salida de emergencia de la regla 5. Se usa en dos casos:
- el id del juego no existe en el registro;
- el vigilante detecta que la app se cerró mientras sonaba (abajo).

Si el id del **diseño** no existe, se usa el diseño base, con su gesto "deslizar". Ese es un caso aparte, porque el diseño sí tiene respaldo propio.

**Si un juego falla mientras corre:** Compose no permite atrapar el error. La app entera se cierra por el **fallo**, y con ella el servicio que suena. Tres protecciones:
1. Pruebas de lógica pura de cada juego, más la prueba manual de cada juego en cada dificultad.
2. **Manejador de fallos:** `AlarmSetsApp` instala `Thread.setDefaultUncaughtExceptionHandler`. Justo antes de que la app se cierre por un fallo, si hay una sesión en `RINGING` o `EMERGENCY_HOLD`, programa el vigilante para dentro de 2 s y deja seguir el cierre normal. En el caso común, el silencio dura unos 2-5 s.
3. **Vigilante:** mientras una sesión está en `RINGING` o `EMERGENCY_HOLD`, siempre hay en Android una alarma de respaldo.
   - **Cómo se programa:** con `setAlarmClock`. No se usa `setExactAndAllowWhileIdle` porque Android lo limita (como mucho una vez por minuto, y hasta cada 15 min en reposo profundo; alternativa O). `setAlarmClock` no tiene ese límite y despierta al teléfono. Su hora aparece por un momento como "próxima alarma" del sistema; la pantalla de estado la ignora. Usa el código `-alarmId` solo para no chocar con el `PendingIntent` de la alarma normal. Su `Intent` lleva la acción `com.app.alarmsets.action.WATCHDOG` y el extra `alarmId`; la alarma normal lleva `com.app.alarmsets.action.FIRE`. `AlarmReceiver` los distingue por la acción.
   - **Cuándo se dispara:** **cada 10 s** mientras dure la sesión. Cada disparo programa el siguiente.
   - **¿Sigue vivo el servicio?** La app tiene un solo proceso, así que el vigilante y `RingingService` comparten memoria: `RingingService.activeAlarmId` dice qué alarma suena ahora. Si la app se cerró por un fallo, el proceso murió y ese valor vuelve vacío; entonces "no hay servicio vivo". Así no hace falta escribir una señal de vida en la base de datos (decisión de la fase 1, más simple que la señal de vida de la revisión).
   - **Silencio máximo tras un fallo:** si el manejador de fallos no alcanza a correr, hasta 10 s (el siguiente disparo del vigilante). Es un **riesgo aceptado**: la alarma vuelve a sonar sola.
   - **Fallo contra cierre forzado:** este mecanismo cubre un **fallo** de la app, que no borra las alarmas registradas en Android. Si el usuario o el sistema hace un **cierre forzado** de la app (por ejemplo, el ahorro de batería de algunas marcas), Android sí borra todas sus alarmas, incluido el vigilante. Ese caso lo cubre la detección de "no sonó" de la regla 8.
   - **Qué hace:** al dispararse, `AlarmReceiver` llama a `RingSessionController.onWatchdog`. Si no hay servicio vivo, el controlador pasa la sesión a `EMERGENCY_HOLD`, vuelve a iniciar el sonido con `RingOutput`, anota "falló" y reprograma el vigilante. Si el servicio está vivo, solo reprograma el vigilante.

Si el respaldo también fallara, el vigilante lo vuelve a intentar cada 10 s. Para que eso no ocurra, la pantalla de `EMERGENCY_HOLD` es **mínima y fija**: no usa piezas del diseño ni código de `games/`. Aislar la pantalla que suena en otro proceso queda fuera de alcance (alternativa P).

**Dirección de dependencias:** `ui → data → engine ← platform`. El motor define tres interfaces pequeñas:
- `AlarmStore` (leer y escribir alarmas, grupos, sesiones e ids programados), que implementa `data/`;
- `AlarmScheduler` (programar y cancelar alarmas y vigilantes en Android), que implementa `platform/`;
- `RingOutput` (iniciar y detener el sonido, cambiar el volumen, avisar "no sonó"), que implementa `platform/`.

`platform/` abre la pantalla que suena con un `ComponentName` explícito, armado con el nombre de la clase como texto (`"com.app.alarmsets.ui.ring.RingActivity"`), sin importar `ui/`. Así no hace falta exportar nada: `AlarmReceiver`, `RingingService` y `RingActivity` quedan con `exported=false`. El motor no importa Room ni clases de Android, así que sus pruebas usan objetos falsos simples, sin Robolectric. `engine/` y `platform/` nunca importan `ui/`, `games/` ni `designs/`.

**Almacenamiento antes del primer desbloqueo:** todo lo que necesita el camino de la alarma (la base de datos y el `designId` del diseño activo) vive en **almacenamiento protegido del dispositivo**. El id del gesto no se guarda: se obtiene en el código a partir del `designId`, consultando el registro de diseños. Nada en `engine/`, `platform/`, la pantalla que suena, `AlarmSetsApp` ni lo que Hilt crea para los receptores y servicios usa el almacenamiento normal, que está cifrado hasta el primer desbloqueo: ni DataStore normal, ni `filesDir`, ni WorkManager con su configuración por defecto. Los tonos del sistema tampoco están garantizados antes del primer desbloqueo (ver D4).

**Orden de las operaciones (concurrencia):** hay un único punto de orden. `reconcile()` y todas las transiciones de `RingSessionController` comparten un único `Mutex` (`EngineLock`) y cada una corre dentro de una transacción de Room. Se usa un `Mutex` y no un hilo único porque las funciones `suspend` sueltan el hilo mientras esperan, y otra operación podría colarse. Así dos eventos a la vez (por ejemplo, un disparo y el usuario apagando el grupo) nunca se pisan. Los receptores usan `goAsync()` para terminar su trabajo. El servicio solo escribe la columna `timerEndsAt` (cuándo se acaba el tiempo del juego), fuera del candado, porque nada más la escribe.

### Datos (Room)

**Grupo**: `id`, `nombre` (texto que escribió el usuario), `encendido`, `creadoEn`. Los grupos se muestran en orden de creación; en la primera versión no se pueden reordenar.

**Alarma**:
- `id`
- `grupoId` (puede ser nulo = sin grupo; si se borra el grupo, se borran sus alarmas)
- `hora`, `minuto`
- `dias`: máscara de 7 bits (L…D); 0 = suena una sola vez
- `encendida`, `etiqueta`
- `juegoId`: texto estable, por ejemplo `"math"`, `"tictactoe"`, `"hold"`, `"balloons"` o `"design_default"`
- `dificultad`: `"easy"`, `"normal"` o `"hard"`
- `posponerMinutos` (5, 10, 15 o 30)
- `posponerMax` (3 o 5)
- `tono`, `vibrar`

**SesiónDeSonido**: **una fila por cada alarma activa**, es decir sonando, en fila o pospuesta. Puede haber varias a la vez.
- `alarmId`, `state`: `RINGING`, `QUEUED`, `SNOOZED` o `EMERGENCY_HOLD`. Estos son **los únicos estados**. Una alarma apagada no tiene estado: su fila se borra.
- `snoozeCount`, `timeoutCount` (cuántas veces se acabó el tiempo en esta vuelta), `currentDifficulty`
- `nextFireAt`, `queuedAt`, `startedAt` (hora del reloj en que empezó a sonar, para la regla 9), `timerEndsAt` (cuándo se acaba el tiempo del juego, en `elapsedRealtime`; lo escribe el servicio y lo muestra la pantalla)

El volumen no se guarda: sale de `timeoutCount` (regla 5).

Se guarda en disco para que sobreviva si Android cierra la app o si el teléfono se reinicia. Qué pasa con cada estado al reiniciar el teléfono está en la regla 9. `RingingService` controla el temporizador del juego con `elapsedRealtime` y `RingActivity` solo muestra el estado. Así el tiempo sigue corriendo aunque no haya pantalla visible, por ejemplo cuando falta el permiso de pantalla completa.

**Registro de eventos**: programada, cancelada, sonó, se mostró, pospuesta, apagada, se acabó el tiempo, falló, no sonó. Cada entrada guarda el motivo y el estado de los permisos en ese momento. Se conservan como máximo 500 entradas y nunca salen del teléfono.

**Ajustes** (DataStore creado desde `createDeviceProtectedStorageContext()`, para poder leerse antes del primer desbloqueo): `designId`, `purpose`, `onboardingDone`, `lowVolumeWarningDismissed`.

**Reglas de los datos:**
- **Nombres:** en el código, la base de datos y los ajustes, todos los identificadores van **en inglés** (`groupId`, `enabled`, `dismissGameId`). Los nombres en español de este documento son solo para explicar.
- Los juegos, dificultades y diseños se guardan como **textos estables**, nunca como números de posición. Así agregar o quitar uno no rompe datos viejos.
- **Los días por defecto** de una alarma nueva salen de una consulta: los días de la alarma con el `id` más alto del mismo grupo, es decir la creada más recientemente. Para una alarma sin grupo, la de `id` más alto entre las alarmas sin grupo. Si no hay ninguna, lunes a viernes. No se guardan aparte.
- **Marca de instalación:** un archivo vacío en `noBackupFilesDir` del almacenamiento protegido, que nunca se copia en la nube. Si falta y la base de datos no está vacía, es que se restauró una copia.
- **Tope:** como máximo 200 alarmas en total, porque Android permite unas 500 alarmas programadas por app. Al llegar al tope, los botones de crear se desactivan con un aviso.
- Migraciones de base de datos desde la versión 1. **Nunca** se borran datos al actualizar.

### Reglas del motor

1. **¿Debe sonar?** `alarma.encendida Y (sin grupo O grupo.encendido)`. Esta regla vive en **una sola función**.
2. **Próximo disparo:** se calcula con `java.time` y la zona horaria actual. Requiere "desugaring" para que funcione en Android 7.
   - Si la hora no existe por el cambio de horario de verano, suena en el primer minuto válido.
   - Si la hora se repite, suena solo la primera vez.
3. **Reconciliador:** cada vez que algo cambia, recalcula todas las alarmas que deben sonar y las vuelve a programar desde cero. Cada alarma tiene un código fijo, así que volver a correrlo no duplica nada.
   - **Alarmas borradas:** el reconciliador guarda cada id que programó junto con su hora (tabla `scheduled_ids`: `alarmId`, `at`, `firedAt`). En cada pasada cancela en Android los ids que ya no deben sonar, **incluidas las alarmas borradas**, que ya no están en la base de datos. No toca los códigos de los vigilantes.
   - **Alarma pospuesta:** comparte el código con su próximo disparo normal. Se programa la hora **más temprana** entre `nextFireAt` de la sesión y el próximo disparo normal.
   - **Doble seguro:** al llegar la hora, `AlarmReceiver` vuelve a leer la alarma de la base de datos y comprueba `shouldRing`. Si la alarma no existe o no debe sonar, no hace nada y anota "cancelada" en el registro.
   - **Permiso de alarma exacta revocado (Android 12):** si programar lanza `SecurityException`, se atrapa, se anota "falló" y la pantalla de estado y el aviso de la pantalla principal se ponen en rojo.

   Lo disparan:
   - cualquier cambio en alarmas o grupos;
   - el reinicio del teléfono (también antes del primer desbloqueo);
   - un cambio de hora o de zona horaria;
   - una actualización de la app;
   - un cambio en el permiso de alarmas exactas;
   - abrir la app.
4. **Aviso de choques:** hay choque si otra alarma que debe sonar tiene la **misma hora y minuto** y comparte al menos un día, y además está en **otro grupo**, o las dos están **sin grupo**. Dos alarmas del mismo grupo no se avisan, porque el usuario las ve juntas. Una alarma de una sola vez cuenta solo para el día en que va a sonar.
   - **Al crear o editar una alarma, o al usar el asistente de rango:** aparece un diálogo con "Continuar" o "Cancelar" antes de guardar.
   - **Al encender un grupo:** el grupo **se enciende de inmediato**, así que la meta de 1 toque se mantiene. Abajo aparece un aviso breve: "2 alarmas coinciden con Trabajo", con el botón "Ver".
5. **Alarma sonando:**
   - **Tiempo del juego:** 30 s en fácil, 45 s en normal y 60 s en difícil; 30 s para el gesto del diseño. Se mide con el reloj interno del sistema, que no cambia aunque cambie la hora del teléfono.
   - **Volumen:** depende de **cuántas veces se acabó el tiempo** (`timeoutCount`), no de la dificultad. Empieza al 40 % del volumen de alarma del usuario, pasa al 70 % la primera vez que se acaba el tiempo y al 100 % la segunda; de ahí no baja. En `EMERGENCY_HOLD` siempre está al 100 %.
   - **Si se acaba el tiempo** con un juego que tiene dificultad: sube el volumen, baja la dificultad un nivel y empieza un juego nuevo. Si ya estaba en fácil, pasa a `EMERGENCY_HOLD` (mantener presionado 3 s, sin límite de tiempo).
   - **Si se acaba el tiempo con el gesto del diseño** (no tiene dificultad): sube el volumen y el gesto vuelve a empezar. Si se acaba **2 veces**, pasa a `EMERGENCY_HOLD`, igual que los demás juegos. Así un gesto que no funciona en un teléfono (un error del detector o un usuario de TalkBack) nunca deja la alarma sin salida (decisión del autor).
   - **Posponer** es un botón aparte. Cuando se agotan las veces permitidas, el botón desaparece. **Al volver a sonar tras posponer**, `timeoutCount` vuelve a 0 (volumen al 40 %) y la dificultad vuelve a la original de la alarma. En `EMERGENCY_HOLD` también se puede posponer si quedan veces (decisión del autor).
   - **Si el usuario apaga la alarma o su grupo** mientras suena o está pospuesta, la sesión se cancela. Por eso quien desbloquea el teléfono y abre la app puede callar la alarma sin jugar: es un **riesgo aceptado por el autor** (alternativa S).
   - **Durante una llamada:** la alarma solo vibra y muestra la pantalla, sin sonido, y el tiempo del juego no corre. Al colgar, suena normal (decisión del autor).
   - **Con TalkBack activo:** cualquier juego que no sea "mantener presionado" se cambia por "mantener presionado" con la misma dificultad (normal si era el gesto del diseño), porque es el único que se puede usar con lector de pantalla (decisión del autor).
6. **Dos alarmas a la vez:** la segunda se guarda con estado `QUEUED`. Como la fila está en disco, no se pierde si Android cierra la app. **Cualquier salida** de `RINGING` o `EMERGENCY_HOLD` hace sonar la sesión `QUEUED` más antigua (por `queuedAt`): apagarla con el juego, posponerla, apagar la alarma o apagar su grupo.
7. **Alarmas de una sola vez:** después de apagarla, la alarma queda apagada pero no se borra.
8. **Detectar alarmas que no sonaron:** se usa `scheduled_ids`, no el registro de eventos.
   - `AlarmReceiver` marca `firedAt` al llegar el disparo.
   - Es **lo primero** que hace cada `reconcile()`, antes de reprogramar. Una alarma cuenta como perdida si su fila tiene `at` de hace más de 2 minutos y `firedAt` vacío.
   - **No es inmediato:** una alarma perdida se detecta la próxima vez que corre `reconcile()`, es decir al abrir la app, al reiniciar el teléfono o con cualquier otro cambio.
   - **Por qué una alarma editada o cancelada no cuenta como perdida:** cuando el usuario edita o apaga una alarma, ese cambio dispara un `reconcile()`. En ese momento la hora vieja todavía está en el futuro, así que no se marca como perdida, y el reconciliador reemplaza su fila por la hora nueva o la borra. La hora vieja nunca llega a quedar "pasada sin disparo".
   - **Se ignora** si el motivo de la llamada es `TIME_CHANGED` (así se llaman juntos `TIME_SET` y `TIMEZONE_CHANGED`, es decir un cambio manual de la hora o de la zona), o si `at` es anterior al último arranque del teléfono (estaba apagado, no es culpa del ahorro de batería).
   - Si hay alguna, se anota "no sonó" y `RingOutput` envía **una notificación** por el canal "Estado": "Tu alarma de las 6:00 no sonó. Toca para ver cómo evitarlo". Al tocarla se abre la pantalla de estado con la guía de batería.
   - No hay banner en la pantalla principal (decisión del autor).
   - Cada alarma perdida se notifica una sola vez.
   - El registro de eventos queda solo para diagnóstico. El reconciliador anota "programada" solo cuando la hora de una alarma cambia, no en cada pasada.
9. **Al reiniciar el teléfono** (`BOOT` o `LOCKED_BOOT`), Android borra todas las alarmas programadas, también los vigilantes. Antes de reconciliar, `RingSessionController.onBoot` revisa cada sesión guardada:
   - **`RINGING` o `EMERGENCY_HOLD`:** la alarma estaba sonando cuando se apagó el teléfono. Si empezó a sonar (`startedAt`) hace **menos de 2 horas**, vuelve a sonar de inmediato en el mismo estado y se reprograma el vigilante.
   - **`SNOOZED`:** si `nextFireAt` ya pasó hace menos de 2 horas, suena de inmediato; si todavía no llega, el reconciliador la programa a esa hora.
   - **Más de 2 horas** (por ejemplo, la batería murió a las 6:01 y el teléfono se enciende a las 14:00): la sesión se borra, se anota "no sonó" y llega la notificación "Tu alarma de las 6:00 no sonó" (decisión del autor).
   - **`QUEUED`:** sigue en fila y suena cuando termine la que está sonando. Si ninguna está sonando, pasa a `RINGING`.
   - **Si hay varias que deberían sonar a la vez** (por ejemplo, una que sonaba y dos pospuestas ya vencidas): solo una suena y las demás pasan a `QUEUED`. El orden es: primero la que estaba en `RINGING` o `EMERGENCY_HOLD`, después las pospuestas vencidas de la más antigua a la más reciente (`nextFireAt`) y al final las que ya estaban en `QUEUED` (`queuedAt`).

   Después se ejecuta `reconcile()` normalmente.

   **Cómo vuelve a sonar tras el reinicio:** con el tipo de servicio `systemExempted`, el receptor de arranque inicia `RingingService` directamente. Si hubiera que usar `mediaPlayback`, Android 15 o más no deja iniciarlo desde `BOOT_COMPLETED`; en ese caso el receptor programa una `setAlarmClock` para dentro de 5 s y el servicio arranca desde ese disparo.

### Juegos

Todos los juegos cumplen la misma interfaz: `id`, las dificultades que soporta y la pantalla del juego, que recibe un aviso "resuelto".
- La lógica es **Kotlin puro**: el generador de operaciones, la IA del gato y la aparición de los globos. Se puede probar sin teléfono y usa un generador de azar controlable en las pruebas.
- Las dificultades están en una **tabla de datos por juego** (abajo).
- Todos los botones y objetivos miden al menos 48dp.

| Juego | Fácil | Normal | Difícil |
|---|---|---|---|
| **Matemáticas** (solo sumas y restas, máximo 2 números por operación) | 1 operación, números de 1 dígito (7 − 1) | 2 operaciones seguidas, números de 2 dígitos (17 + 12) | 3 operaciones seguidas, 2 dígitos con llevada o préstamo (38 + 47, 52 − 18) |
| **Gato** (tres en raya / tic-tac-toe) | La IA juega en una casilla al azar | La IA bloquea el 50 % de las veces | La IA bloquea el 85 % de las veces |
| **Mantener presionado** | 5 s | 10 s | 15 s |
| **Globos** | Reventar 3 | Reventar 6 | Reventar 10, más rápidos |
| **Gesto del diseño** | **No tiene dificultad:** un solo gesto en los tres casos (decisión del autor) | igual | igual |

- **Matemáticas:** "2 o 3 operaciones seguidas" significa 2 o 3 problemas separados, uno tras otro, no una sola expresión encadenada. Resultado nunca negativo, sin +0 ni −0, respuesta con teclado numérico. Si la respuesta está mal, se borra y se intenta de nuevo la misma operación.
- **Gato:**
  - El usuario juega primero, con O; la IA juega con X (decisión del autor del 01-12-2026).
  - **"Bloquear"** significa que, si el usuario tiene dos en línea con la tercera casilla libre, la IA juega en esa casilla. Cuando no bloquea (por el porcentaje), o no hay nada que bloquear, juega en una casilla libre al azar.
  - **La IA nunca completa su propia línea**, así que el usuario nunca pierde.
  - Si hay empate, empieza otra partida. **Después de 2 empates seguidos, la siguiente partida baja un nivel de dificultad** (difícil → normal → fácil).
  - La bajada de nivel tras 2 empates es **interna del juego**: no cambia `currentDifficulty` de la sesión. Si además se acaba el tiempo, manda la regla 5: la sesión baja un nivel y el gato empieza de nuevo en ese nivel.
  - Que el usuario siempre pueda ganar significa ganar en alguna de esas partidas antes de que se acabe el tiempo.
- **Mantener presionado:** si se suelta antes de tiempo, el progreso vuelve a cero y el teléfono vibra.
- **Globos:** respetan la opción del sistema "reducir movimiento".
- **Gesto del diseño:**
  - Es un juego más del registro: un **único gesto sin dificultad** (por ejemplo, deslizar una vez), por decisión del autor. Al sonar se ignora la dificultad guardada en la alarma.
  - El valor `"design_default"` se resuelve **al sonar** con el `gestureGameId` del diseño activo.
  - Si su tiempo se acaba 2 veces, pasa a `EMERGENCY_HOLD` (regla 5).
  - Al cambiar de diseño, la app avisa que cambia el gesto y deja probarlo.
  - **Riesgo aceptado por el autor:** es el juego por defecto de toda alarma nueva y se puede hacer medio dormido. Quien quiera más esfuerzo elige otro juego en "Más opciones".
- **Dónde vive cada cosa:**
  - Los gestos son juegos y viven en `games/gestures/`, con ids `gesture_<nombre>`.
  - `designs/` solo guarda el **texto** del id de su gesto, nunca la clase.
  - `games/` y `designs/` no se importan entre sí; `ui/` usa los dos.
- **Agregar un juego nuevo** = un archivo nuevo más una línea en el `mapOf(...)` del registro.

### Diseños

Un diseño (`DesignSpec`) tiene tres partes:
- colores, tipografía y formas de Material 3;
- piezas de pantalla reemplazables: tarjeta de alarma, encabezado de grupo y marco de la pantalla que suena;
- el `id` de su gesto.

Las pantallas contienen la lógica; los diseños solo rellenan esas piezas. Si un diseño no trae alguna pieza, se usa la versión por defecto.

**Nombres de fabricantes:** no aparecen en **lo que ve el usuario**: textos de la app, nombres de diseños, ficha de la tienda y capturas. En el código solo pueden aparecer como nombres de paquete técnicos en la tabla de pantallas de batería de `BatteryOptimizationHelper`, nunca en la interfaz.

### Permisos y plataforma

Todo lo que depende de la versión de Android vive en **un solo lugar** (`platform/`: `PlatformAlarmScheduler`, `HealthCheck` y `RingingService`). No hay comprobaciones de versión repartidas por el código.

| Necesidad | Cómo |
|---|---|
| Alarma exacta | `setAlarmClock()` + `USE_EXACT_ALARM` (declarado en Play como app de alarmas); en Android 12 se usa `SCHEDULE_EXACT_ALARM` comprobando `canScheduleExactAlarms()` |
| Pantalla completa sobre el bloqueo | `USE_FULL_SCREEN_INTENT` (declaración en Play desde Android 14); si se niega, notificación con aviso de "permiso faltante" |
| Notificaciones | `POST_NOTIFICATIONS` (Android 13+). Sin él no aparece la pantalla que suena ni el aviso de alarmas que no sonaron, y así lo explica el primer uso |
| Sonar con la app cerrada | Servicio en primer plano de tipo **`systemExempted`**, permitido a apps con permiso de alarma exacta en Android 14+, + `WAKE_LOCK`. Antes de la fase 1 se verifica con la documentación actual; si no aplica, se usa `mediaPlayback`. En los dos casos se declara en Play Console (meta 9) |
| Reinicio antes del desbloqueo | Receptores `directBootAware`; base de datos **y ajustes** en almacenamiento protegido del dispositivo |
| Sonido | `AudioAttributes.USAGE_ALARM`, así suena con "No molestar" activo, mientras el usuario no haya bloqueado las alarmas en los ajustes de "No molestar" |
| Ahorro de batería | Se pide la exclusión con el permiso `REQUEST_IGNORE_BATTERY_OPTIMIZATIONS` en el primer uso (decisión del autor) y se ofrece el enlace a la pantalla de batería de la marca |

**Si la pantalla que suena no aparece** (sin permiso de notificaciones o de pantalla completa), **abrir la app mientras una alarma suena lleva directo a la pantalla que suena**.

**Riesgo aceptado por el autor:** Google Play solo permite `REQUEST_IGNORE_BATTERY_OPTIMIZATIONS` a ciertos tipos de app. Si la revisión lo rechaza, se reemplaza por abrir `Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS`, que no necesita permiso, y se vuelve a enviar. En el formulario de Play Console se justifica como app de alarmas que debe sonar a la hora exacta.

**Pantalla de estado (chequeo de salud):**
- cada permiso en verde o rojo, y el volumen de alarma bajo (≤ 20 %) como advertencia;
- la próxima alarma según Android (`getNextAlarmClock()`), comparada con la base de datos **solo si esa alarma es de AlarmSets** (se revisa el paquete de su `showIntent`, porque Android devuelve la próxima alarma de cualquier app); los vigilantes se ignoran;
- sin "Alarma de prueba" ni "Exportar registro": el autor los quitó de la app (30-11-2026); el registro de eventos sigue siendo interno.

Los permisos que faltan y el volumen bajo también aparecen en el aviso de la pantalla principal. El aviso de volumen tiene la opción "No volver a avisar".

### Decisiones del autor

- **D1 Estructura del proyecto:** **un solo módulo** (`app/`) con paquetes `engine/`, `data/`, `games/`, `designs/`, `ui/` y `platform/`, con la dirección de dependencias definida arriba. El compilador no impide romperla, así que lo hace una **prueba de arquitectura automática** con Konsist (`ArchitectureTest`). Corre con las pruebas unitarias y falla si `engine..` importa `data..`, `platform..`, `ui..`, `games..`, `designs..` o Android, o si `platform..` importa `ui..`, `games..` o `designs..`.
- **D2 Cómo se conectan las piezas:** **Hilt**, con KSP. Los registros de juegos y diseños son un `mapOf("math" to …, …)` simple, provisto por un solo `@Provides` en cada módulo; no se usa multibinding. El reloj (`Clock`) y el generador de azar (`Random`) se inyectan para poder reemplazarlos en las pruebas.
- **D3 Hasta dónde sube el volumen:** **hasta el volumen de alarma del usuario, nunca más.** Empieza al 40 % de ese volumen y sube por pasos (40 % → 70 % → 100 %) según cuántas veces se acabó el tiempo del juego, sea cual sea la dificultad (regla 5). La app nunca cambia el volumen del sistema. Si el volumen de alarma del usuario está muy bajo (≤ 20 %), la pantalla de estado lo muestra como advertencia.
- **D4 Tonos:** **solo los del sistema**, con el selector de Android (`RingtoneManager.ACTION_RINGTONE_PICKER`, tipo alarma). Si no se elige ninguno, se usa el tono de alarma por defecto del teléfono. Si el tono guardado ya no existe o falla al reproducirse, suena el tono por defecto; si ese también falla, se usa un tono de respaldo incluido en la app (un solo archivo corto, para que nunca haya silencio) y se anota en el registro de eventos. Antes del primer desbloqueo, el tono elegido puede no estar disponible; entonces suena el de respaldo. Es lo esperado y se prueba.

## Riesgos y mitigaciones

| Riesgo | Qué pasa | Mitigación |
|---|---|---|
| **Fallo** de la app mientras suena | Silencio de unos 2-5 s (hasta unos 10 s en el peor caso) | Manejador de fallos, vigilante y pantalla de `EMERGENCY_HOLD` mínima y fija |
| **Cierre forzado** (usuario o ahorro de batería de algunas marcas) | Android borra todas las alarmas; no suena | Exclusión del ahorro de batería, guía por marca, alarma de prueba y notificación "no sonó" en el siguiente `reconcile()` |
| Gesto por defecto demasiado fácil | Se apaga medio dormido | Aceptado por el autor; los demás juegos están en "Más opciones" |
| Callar la alarma desde la app sin jugar | Se apaga el interruptor mientras suena | Aceptado por el autor (alternativa S) |
| Google Play rechaza `REQUEST_IGNORE_BATTERY_OPTIMIZATIONS` | Rechazo de la versión | Cambiar a `ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS` y volver a enviar |
| Olvidar encender un grupo | No suena | "Próxima alarma" visible en la pantalla principal |
| Otra app intenta abrir componentes de AlarmSets | Alarmas o pantallas falsas | Todo con `exported=false`, salvo `SystemEventsReceiver`, que solo atiende acciones del sistema |
| Datos en almacenamiento protegido del dispositivo | No los protege el PIN del usuario | Solo se guardan horas, nombres de grupos y ajustes; nada sensible |
| El registro de eventos sale del teléfono | Privacidad | Solo se exporta por acción del usuario |
| Límites de Android (unas 500 alarmas por app) | Alarmas que no se programan | Tope de 200 alarmas; registro de 500 entradas; asistente de 50 alarmas por vez, en una sola transacción |
| Restaurar una copia en otro teléfono | Nada suena hasta abrir la app | Limitación declarada; el primer uso repite los permisos |


## Preguntas abiertas

- **Nombres y estilo de los 2 o 3 diseños:** se definirán con **unslop** en la fase 4 (ver "Orden de construcción", abajo). No bloquean la arquitectura.
- ~~**Tipo de servicio en primer plano**~~ **Resuelta (2026-11-30):** la documentación de Android permite `systemExempted` a las apps con `USE_EXACT_ALARM` o `SCHEDULE_EXACT_ALARM`. Se usa `systemExempted`; el plan B de `mediaPlayback` no hace falta.
- ~~**Números del vigilante**~~ **Resuelta (2026-11-30):** `setAlarmClock` no tiene límite de frecuencia según la documentación de Android; el vigilante se dispara cada 10 s.
- **Permiso de batería:** si Google Play lo rechaza, se aplica el plan de "Permisos y plataforma".

## Alternativas consideradas

### A. Grupos que se activan solos según el día
*   **Ventajas:** el usuario no tiene que acordarse de encender "Escuela" el lunes.
*   **Desventajas:** más reglas que entender (¿y si un grupo programado choca con uno manual?). Los días festivos y las vacaciones necesitan excepciones.
*   **Motivo del descarte:** Rechazada por el autor: prefiere control manual con un toque. El riesgo de olvido se mitiga mostrando la próxima alarma en la pantalla principal.

### B. Que la alarma se apague sola a los 30 s o al agotar las veces de posponer
*   **Ventajas:** nunca hay una alarma que suene para siempre.
*   **Desventajas:** quien no responde consigue que se calle sola, que es justo lo que la app quiere evitar.
*   **Motivo del descarte:** Rechazada por el autor: se reemplazó por subir el volumen y bajar la dificultad hasta llegar a la salida de emergencia de 3 s.

### C. "Serie de alarmas" como una sola tarjeta
*   **Ventajas:** la lista queda aún más corta (una tarjeta para 6:00 a 6:30).
*   **Desventajas:** editar una sola hora de la serie complica los datos y el aviso de choques.
*   **Motivo del descarte:** Rechazada por el autor: el rango solo sirve para crear alarmas individuales que se pueden editar por separado.

### D. Mover las alarmas a "sin grupo" al borrar el grupo
*   **Ventajas:** nadie pierde alarmas por accidente.
*   **Desventajas:** deja alarmas sueltas que el usuario quizá no quería.
*   **Motivo del descarte:** Rechazada por el autor: borrar el grupo borra sus alarmas, después de una pantalla de confirmación que dice cuántas se borrarán.

### E. Lanzar con 1 diseño y 2 juegos (propuesta de un revisor)
*   **Ventajas:** menos trabajo y menos combinaciones que probar; se lanza antes.
*   **Desventajas:** se pierde lo que diferencia la app de otras apps con retos (Alarmy, Sleep as Android).
*   **Motivo del descarte:** Rechazada por el autor: se lanza con los 4 juegos y de 2 a 3 diseños.

### F. Copiar los diseños de Samsung, Motorola o Apple tal cual
*   **Ventajas:** el usuario reconoce el estilo al instante.
*   **Desventajas:** riesgo de rechazo en Google Play o de reclamo por imitar una marca.
*   **Motivo del descarte:** Rechazada por el autor: los diseños son inspirados en esos estilos, con nombre e identidad propios.

### G. Varios módulos Gradle (D1)
*   **Ventajas:** el compilador impide que el motor dependa de las pantallas.
*   **Desventajas:** más configuración y más archivos desde el primer día.
*   **Motivo del descarte:** Rechazada por el autor: un solo módulo con paquetes; la separación la comprueba automáticamente `ArchitectureTest`.

### H. Conectar las piezas a mano con un AppContainer (D2)
*   **Ventajas:** sin librerías extra y se entiende leyendo el código.
*   **Desventajas:** hay que mantener ese archivo a mano y los receptores tienen que pedir sus piezas explícitamente.
*   **Motivo del descarte:** Rechazada por el autor: se usa Hilt.

### I. Subir el volumen hasta el máximo del teléfono, o dejar que el usuario elija (D3)
*   **Ventajas:** despierta casi seguro.
*   **Desventajas:** puede asustar o molestar, y elegir por alarma añade otra opción al editor.
*   **Motivo del descarte:** Rechazada por el autor: el volumen sube solo hasta el volumen de alarma del usuario.

### J. Tonos propios de la app, o propios más los del sistema (D4)
*   **Ventajas:** tonos iguales en todos los teléfonos, que pueden ir con cada diseño.
*   **Desventajas:** hay que conseguir sonidos con licencia, la app pesa más y hay más pantallas que probar.
*   **Motivo del descarte:** Rechazada por el autor: solo tonos del sistema, más un tono de respaldo interno para que nunca haya silencio.

### K. "Apagado hasta…" para los grupos (propuesta de la revisión de la etapa 5)
*   **Ventajas:** al apagar "Escuela" se elige "hasta el lunes" y el grupo se enciende solo; resuelve el riesgo de olvidarlo sin programar por días.
*   **Desventajas:** un paso más al apagar y un tercer estado en la pantalla principal ("pausado hasta…").
*   **Motivo del descarte:** Rechazada por el autor: el interruptor del grupo solo tiene dos estados, encendido o apagado.

### L. Banner rojo en la pantalla principal cuando una alarma no sonó (propuesta de la revisión de la etapa 5)
*   **Ventajas:** el usuario lo ve en cuanto abre la app.
*   **Desventajas:** otro elemento en la pantalla principal.
*   **Motivo del descarte:** Rechazada por el autor: se avisa con una notificación, sin nada en la pantalla principal.

### M. Quitar el permiso `REQUEST_IGNORE_BATTERY_OPTIMIZATIONS` (propuesta de la revisión de la etapa 5)
*   **Ventajas:** menos riesgo de rechazo en Google Play; `setAlarmClock()` ya suena durante Doze en Android estándar.
*   **Desventajas:** en teléfonos con ahorro agresivo, el usuario tiene que hacer la exclusión a mano siguiendo la guía.
*   **Motivo del descarte:** Rechazada por el autor: se pide el permiso. El riesgo de rechazo y el plan si ocurre están en "Permisos y plataforma".

### N. Que el gesto del diseño tenga 3 dificultades (propuesta de la revisión de la etapa 6)
*   **Ventajas:** el juego por defecto obligaría a despertar más (por ejemplo, deslizar 5 veces siguiendo direcciones al azar).
*   **Desventajas:** se pierde la sencillez del gesto "como el de tu teléfono".
*   **Motivo del descarte:** Rechazada por el autor: el gesto es un único movimiento, sin dificultad.

### O. Vigilante con `setExactAndAllowWhileIdle`
*   **Ventajas:** no aparece ni por un momento como "próxima alarma" del sistema.
*   **Desventajas:** Android lo limita a una vez por minuto, y hasta cada 15 min en reposo profundo; el silencio tras un fallo sería largo.
*   **Motivo del descarte:** se usa `setAlarmClock`, que no tiene ese límite.

### P. Pantalla que suena en un proceso separado
*   **Ventajas:** un fallo dentro de un juego no cerraría el servicio que suena.
*   **Desventajas:** Hilt, Room y el estado de la sesión compartidos entre dos procesos son mucho más complejos y fáciles de romper.
*   **Motivo del descarte:** el manejador de fallos y el vigilante cubren el caso con pocos segundos de silencio.

### Q. Programar solo lo que cambia, en vez de reprogramar todo
*   **Ventajas:** menos llamadas a `AlarmManager`.
*   **Desventajas:** cada caso (editar, borrar, grupo, reinicio, zona horaria) necesita su propia lógica y es fácil olvidar uno.
*   **Motivo del descarte:** reprogramar todo es simple y repetible sin efectos raros; con el tope de 200 alarmas es barato.

### R. Sesiones solo en memoria
*   **Ventajas:** sin tabla ni escrituras a disco.
*   **Desventajas:** si Android cierra la app o el teléfono se reinicia, se pierde la alarma que sonaba o la pospuesta.
*   **Motivo del descarte:** las sesiones se guardan en Room.

### S. Bloquear los interruptores mientras la alarma suena (propuesta de la revisión de la etapa 7)
*   **Ventajas:** nadie puede callar la alarma sin jugar abriendo la app.
*   **Desventajas:** más estados en la pantalla principal, y el usuario no puede corregir una alarma equivocada mientras suena.
*   **Motivo del descarte:** Rechazada por el autor: se puede apagar la alarma o su grupo desde la app.

## Glosario

- **Fallo:** la app se cierra sola por un error (crash). No borra las alarmas registradas en Android.
- **Cierre forzado:** el usuario o el sistema detiene la app (force stop). Android borra todas sus alarmas.
- **Desugaring:** opción del compilador que permite usar `java.time` en versiones viejas de Android.

- **Gato:** nombre en México y otros países del juego tres en raya (tic-tac-toe). En el código es `tictactoe`.
- **EGM (Elephant-Goldfish Model):** el método con el que se escribió y revisó este documento. "Etapa 5", "etapa 6" y "etapa 7" son pasos de su revisión: alcance, comprensión y revisión por expertos. Plugin de Claude Code: <https://github.com/google/elephant-goldfish-model>.
- **unslop:** plugin de Claude Code que se usa en la fase 4 para que los diseños tengan identidad propia y no parezcan generados automáticamente: <https://github.com/heydamir/unslop>.
- **app-store-compliance:** herramienta que revisa la app contra las reglas de Google Play antes de publicar (fase 5): <https://github.com/mjmirza/app-store-compliance>.
- **context7:** servicio para consultar la documentación actual de las librerías (Android, Room, Hilt) al elegir versiones: <https://context7.com>.
- **CLAUDE.md:** archivo de instrucciones en la raíz del repositorio que Claude Code lee al empezar cada sesión de trabajo. Ahí se repiten las reglas de arquitectura para que no se rompan al programar.

## Mejoras futuras

- Juegos con sensores: sacudir el teléfono, escanear un código QR.
- Recordatorio nocturno opcional del tipo "Escuela está apagado y mañana es lunes".
- Widget con la próxima alarma.
- Más diseños.
- Reordenar los grupos arrastrándolos.
- Traducción a inglés y portugués.

--------------------------------------------------------------------------------

## Plan de implementación detallado

Paquete base: `com.app.alarmsets`. Ruta base del código: `app/src/main/java/com/app/alarmsets/` (abreviada como `…/`). Las pruebas unitarias van en `app/src/test/java/com/app/alarmsets/` (abreviada como `test/…/`).

### Valores por defecto (para cumplir la meta de 3 toques)

| Campo | Valor por defecto |
|---|---|
| Hora de una alarma nueva | la hora actual redondeada a los siguientes 5 min |
| Grupo | el del "+" que se tocó; con el "+" general, sin grupo |
| Días | los de la alarma con `id` más alto del mismo grupo (o de las alarmas sin grupo); si no hay, lunes a viernes |
| Juego | `design_default` (el gesto del diseño, sin dificultad) |
| Dificultad | normal (se usa si el usuario cambia a un juego con dificultad) |
| Posponer | 5 min, 3 veces |
| Tono | tono de alarma por defecto del sistema |
| Vibrar | sí |

| Uso elegido en el primer uso | Grupo que se crea |
|---|---|
| Estudiante | "Escuela" (vacío, encendido) |
| Trabajo | "Trabajo" (vacío, encendido) |
| Ambos | "Escuela" y "Trabajo" |
| Otro / saltar | ningún grupo |

### Orden de construcción

Cada fase termina con la app compilando, las pruebas en verde y un commit. La fase 1 se prueba en un teléfono real antes de seguir.

1. **Fase 1, motor:** datos, reglas, reconciliador, programador, receptores, servicio que suena, pantalla que suena con el juego de respaldo "mantener presionado" y pantalla de estado. Al terminar, una alarma de prueba suena con el teléfono bloqueado y después de reiniciarlo.
2. **Fase 2, grupos:** pantalla principal con grupos, editor de alarma, asistente de rango, aviso de choques y borrado con confirmación.
3. **Fase 3, juegos:** matemáticas, gato, mantener presionado y globos con sus 3 dificultades, más la regla de que el tiempo baja la dificultad y sube el volumen.
4. **Fase 4, diseños:** el sistema de diseños y 2 o 3 diseños hechos con **unslop**, con sus gestos.
5. **Fase 5, primer uso y pulido:** pantalla de bienvenida, accesibilidad y revisión con **app-store-compliance**.

### Archivos a crear o modificar

#### Configuración de compilación

##### 1. `gradle/libs.versions.toml` (modificar)
*   **Tipo:** catálogo de versiones.
*   **Cambios:**
    *   Agregar Room (runtime, ktx, compiler), Hilt (android, compiler, navigation-compose), KSP, DataStore Preferences, Navigation Compose, lifecycle-viewmodel-compose, `desugar_jdk_libs`, kotlinx-coroutines-test, Turbine y Konsist (prueba de arquitectura).
    *   Actualizar core-ktx, lifecycle y activity-compose a versiones actuales.
    *   Las versiones exactas se eligen al implementar, con la documentación actual (context7).
*   **Por qué:** las librerías necesarias no están en el proyecto.

##### 2. `build.gradle.kts` (raíz, modificar)
*   **Tipo:** configuración de Gradle.
*   **Cambios:** declarar los plugins de Hilt, KSP y Room con `apply false`.
*   **Por qué:** el módulo `app` los aplica.

##### 3. `app/build.gradle.kts` (modificar)
*   **Tipo:** configuración del módulo.
*   **Cambios:**
    *   Aplicar los plugins de Hilt, KSP y Room.
    *   `isCoreLibraryDesugaringEnabled = true`, necesario para `java.time` en Android 7.
    *   Room `schemaDirectory("$projectDir/schemas")`.
    *   Agregar las dependencias.
*   **Por qué:** activar todo lo anterior y exportar el esquema de la base de datos para probar migraciones.

##### 4. `app/schemas/` (se crea al compilar)
*   **Tipo:** esquema exportado de Room. Va en git.
*   **Por qué:** permite probar las migraciones entre versiones.

#### Manifiesto y recursos

##### 5. `app/src/main/AndroidManifest.xml` (modificar)
*   **Tipo:** manifiesto.
*   **Cambios:**
    *   **Permisos:**
        *   alarmas: `USE_EXACT_ALARM`, `SCHEDULE_EXACT_ALARM` (con `maxSdkVersion="32"`) y `USE_FULL_SCREEN_INTENT`;
        *   notificaciones y servicio: `POST_NOTIFICATIONS`, `FOREGROUND_SERVICE` y `FOREGROUND_SERVICE_SYSTEM_EXEMPTED` (o `FOREGROUND_SERVICE_MEDIA_PLAYBACK` si la verificación previa a la fase 1 lo exige);
        *   sistema: `WAKE_LOCK`, `RECEIVE_BOOT_COMPLETED`, `VIBRATE` y `REQUEST_IGNORE_BATTERY_OPTIMIZATIONS` (decisión del autor; ver el riesgo en "Permisos y plataforma").
    *   `android:name=".AlarmSetsApp"`.
    *   **Componentes:**
        *   `AlarmReceiver` (no exportado, `directBootAware`);
        *   `SystemEventsReceiver` (exportado, con `directBootAware`), que escucha `BOOT_COMPLETED`, `LOCKED_BOOT_COMPLETED`, `MY_PACKAGE_REPLACED`, `TIME_SET`, `TIMEZONE_CHANGED` y `SCHEDULE_EXACT_ALARM_PERMISSION_STATE_CHANGED`;
        *   `RingingService` (no exportado, `directBootAware`, `foregroundServiceType="systemExempted"` o el que resulte de la verificación);
        *   `RingActivity` (`showWhenLocked`, `turnScreenOn`, `excludeFromRecents`, `launchMode="singleInstance"`, `directBootAware`, no exportada y sin `intent-filter`: se abre con un `ComponentName` explícito).
*   **Por qué:** sin esto la alarma no suena con el teléfono bloqueado ni después de un reinicio.

##### 6. `app/src/main/res/values/strings.xml` (modificar)
*   **Tipo:** textos.
*   **Cambios:** todos los textos de la interfaz, sin nombres de marcas, en 6 idiomas (decisión del autor del 01-12-2026): inglés en `values/` como respaldo, español, portugués de Brasil, francés, alemán e italiano. Sin punto final en las oraciones. El idioma sigue al del teléfono y se puede cambiar en Ajustes.
*   **Por qué:** dejar la app lista para traducir en el futuro y cumplir la regla de Play.

##### 7. `app/src/main/res/raw/fallback_alarm.wav` (crear)
*   **Tipo:** sonido.
*   **Cambios:** un tono corto, generado por nosotros o con licencia CC0.
*   **Por qué:** es el respaldo de D4 para que nunca haya silencio.

##### 8. `app/src/main/res/xml/backup_rules.xml` y `data_extraction_rules.xml` (modificar)
*   **Tipo:** reglas de copia de seguridad.
*   **Cambios:**
    *   Incluir la base de datos y DataStore usando los dominios protegidos del dispositivo (`device_database` y `device_sharedpref`/`device_file`), porque ahí viven: `backup_rules.xml` para Android 7-11 y `data_extraction_rules.xml` para Android 12 o más.
    *   El registro de eventos está dentro de la misma base de datos y la copia trabaja con archivos completos, así que **también se copia**.
*   **Por qué:** restaurar las alarmas y los ajustes. Lo que no sirve en otro teléfono se limpia al arrancar (archivo 9).

#### Arranque

##### 9. `…/AlarmSetsApp.kt` (crear)
*   **Tipo:** clase `Application` con `@HiltAndroidApp`.
*   **Cambios:**
    *   Crear los canales de notificación: "Alarma sonando" (importancia alta, categoría alarma) y "Estado" (avisos de alarmas que no sonaron).
    *   Instalar el manejador de fallos (`Thread.setDefaultUncaughtExceptionHandler`): si hay una sesión en `RINGING` o `EMERGENCY_HOLD`, programa el vigilante para dentro de 2 s y deja seguir el cierre.
    *   **Primer arranque tras una restauración:** se detecta porque falta la marca de instalación en `noBackupFilesDir` y la base de datos no está vacía. En ese caso se borran las sesiones de sonido, el registro de eventos y `scheduled_ids`, se reconcilia (motivo `RESTORED`), se crea la marca y se marca que el primer uso debe repetir los permisos.
    *   Fuera de ese caso no llama al reconciliador: esta clase también arranca cuando un receptor despierta la app, no solo cuando el usuario la abre.
    *   Nada aquí usa almacenamiento normal (ver "Almacenamiento antes del primer desbloqueo").
*   **Por qué:** es el punto de entrada de Hilt y el lugar para revisar las alarmas al abrir la app.

##### 10. `…/MainActivity.kt` (modificar)
*   **Tipo:** actividad principal.
*   **Cambios:** `@AndroidEntryPoint`. En `onStart` llama a `reconcile(APP_OPEN)`, es decir **cuando el usuario abre la app**. Si hay una sesión en `RINGING` o `EMERGENCY_HOLD`, abre directamente `RingActivity`. Contiene el `NavHost` (primer uso → inicio → editor, asistente, ajustes y estado) y aplica el diseño activo con `AlarmSetsTheme(designSpec)`.
*   **Por qué:** reemplazar la pantalla de ejemplo de la plantilla.

#### Datos (`…/data/`)

##### 11. `data/db/AppDatabase.kt` (crear)
*   **Tipo:** base de datos Room, versión 1.
*   **Cambios:**
    *   Entidades: `GroupEntity`, `AlarmEntity`, `RingSessionEntity`, `EventLogEntity` y `ScheduledIdEntity`.
    *   Se crea en almacenamiento protegido del dispositivo (`createDeviceProtectedStorageContext()`).
    *   Implementa la interfaz `engine/AlarmStore` mediante `data/RoomAlarmStore.kt`.
    *   Sin migración destructiva.
*   **Por qué:** la alarma tiene que poder leerse antes del primer desbloqueo.

##### 12. `data/db/GroupEntity.kt`, `AlarmEntity.kt`, `RingSessionEntity.kt`, `EventLogEntity.kt`, `ScheduledIdEntity.kt` (crear)
*   **Tipo:** tablas.
*   **Cambios:**
    *   Los campos del plan técnico, con nombres en inglés.
    *   `AlarmEntity.groupId` es una clave foránea con `onDelete = CASCADE`.
    *   `RingSessionEntity` tiene una fila por alarma activa (clave primaria `alarmId`), con `startedAt` y `timerEndsAt`.
    *   `ScheduledIdEntity` (`alarmId`, `at`, `firedAt`) guarda cada id que el reconciliador programó, con su hora y si llegó el disparo.
    *   Índice solo en `groupId`.
    *   `dismissGameId` y `difficulty` se guardan como `String`.
*   **Por qué:** es el modelo de datos acordado.

##### 13. `data/db/GroupDao.kt`, `AlarmDao.kt`, `RingSessionDao.kt`, `EventLogDao.kt`, `ScheduledIdDao.kt` (crear)
*   **Tipo:** consultas.
*   **Cambios:**
    *   `Flow` de grupos con sus alarmas.
    *   Inserción en lote, para el asistente de rango.
    *   Borrar un grupo, que borra sus alarmas en cascada.
    *   Los días de la alarma con el `id` más alto de un grupo (valor por defecto de una alarma nueva).
    *   El registro de eventos recorta a 500 entradas en cada inserción.
    *   `ScheduledIdDao`: leer, reemplazar el conjunto, marcar `firedAt` y buscar filas con `at` pasado y `firedAt` vacío.
*   **Por qué:** dar acceso a los datos a las pantallas y al motor.

##### 14. `data/AlarmRepository.kt` (crear)
*   **Tipo:** repositorio.
*   **Cambios:**
    *   Crear, editar, borrar, encender y apagar alarmas y grupos.
    *   Crear alarmas por rango.
    *   Revisar choques llamando a `engine/ConflictChecker`.
    *   Respetar el tope de 200 alarmas.
    *   Después de **cada** cambio, llamar a `AlarmReconciler.reconcile()`.
*   **Por qué:** es el único camino para cambiar datos, así nunca se olvida reprogramar.

##### 15. `data/SettingsRepository.kt` (crear)
*   **Tipo:** DataStore de preferencias, creado desde `createDeviceProtectedStorageContext()`.
*   **Cambios:** `designId`, `purpose`, `onboardingDone` y `lowVolumeWarningDismissed`. La marca de instalación **no** va aquí, porque DataStore se copia en la nube; va como archivo en `noBackupFilesDir` (archivo 9).
*   **Por qué:** guardar los ajustes que no son alarmas. `designId` debe poder leerse antes del primer desbloqueo para resolver `design_default` al sonar.

##### 16. `data/EventLogger.kt` (crear)
*   **Tipo:** registro.
*   **Cambios:** `log(type, alarmId?, reason, permissionsSnapshot)` y exportar como texto mediante un `Intent` de compartir.
*   **Por qué:** investigar "mi alarma no sonó" sin usar internet.

#### Motor (`…/engine/`): sin dependencias de UI, juegos, diseños, Room ni Android

##### 17. `engine/model/` (crear): `Alarm`, `Group`, `Days` (máscara de bits con sus utilidades), `Difficulty` y `RingState`
*   **Tipo:** modelos puros de Kotlin.
*   **Por qué:** separar las reglas de Room para poder probarlas sin Android.

##### 17b. `engine/ports/AlarmStore.kt`, `AlarmScheduler.kt` y `RingOutput.kt` (crear)
*   **Tipo:** interfaces.
*   **Cambios:**
    *   `AlarmStore`: leer alarmas, grupos, sesiones e ids programados; guardar sesiones e ids programados; marcar `firedAt`; anotar eventos.
    *   `AlarmScheduler`: `schedule(alarmId, at)`, `cancel(alarmId)`, `scheduleWatchdog(alarmId, at)` y `cancelWatchdog(alarmId)`.
    *   `RingOutput`: `startRinging(alarmId, volumeStep)`, `setVolume(step)`, `stopRinging(alarmId)` y `notifyMissed(alarmId, at)`.
*   **Por qué:** es la dirección de dependencias `data → engine ← platform`. El motor se prueba con objetos falsos, sin Robolectric.

##### 17c. `data/RoomAlarmStore.kt` (crear)
*   **Tipo:** implementación de `AlarmStore` con los DAOs.

##### 18. `engine/ShouldRing.kt` (crear)
*   **Tipo:** función pura `shouldRing(alarm, group?)`.
*   **Por qué:** es la regla única de "¿debe sonar?".

##### 19. `engine/NextTriggerCalculator.kt` (crear)
*   **Tipo:** cálculo puro.
*   **Cambios:** `nextTrigger(alarm, now: ZonedDateTime): Instant?`. Considera los días, las alarmas de una sola vez y los saltos de horario de verano (hora inexistente → primer minuto válido; hora repetida → la primera vez).
*   **Por qué:** es el cálculo más delicado del motor y tiene que poder probarse aparte.

##### 20. `engine/ConflictChecker.kt` (crear)
*   **Tipo:** función pura.
*   **Cambios:** recibe una alarma candidata y las alarmas existentes, y devuelve las que chocan (misma hora y minuto, algún día en común, otra que debe sonar y que es de otro grupo o no tiene grupo).
*   **Por qué:** el aviso de choques, también al encender un grupo.

##### 21. `engine/AlarmReconciler.kt` (crear)
*   **Tipo:** servicio de dominio.
*   **Cambios:** `reconcile()`, siguiendo las reglas 3 y 8 del plan técnico:
    1. lee todo mediante `AlarmStore`;
    2. calcula qué debe sonar y cuándo;
    3. programa cada alarma por su `id` estable;
    4. cancela los ids de `scheduled_ids` que ya no están en el conjunto deseado (incluidas las alarmas borradas) y guarda el conjunto nuevo;
    5. respeta las sesiones pospuestas o en fila y cancela las de alarmas que ya no deben sonar;
    6. **antes** de reprogramar, detecta alarmas que no sonaron (regla 8) y llama a `RingOutput.notifyMissed`. Recibe el motivo de la llamada (`APP_OPEN`, `BOOT`, `TIME_CHANGED`, `DATA_CHANGED`…) para ignorar los cambios manuales de hora.

    Corre en el hilo único del motor, dentro de una transacción de Room (ver "Orden de las operaciones").
*   **Por qué:** es la única fuente de verdad para la programación.

##### 22. `engine/RingSessionController.kt` (crear)
*   **Tipo:** máquina de estados.
*   **Cambios:**
    *   **Estados** (los mismos 4 que se guardan): `RINGING`, `QUEUED`, `SNOOZED`, `EMERGENCY_HOLD`. Apagar una alarma = borrar su fila.
    *   **Transiciones:**
        *   `onFire` → `RINGING`, o `QUEUED` si otra ya suena;
        *   `onTimeout` → baja la dificultad o pasa a `EMERGENCY_HOLD`; con el gesto del diseño, pasa a `EMERGENCY_HOLD` la segunda vez (regla 5);
        *   `onSolved` → borra la fila;
        *   `onSnooze` → `SNOOZED`, también desde `EMERGENCY_HOLD` si quedan veces;
        *   `onAlarmDisabled` (la alarma o su grupo se apagan) → borra la fila;
        *   después de `onSolved`, `onSnooze` u `onAlarmDisabled` sobre la sesión que sonaba, la `QUEUED` más antigua pasa a `RINGING` (regla 6);
        *   `onWatchdog` → `EMERGENCY_HOLD` si no hay servicio vivo;
        *   `onBoot` → regla 9, con el límite de 2 horas.
    *   Solo una alarma puede estar en `RINGING` o `EMERGENCY_HOLD` a la vez; las demás esperan en `QUEUED` por orden de `queuedAt`.
    *   Guarda el estado de cada alarma mediante `AlarmStore` en cada cambio, en el hilo único del motor.
    *   Controla el sonido solo a través de `RingOutput`. El volumen se calcula desde `timeoutCount`.
    *   Mantiene el vigilante con `AlarmScheduler` mientras la sesión está en `RINGING` o `EMERGENCY_HOLD`, y lo cancela al salir de esos estados.
*   **Por qué:** las reglas de tiempo, volumen, dificultad y posponer, que tienen que sobrevivir aunque Android cierre la app.

##### 23. `engine/Timeouts.kt` (crear)
*   **Tipo:** tabla.
*   **Cambios:** los números de la regla 5 (tiempos por dificultad, 30 s para el gesto, volumen 40/70/100 % por `timeoutCount`) del vigilante (cada 10 s; 2 s tras un fallo), las 2 veces del gesto y las 2 horas de la regla 9. Si algo difiere del plan técnico, manda el plan técnico.
*   **Por qué:** que los números estén en un solo lugar.

#### Plataforma (`…/platform/`): el único lugar con comprobaciones de versión de Android

##### 24. `platform/PlatformAlarmScheduler.kt` (crear)
*   **Tipo:** implementación de `engine/ports/AlarmScheduler`.
*   **Cambios:**
    *   Alarmas: `setAlarmClock()` con `PendingIntent` de `requestCode = alarmId` y `FLAG_IMMUTABLE`. El "show intent" abre la app.
    *   Si Android lanza `SecurityException` (permiso de alarma exacta revocado en Android 12), la atrapa y lo informa para que se anote "falló".
    *   Vigilantes: también `setAlarmClock()` (ver alternativa O), con `requestCode = -alarmId` para que su `PendingIntent` no choque con el de la alarma. Acción `com.app.alarmsets.action.WATCHDOG`.
    *   `lastBootElapsed()` y `currentBootCount()`: hora y número del arranque actual, necesarios para la regla 8 y el vigilante. Forma parte de la interfaz `AlarmScheduler`, así el motor no importa Android.
*   **Por qué:** aislar `AlarmManager` para poder reemplazarlo en las pruebas.

##### 25. `platform/HealthCheck.kt` (crear)
*   **Tipo:** consulta de estado ("chequeo de salud").
*   **Cambios:**
    *   Permisos: alarma exacta, pantalla completa (`canUseFullScreenIntent()` en 34+), notificaciones y exclusión del ahorro de batería. Cada uno con un `Intent` que abre la pantalla de ajustes correcta.
    *   Aparte de los permisos, el volumen de alarma bajo (≤ 20 %), con un `Intent` al panel de volumen.
    *   `nextSystemAlarmIsOurs()`: envuelve `getNextAlarmClock()` y devuelve la hora solo si el paquete del `showIntent` es AlarmSets y no es un vigilante. Lo usa solo la pantalla de estado.
*   **Por qué:** la pantalla de estado, el aviso de la pantalla principal y el primer uso dependen de esto.

##### 26. `platform/AlarmReceiver.kt` (crear)
*   **Tipo:** `BroadcastReceiver`.
*   **Cambios:**
    *   **Disparo normal:** marca `firedAt` en `scheduled_ids` y **vuelve a leer la alarma** de la base de datos. Si no existe o `shouldRing` es falso, no hace nada y anota "cancelada". Si debe sonar, registra el evento y llama a `RingSessionController.onFire`.
    *   Distingue los dos tipos de disparo por la **acción del `Intent`**: `action.FIRE` es un disparo normal y `action.WATCHDOG` uno del vigilante. Los dos llevan el extra `alarmId`.
    *   **Disparo del vigilante:** llama a `RingSessionController.onWatchdog`.
    *   Usa `goAsync()` y hace el trabajo en el hilo único del motor.
*   **Por qué:** es el punto de entrada cuando llega la hora, el doble seguro contra disparos de alarmas borradas y la recuperación si la app se cerró mientras sonaba.

##### 26b. `platform/AndroidRingOutput.kt` (crear)
*   **Tipo:** implementación de `engine/ports/RingOutput`.
*   **Cambios:**
    *   `startRinging`, `setVolume` y `stopRinging` controlan `RingingService`.
    *   `notifyMissed` publica en el canal "Estado": "Tu alarma de las HH:MM no sonó. Toca para ver cómo evitarlo." Al tocarla se abre la pantalla de estado. Una notificación por alarma perdida.
*   **Por qué:** el motor da órdenes sin importar `platform/`. La regla 8 se avisa con notificación, no con banner (decisión del autor).

##### 27. `platform/SystemEventsReceiver.kt` (crear)
*   **Tipo:** `BroadcastReceiver`.
*   **Cambios:** con cualquiera de los 6 eventos del sistema, usando `goAsync()`:
    *   con `BOOT_COMPLETED` o `LOCKED_BOOT_COMPLETED`, llama primero a `RingSessionController.onBoot` (regla 9);
    *   después llama a `reconcile()` con el motivo correspondiente (`BOOT`, `TIME_CHANGED`, `APP_UPDATED`, `PERMISSION_CHANGED`);
    *   si hay que volver a sonar tras el reinicio y el servicio no se puede iniciar desde el arranque, usa el plan B de la regla 9.
*   **Por qué:** volver a programar las alarmas tras un reinicio, un cambio de hora o una actualización.

##### 28. `platform/RingingService.kt` (crear)
*   **Tipo:** servicio en primer plano.
*   **Cambios:**
    *   Notificación con `fullScreenIntent` hacia `RingActivity`, con un `ComponentName` armado desde el nombre de la clase como texto. Así `platform/` no importa `ui/` y nada se exporta.
    *   Reproduce el tono con `USAGE_ALARM`. La cadena de respaldo es: tono elegido → tono por defecto → `fallback_alarm.wav` (antes del primer desbloqueo puede llegar al último).
    *   **Durante una llamada:** solo vibra y no corre el tiempo del juego; al colgar, vuelve a sonar.
    *   Volumen según el paso actual; vibración.
    *   Wake lock.
    *   **Es el dueño del temporizador del juego** (`elapsedRealtime`). Al acabarse el tiempo llama a `RingSessionController.onTimeout`, haya o no pantalla visible.
    *   Expone `activeAlarmId` (la alarma que suena en este proceso) para que el vigilante sepa si sigue vivo.
    *   Recibe las órdenes del controlador de sesión.
*   **Por qué:** sonar aunque la app esté cerrada y la pantalla apagada.

##### 29. `platform/BatteryOptimizationHelper.kt` (crear)
*   **Tipo:** utilidad.
*   **Cambios:**
    *   Abrir la petición de exclusión del ahorro de batería (`ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS`).
    *   Abrir la pantalla de batería del fabricante. Se usa una **tabla de datos** con nombres de paquete y actividad. Esos nombres técnicos pueden contener la marca, pero **nunca aparecen en la interfaz**. Se prueba cada entrada con `resolveActivity` antes de abrirla y, si ninguna existe, se abre la pantalla general.
*   **Por qué:** contrarrestar el cierre de la app por ahorro de batería. La tabla se vuelve vieja cuando los fabricantes cambian sus ajustes, así que se revisa en cada versión.

##### 30. `platform/di/PlatformModule.kt`, `…/data/di/DataModule.kt` (crear)
*   **Tipo:** módulos de Hilt.
*   **Cambios:**
    *   `DataModule`: la base de datos, los DAOs, DataStore (protegido del dispositivo) y `AlarmStore` → `RoomAlarmStore`.
    *   `PlatformModule`: `Clock`, `Random`, `AlarmManager`, `AlarmScheduler` → `PlatformAlarmScheduler` y `RingOutput` → `AndroidRingOutput`. No importa nada de `data/`.
*   **Por qué:** es la decisión D2.

#### Juegos (`…/games/`)

##### 31. `games/DismissGame.kt` (crear)
*   **Tipo:** interfaz.
*   **Cambios:** `id: String`, `supportedDifficulties` y `@Composable Content(difficulty, random, onSolved, onProgress)`.
    *   `onProgress(fraction)` informa cuánto lleva el usuario (por ejemplo, 2 de 6 globos) para mostrar una barra; no afecta las reglas.
    *   `onSolved` llega a `RingViewModel`, que llama a `RingSessionController.onSolved`.
*   **Por qué:** es el contrato común de todos los juegos.

##### 32. `games/GameRegistry.kt` (crear)
*   **Tipo:** registro.
*   **Cambios:** `Map<String, DismissGame>` simple (`mapOf(...)`), provisto por Hilt desde `GamesModule`. `resolve(id, designGestureId: String)` traduce `design_default` al id de texto del gesto del diseño activo. Si el id no existe, devuelve `null`, y la pantalla que suena pide al controlador pasar a `EMERGENCY_HOLD`, el único respaldo.
*   **Por qué:** agregar un juego es un archivo más y una línea en el mapa, y un id desconocido siempre tiene respaldo. Recibe el id como texto para que `games/` no importe `designs/`.

##### 33. `games/math/MathProblemGenerator.kt` y `MathGame.kt` (crear)
*   **Tipo:** lógica pura más su pantalla.
*   **Cambios:**
    *   Sigue la tabla de juegos del plan técnico: fácil 1 operación de 1 dígito, normal 2 de 2 dígitos, difícil 3 de 2 dígitos con llevada o préstamo. Solo sumas y restas.
    *   Nunca hay resultado negativo, ni +0, ni −0. Se responde con teclado numérico; si la respuesta está mal, se borra y se repite la misma operación.
*   **Por qué:** el juego de matemáticas.

##### 34. `games/tictactoe/TicTacToeAi.kt` y `TicTacToeGame.kt` (crear)
*   **Tipo:** lógica pura más su pantalla.
*   **Cambios:**
    *   Sigue las reglas del gato del plan técnico: "bloquear" definido allí; fácil al azar, normal bloquea el 50 % y difícil el 85 %.
    *   La IA **nunca completa su propia línea**.
    *   El usuario empieza. Si hay empate, empieza otra partida; tras 2 empates seguidos, la siguiente baja un nivel.
*   **Por qué:** el gato que el usuario siempre puede ganar.

##### 35. `games/hold/HoldGame.kt` (crear)
*   **Tipo:** pantalla.
*   **Cambios:** 5, 10 o 15 s según la dificultad. Si se suelta, vuelve a cero y vibra.
*   **Por qué:** el juego de mantener presionado. La salida de emergencia **no** lo usa: tiene su propia pantalla mínima (archivo 46b).

##### 36. `games/balloons/BalloonSpawner.kt` y `BalloonsGame.kt` (crear)
*   **Tipo:** lógica pura más su pantalla.
*   **Cambios:** 3, 6 o 10 globos según la dificultad (más rápidos en difícil). Área táctil ≥ 48dp. Respeta "reducir movimiento".
*   **Por qué:** el juego de los globos.

##### 37. `games/di/GamesModule.kt` (crear)
*   **Tipo:** módulo de Hilt.
*   **Cambios:** un solo `@Provides` que devuelve `mapOf("math" to MathGame, "tictactoe" to TicTacToeGame, "hold" to HoldGame, "balloons" to BalloonsGame, "gesture_slide" to SlideGesture, …)`, más un gesto por cada diseño.

##### 37b. `games/gestures/SlideGesture.kt` y uno por cada gesto de diseño (crear)
*   **Tipo:** juegos sin dificultad.
*   **Cambios:** un único gesto (por ejemplo, deslizar un círculo hasta el borde) que llama a `onSolved`. `supportedDifficulties` está vacío y se ignora la dificultad de la alarma.
*   **Por qué:** el gesto del diseño, por decisión del autor, sin dificultad.

#### Diseños (`…/designs/`)

##### 38. `designs/DesignSpec.kt` (crear)
*   **Tipo:** modelo.
*   **Cambios:** `id`, `ColorScheme` (claro y oscuro), `Typography`, `Shapes`, `gestureGameId: String` (solo el texto, por ejemplo `"gesture_slide"`; `designs/` no importa `games/`) y las piezas `AlarmCard`, `GroupHeader` y `RingScaffold`. Cada pieza tiene una versión por defecto.
*   **Por qué:** cambiar el diseño sin tocar la lógica.

##### 39. `designs/DesignRegistry.kt` y `designs/di/DesignsModule.kt` (crear)
*   **Tipo:** registro.
*   **Cambios:** igual que el de los juegos: un `mapOf(...)` en un solo `@Provides`. Si el id no existe, se usa el diseño base.

##### 40. `designs/base/` (crear)
*   **Tipo:** diseño base, con Material 3 neutro y el gesto `"gesture_slide"`.
*   **Por qué:** es el respaldo y la referencia. En la fase 4 se agregan 1 o 2 diseños más con **unslop**, cada uno en su carpeta `designs/<id>/`.

##### 41. `ui/theme/Theme.kt`, `Color.kt`, `Type.kt` (modificar)
*   **Tipo:** tema.
*   **Cambios:** `AlarmSetsTheme(designSpec)` aplica el `ColorScheme`, la tipografía y las formas del diseño activo, y expone las piezas por `CompositionLocal`.
*   **Por qué:** conectar los diseños con Compose.

#### Pantallas (`…/ui/`)

##### 42. `ui/home/HomeScreen.kt` y `HomeViewModel.kt` (crear)
*   **Cambios:**
    *   Banner "Próxima alarma: en X h Y min" y aviso en rojo si falta un permiso o el volumen de alarma está bajo (este último con "No volver a avisar").
    *   Lista de grupos plegables, en orden de creación, y una sección "Sin grupo". Cada encabezado de grupo tiene su **interruptor** (1 toque) y un botón **"+"** que abre el editor con ese grupo ya elegido.
    *   Al encender un grupo con choques, el grupo se enciende igual y aparece un aviso breve abajo: "N alarmas coinciden con X", con el botón "Ver".
    *   Las alarmas que no sonarán se ven atenuadas y dicen "grupo apagado".
    *   Botón flotante general: "Nuevo grupo" o "Alarma sin grupo".
*   **Por qué:** cumplir la meta de 1 toque, la de 3 toques ("+" del grupo → hora → guardar) y la de ver qué va a sonar.

##### 43. `ui/editor/AlarmEditorScreen.kt` y `AlarmEditorViewModel.kt` (crear)
*   **Cambios:**
    *   Se abre con el grupo ya elegido (el del "+" que se tocó) y los días por defecto rellenados.
    *   Selector de hora y botón "Guardar" visibles; los días se pueden cambiar, pero no hace falta tocarlos.
    *   Una sección "Más opciones" plegada: juego, dificultad (oculta si el juego es el gesto del diseño), posponer, tono, vibración, etiqueta y cambiar de grupo.
    *   Diálogo de choque antes de guardar.
*   **Por qué:** cumplir la meta de 3 toques.

##### 44. `ui/groupwizard/GroupWizardScreen.kt` y `GroupWizardViewModel.kt` (crear)
*   **Cambios:**
    *   Pide nombre; luego, opcionalmente, inicio, fin e intervalo (1, 2, 5, 10, 15 o 30 min); días; juego y dificultad.
    *   Muestra "Se crearán N alarmas" y el diálogo de choques. Luego crea las alarmas.
    *   **Límites:** si el rango da más de 50 alarmas, el botón "Crear" se desactiva y aparece "Máximo 50 alarmas: amplía el intervalo o acorta el rango". Si da 1 sola (inicio = fin), se crea esa alarma.
*   **Por qué:** el autor quiere que, al crear un grupo, se pida un rango de horas y se generen alarmas individuales editables, no una "serie" de una sola tarjeta (alternativa C). El rango es opcional.

##### 45. `ui/group/DeleteGroupDialog.kt` (crear)
*   **Cambios:** "¿Seguro? Se borrarán el grupo X y sus N alarmas".
*   **Por qué:** el autor decidió que borrar un grupo borra sus alarmas, siempre con confirmación (alternativa D).

##### 46. `ui/ring/RingActivity.kt`, `RingScreen.kt` y `RingViewModel.kt` (crear)
*   **Cambios:**
    *   Actividad sobre la pantalla de bloqueo.
    *   Anillo con la cuenta atrás y el número de segundos en el centro.
    *   El juego que toca, según `GameRegistry.resolve`. Si devuelve `null`, pide al controlador pasar a `EMERGENCY_HOLD`.
    *   En `EMERGENCY_HOLD` muestra `EmergencyHoldScreen` (archivo 46b).
    *   Con TalkBack activo (`AccessibilityManager.isTouchExplorationEnabled()`), usa `hold` con la misma dificultad (normal si era el gesto del diseño).
    *   Botón "Posponer" separado del área del juego, también en `EMERGENCY_HOLD`, que se oculta al agotar las veces.
    *   **Solo muestra el estado.** El estado vive en `RingSessionController` y el temporizador en `RingingService`, así que sobreviven a la rotación y a que Android cierre la pantalla.
*   **Por qué:** es la pantalla más importante de la app.

##### 46b. `ui/ring/EmergencyHoldScreen.kt` (crear)
*   **Cambios:** "mantener presionado 3 s" sin anillo de tiempo, más el botón "Posponer" si quedan veces. **Mínima y fija:** no usa piezas del diseño ni código de `games/`, y usa el tema base.
*   **Por qué:** si el fallo está en un diseño o en un juego, la salida de emergencia no puede depender de ellos.

##### 47. `ui/onboarding/OnboardingScreen.kt` y `OnboardingViewModel.kt` (crear)
*   **Cambios:**
    1. Uso (se puede saltar).
    2. Diseño, con vista previa.
    3. Permisos, uno por uno, explicando para qué sirve cada uno. El de notificaciones dice: "Sin notificaciones no aparece la pantalla de la alarma ni el aviso de alarmas que no sonaron". Tras restaurar una copia, este paso se repite.
    4. Ahorro de batería.
    5. Crea el grupo según la tabla de valores por defecto.
    6. Termina en la pantalla principal con el asistente de rango abierto para ese grupo ("¿Quieres crear tus alarmas ahora?"), que se puede cerrar.
*   **Por qué:** el recorrido 1.

##### 48. `ui/status/StatusScreen.kt` y `StatusViewModel.kt` (crear)
*   **Cambios:**
    *   Permisos en verde o rojo, con un botón para arreglar cada uno, y la advertencia de volumen bajo (de `HealthCheck`).
    *   La próxima alarma según Android comparada con la base de datos, solo si es de AlarmSets.
    *   La guía de batería, que es adonde lleva la notificación "una alarma no sonó".
*   **Por qué:** poder diagnosticar problemas sin internet.

##### 49. `ui/settings/SettingsScreen.kt` (crear)
*   **Cambios:** cambiar de diseño (con el aviso "cambia el gesto de apagado" y un botón "Probar") y entrar a la pantalla de estado.

#### Pruebas

##### 50. `test/…/engine/ShouldRingTest.kt`, `NextTriggerCalculatorTest.kt`, `ConflictCheckerTest.kt`, `RingSessionControllerTest.kt` (crear)
*   **Casos:**
    *   todas las combinaciones de interruptor de alarma y de grupo;
    *   alarmas de una sola vez y alarmas repetidas;
    *   cambio de horario de verano hacia adelante y hacia atrás;
    *   cambio de zona horaria;
    *   choques por días en común y sin días en común;
    *   choques al encender un grupo;
    *   secuencia de tiempo agotado: difícil → normal → fácil → emergencia;
    *   volumen: 40 % → 70 % → 100 %;
    *   posponer hasta el límite;
    *   apagar el grupo durante una sesión;
    *   dos alarmas a la vez: la segunda queda `QUEUED` y suena al apagar o posponer la primera;
    *   el vigilante está programado en `RINGING` y `EMERGENCY_HOLD`, y se cancela al salir de esos estados;
    *   si el servicio no está vivo (`isRinging` es falso), la sesión pasa a `EMERGENCY_HOLD` cuando se dispara el vigilante; si está vivo, solo se reprograma el vigilante a 10 s;
    *   cualquier salida de la sesión que suena (resuelta, pospuesta, alarma apagada, grupo apagado) hace sonar la `QUEUED` más antigua;
    *   `onBoot` con una sesión que sonaba y dos pospuestas vencidas: suena una y las otras quedan en fila, en el orden de la regla 9;
    *   volumen por `timeoutCount` (40 → 70 → 100 %), igual empiece en fácil, normal o difícil;
    *   tras posponer, `timeoutCount` y la dificultad vuelven al valor original;
    *   el gesto del diseño: la primera vez que se acaba el tiempo sube el volumen y el gesto se repite; la segunda pasa a `EMERGENCY_HOLD`;
    *   posponer desde `EMERGENCY_HOLD` si quedan veces;
    *   `onBoot` con una sesión de cada estado (regla 9);
    *   `onBoot` con una sesión que empezó hace más de 2 horas: se borra y se notifica "no sonó";
    *   choques: dos alarmas sin grupo chocan; dos del mismo grupo no.

##### 50b. `test/…/ArchitectureTest.kt` (crear)
*   **Tipo:** prueba de arquitectura con Konsist.
*   **Casos:**
    *   `engine..` no importa `data..`, `platform..`, `ui..`, `games..`, `designs..`, `androidx..` ni `android..`;
    *   `platform..` no importa `ui..`, `games..` ni `designs..`.
*   **Por qué:** la decisión D1 se hace cumplir automáticamente, sin revisarla a mano.

##### 51. `test/…/games/MathProblemGeneratorTest.kt`, `TicTacToeAiTest.kt`, `BalloonSpawnerTest.kt` (crear)
*   **Casos:**
    *   nunca hay resultados negativos ni +0 / −0;
    *   los rangos de cada dificultad se respetan;
    *   matemáticas: cantidad de operaciones por dificultad (1, 2 y 3) y solo sumas y restas;
    *   gato: la IA nunca completa su propia línea, así que el usuario nunca pierde;
    *   gato: en 1000 sesiones simuladas con semilla fija, en cada dificultad, un jugador que juega bien gana en 4 partidas o menos (contando la bajada de nivel tras 2 empates);
    *   la cantidad de globos por dificultad es la correcta.

##### 52. `test/…/engine/AlarmReconcilerTest.kt` (crear, con `AlarmStore` y `AlarmScheduler` falsos)
*   **Casos:**
    *   volver a correrlo no duplica alarmas;
    *   cancela las que ya no deben sonar;
    *   **borrar una alarma o un grupo no deja disparos huérfanos**;
    *   respeta las sesiones pospuestas y en fila;
    *   detecta una alarma que no sonó (`at` pasado, `firedAt` vacío) y notifica una sola vez;
    *   no marca como perdida una alarma editada (de 6:00 a 7:00), una cancelada, una que quedó en el pasado por un cambio manual de la hora (motivo `TIME_CHANGED`) ni una anterior al último arranque del teléfono;
    *   una alarma pospuesta se programa a la hora más temprana entre la del posponer y la del próximo disparo normal;
    *   no cancela los códigos de los vigilantes.

##### 53. `app/src/androidTest/java/com/app/alarmsets/data/MigrationTest.kt` (crear)
*   **Casos:** en la versión 1 comprueba que el esquema exportado existe y que la base de datos se abre con `MigrationTestHelper`. Cada versión nueva de la base de datos agrega su prueba de migración.

##### 54. `ExampleUnitTest.kt` y `ExampleInstrumentedTest.kt` (borrar)
*   **Por qué:** son ejemplos de la plantilla y no prueban nada.

#### Documentación

##### 55. `CLAUDE.md` (crear)
*   **Cambios:**
    *   La dirección de dependencias `ui → data → engine ← platform`, que comprueba `ArchitectureTest`.
    *   La regla de que nada en el camino de la alarma lee el almacenamiento normal.
    *   Las reglas del motor viven en el plan técnico de este documento; si un archivo del plan detallado dice otra cosa, manda el plan técnico.
    *   Los comandos de compilación y de pruebas.
    *   Un enlace a este documento.
*   **Por qué:** que las sesiones futuras respeten la arquitectura.

### Plan de verificación

*   **Compilación:** `./gradlew assembleDebug`
*   **Pruebas unitarias:** `./gradlew testDebugUnitTest`. Todas en verde antes de cada commit.
*   **Análisis estático:** `./gradlew lint` sin errores nuevos. La frontera de capas la comprueba `ArchitectureTest` dentro de las pruebas unitarias.
*   **Cobertura:** el 90 % o más de las líneas de `engine/` y de la lógica pura de `games/`.
*   **Pruebas en un teléfono real (lista manual al cerrar la fase 1 y antes de publicar):**
    1. una alarma suena con la pantalla bloqueada;
    2. suena después de reiniciar y **sin desbloquear**, con una alarma configurada en `design_default` (el gesto del diseño);
    3. suena tras cambiar la hora y la zona horaria a mano;
    4. suena en modo Doze (`adb shell dumpsys deviceidle force-idle`);
    5. suena con "No molestar" activado;
    6. suena después de actualizar la app instalando encima;
    7. al quitar el permiso de pantalla completa, la notificación y la pantalla de estado avisan;
    8. al dejar que se acabe el tiempo del juego, la dificultad baja y el volumen sube hasta la salida de emergencia;
    9. dos alarmas a la misma hora suenan una después de la otra;
    10. una alarma borrada (o de un grupo borrado) no suena;
    11. al forzar el cierre de la app antes de una alarma y abrirla después, llega la notificación "no sonó";
    12. cada juego en cada dificultad se juega completo sin cerrarse la app;
    13. con una versión de prueba que lanza un error dentro de un juego, la app se cierra y la alarma **vuelve a sonar en pocos segundos** con "mantener presionado";
    14. tras restaurar una copia de seguridad en otro teléfono, no llegan notificaciones falsas de "no sonó";
    15. tras reiniciar sin desbloquear, con un tono del sistema elegido, suena (aunque sea el tono de respaldo);
    16. durante una llamada, la alarma solo vibra y suena al colgar;
    17. con TalkBack activo, el juego se cambia por "mantener presionado" y se puede apagar;
    18. sin permiso de notificaciones, abrir la app mientras suena lleva a la pantalla que suena.
*   **Antes de publicar:** revisión con **app-store-compliance**.

--------------------------------------------------------------------------------

*Borrador hecho con EGM*
