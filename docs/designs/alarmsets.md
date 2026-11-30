# AlarmSets: alarmas en grupos con juegos para apagarlas

*   **Autor:** KennethDom
*   **Estado:** Propuesto
*   **Fecha:** 2026-11-30

--------------------------------------------------------------------------------

## Visión general

AlarmSets es una app de alarmas para Android (Kotlin, Jetpack Compose y Material 3; funciona desde Android 7, minSdk 24, y apunta a la versión más reciente, targetSdk 37). Se publicará en Google Play. Funciona sin internet y no tiene cuentas, anuncios ni pagos.

La idea central: las alarmas viven en **grupos** con un interruptor manual (Escuela, Trabajo, Fin de semana). Así la lista principal es corta y encender o apagar muchas alarmas es un solo toque. Para apagar una alarma hay que resolver un **minijuego** de dificultad configurable. La app nunca deja de sonar solo porque nadie respondió, pero siempre tiene una salida de emergencia. La apariencia completa de la app se puede cambiar con **diseños** propios.

## El problema

Las apps de reloj que trae el teléfono muestran todas las alarmas en una sola lista. Quien pone muchas alarmas seguidas (6:00, 6:05, 6:10 … 6:30) termina con una lista larga. Para encender una alarma de las 17:00 hay que bajar mucho. Y para dejar de despertarse el fin de semana hay que apagar las alarmas una por una, y el lunes volver a encenderlas una por una.

Además, quien tiene el sueño pesado apaga la alarma medio dormido sin darse cuenta.

**Solución:**
1. Grupos con un interruptor que controla todas sus alarmas.
2. Un asistente que crea muchas alarmas de una vez a partir de un rango ("de 6:00 a 6:30, cada 5 min").
3. Juegos para apagar la alarma que obligan a despertar lo suficiente.
4. Una regla de tiempo que evita tanto quedarse atrapado como que la alarma se calle sola.

**Lo que este diseño admite que no resuelve:**
- Si el usuario **olvida encender un grupo** (por ejemplo "Escuela" el lunes), no sonará. El autor eligió control manual. Este diseño solo lo mitiga mostrando la próxima alarma en la pantalla principal.
- Algunas marcas de teléfonos (Xiaomi, Huawei y otras) pueden **matar la app para ahorrar batería**. Ninguna app lo evita al 100 %. Este diseño guía al usuario para excluir la app del ahorro de batería y ofrece una alarma de prueba.

## Metas

1. **Las alarmas suenan a la hora exacta**:
   - con la pantalla bloqueada y en modo de ahorro de energía (Doze);
   - después de reiniciar el teléfono, incluso antes del primer desbloqueo;
   - tras cambios de hora o de zona horaria;
   - tras actualizar la app.
2. **1 toque** para encender o apagar un grupo desde la pantalla principal.
3. **Máximo 3 toques** para crear una alarma dentro de un grupo, usando valores por defecto (hora → días → guardar).
4. **Crear de 2 a 50 alarmas de una vez** con el asistente de rango al crear un grupo. El rango es opcional.
5. **Que se vea qué va a sonar:**
   - la pantalla principal muestra "Próxima alarma: en X h Y min";
   - cada alarma que no sonará porque su grupo está apagado se ve atenuada y con el motivo.
6. **4 juegos para apagar la alarma** (matemáticas, gato, mantener presionado, globos), con 3 dificultades, más el gesto del diseño activo.
7. **La alarma nunca se calla sola.** Al acabarse el tiempo del juego, sube el volumen y baja la dificultad, hasta llegar a una salida de emergencia: mantener presionado 3 s.
8. **Entre 2 y 3 diseños** al lanzar, elegibles al inicio y cambiables después.
9. **La app pasa la revisión de Google Play** como app de alarmas:
   - permisos de alarma exacta y de pantalla completa declarados;
   - formulario de seguridad de datos con "no se recopilan datos";
   - sin nombres de otras marcas.

## Fuera de alcance

- Cuentas de usuario, sincronización en la nube, internet, anuncios y pagos.
- Grupos que se activan solos según el día. El autor eligió control manual.
- Más de 3 diseños en la primera versión.
- Widgets de pantalla de inicio, Wear OS, alarmas por ubicación y alarmas con música de Spotify u otros servicios.
- Estadísticas de sueño.
- Juegos que usen la cámara o sensores (escanear código QR, sacudir el teléfono). Podrían llegar en una versión futura.

## Preguntas abiertas

- **Nombres y estilo de los 2 o 3 diseños:** se definirán con **unslop** en la fase de diseño visual. No bloquean la arquitectura.
- **Tipo exacto de servicio en primer plano en Android 14+:** se confirmará con la documentación actual de Android antes de programar.

## Recorridos clave del usuario

### Recorrido 1: Primer uso
*   **Dado** que el usuario abre la app por primera vez,
*   **cuando** elige su uso ("Estudiante") y un diseño, y concede los permisos (notificaciones, pantalla completa y exclusión del ahorro de batería),
*   **entonces** la app crea un grupo "Escuela" vacío, aplica el diseño, ofrece crear alarmas en ese grupo y muestra el estado de permisos en verde. Si algún permiso se niega, aparece un aviso en la pantalla principal explicando qué no funcionará.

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
*   **entonces** la alarma sigue sonando: sube el volumen y el juego baja un nivel (difícil → normal → fácil). Luego queda "mantener presionado 3 s". La alarma **nunca se calla sola**.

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
 └──────────────┬──────────────┘
                ▼
 ┌─────────────────────────────┐  a la hora   ┌──────────────────────────┐
 │ Programador de plataforma   │─────────────►│ Receptor de alarma       │
 │  AlarmManager.setAlarmClock │              │  → Servicio "sonando"    │
 └─────────────────────────────┘              │    (primer plano, sonido)│
   también lo llaman: reinicio, cambio de     │  → Pantalla completa     │
   hora/zona, actualización, abrir la app     │    con el juego          │
                                              └──────────────────────────┘
```

El motor de la alarma (reconciliador, programador, receptor y servicio que suena) **no depende de los diseños ni de los juegos**. Si un juego o un diseño falla al cargar, la pantalla que suena usa el juego de respaldo "mantener presionado 5 s" y la alarma sigue sonando.

### Datos (Room)

**Grupo**: `id`, `nombre` (texto que escribió el usuario), `encendido`, `orden`, `creadoEn`.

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

**SesiónDeSonido**: la alarma que está sonando o pospuesta ahora.
- `alarmaId`, `estado`
- `vecesPospuesta`, `dificultadActual`, `nivelVolumen`
- `proximoDisparo`

Se guarda en disco para que sobreviva si Android cierra la app o si el teléfono se reinicia.

**Registro de eventos**: programada, sonó, se mostró, pospuesta, apagada, se acabó el tiempo, falló. Cada entrada guarda el motivo y el estado de los permisos en ese momento. Se conservan como máximo 500 entradas y nunca salen del teléfono.

**Ajustes** (DataStore): `disenoId`, `usoElegido`, `primerUsoHecho`.

**Reglas de los datos:**
- Los juegos, dificultades y diseños se guardan como **textos estables**, nunca como números de posición. Así agregar o quitar uno no rompe datos viejos.
- Migraciones de base de datos desde la versión 1. **Nunca** se borran datos al actualizar.

### Reglas del motor

1. **¿Debe sonar?** `alarma.encendida Y (sin grupo O grupo.encendido)`. Esta regla vive en **una sola función**.
2. **Próximo disparo:** se calcula con `java.time` y la zona horaria actual. Requiere "desugaring" para que funcione en Android 7.
   - Si la hora no existe por el cambio de horario de verano, suena en el primer minuto válido.
   - Si la hora se repite, suena solo la primera vez.
3. **Reconciliador:** cada vez que algo cambia, recalcula todas las alarmas que deben sonar y las vuelve a programar desde cero. Cada alarma tiene un código fijo, así que volver a correrlo no duplica nada. Lo disparan:
   - cualquier cambio en alarmas o grupos;
   - el reinicio del teléfono (también antes del primer desbloqueo);
   - un cambio de hora o de zona horaria;
   - una actualización de la app;
   - un cambio en el permiso de alarmas exactas;
   - abrir la app.
4. **Aviso de choques:** hay choque si otra alarma que debe sonar (de otro grupo o sin grupo) tiene la **misma hora y minuto** y comparte al menos un día. Una alarma de una sola vez cuenta solo para el día en que va a sonar. Se revisa al crear o editar una alarma, al usar el asistente de rango y **al encender un grupo**.
5. **Alarma sonando:**
   - **Tiempo del juego:** 30 s en fácil, 45 s en normal y 60 s en difícil. Se mide con el reloj interno del sistema, que no cambia aunque cambie la hora del teléfono.
   - **Si se acaba el tiempo:** sube el volumen un paso, baja la dificultad un nivel y empieza un juego nuevo.
   - **Después de fácil** queda la salida de emergencia: mantener presionado 3 s, sin límite de tiempo.
   - **Posponer** es un botón aparte. Cuando se agotan las veces permitidas, el botón desaparece.
   - **Si el usuario apaga la alarma o su grupo** mientras suena o está pospuesta, la sesión se cancela.
6. **Dos alarmas a la vez:** la segunda espera en fila y suena en cuanto se apaga o se pospone la primera.
7. **Alarmas de una sola vez:** después de apagarla, la alarma queda apagada pero no se borra.

### Juegos

Todos los juegos cumplen la misma interfaz: `id`, las dificultades que soporta y la pantalla del juego, que recibe un aviso "resuelto".
- La lógica es **Kotlin puro**: el generador de operaciones, la IA del gato y la aparición de los globos. Se puede probar sin teléfono y usa un generador de azar controlable en las pruebas.
- Las dificultades están en una **tabla de datos por juego**, como las del brainstorm.
- **Matemáticas:** resta nunca negativa, sin +0 ni −0, teclado numérico.
- **Gato:** el usuario juega primero; si hay empate, empieza otra partida en cualquier dificultad.
- **Mantener presionado:** si se suelta antes de tiempo, el progreso vuelve a cero y el teléfono vibra.
- **Globos:** respetan la opción del sistema "reducir movimiento".
- Todos los botones y objetivos miden al menos 48dp.
- El **gesto del diseño** es un juego más del registro. El valor `"design_default"` se resuelve **al sonar**. Al cambiar de diseño, la app avisa que cambia el gesto y deja probarlo.
- **Agregar un juego nuevo** = un archivo nuevo más una línea en el registro.

### Diseños

Un diseño (`DesignSpec`) tiene tres partes:
- colores, tipografía y formas de Material 3;
- piezas de pantalla reemplazables: tarjeta de alarma, encabezado de grupo y marco de la pantalla que suena;
- el `id` de su gesto.

Las pantallas contienen la lógica; los diseños solo rellenan esas piezas. Si un diseño no trae alguna pieza, se usa la versión por defecto. En el código, los textos y la tienda no aparecen nombres de fabricantes.

### Permisos y plataforma

Todo lo que depende de la versión de Android vive en **un solo lugar** (`PlatformAlarmScheduler` y `PermissionGate`). No hay comprobaciones de versión repartidas por el código.

| Necesidad | Cómo |
|---|---|
| Alarma exacta | `setAlarmClock()` + `USE_EXACT_ALARM` (declarado en Play como app de alarmas); en Android 12 se usa `SCHEDULE_EXACT_ALARM` comprobando `canScheduleExactAlarms()` |
| Pantalla completa sobre el bloqueo | `USE_FULL_SCREEN_INTENT` (declaración en Play desde Android 14); si se niega, notificación con aviso de "permiso faltante" |
| Notificaciones | `POST_NOTIFICATIONS` (Android 13+) |
| Sonar con la app cerrada | Servicio en primer plano del tipo que corresponda en Android 14+ (se confirmará con la documentación actual) + `WAKE_LOCK` |
| Reinicio antes del desbloqueo | Receptores `directBootAware` y base de datos en almacenamiento protegido del dispositivo |
| Sonido | `AudioAttributes.USAGE_ALARM`, así suena aunque esté activo "No molestar" |
| Ahorro de batería | Se pide la exclusión en el primer uso y se ofrece el enlace a los ajustes de la marca |

**Pantalla de estado:** muestra cada permiso en verde o rojo, la próxima alarma según Android (`getNextAlarmClock()`) comparada con la base de datos, el botón "Alarma de prueba en 1 min" y "Exportar registro".

### Decisiones del autor (se completan una por una)

- **D1 Estructura del proyecto:** **un solo módulo** (`app/`) con paquetes `engine/`, `data/`, `games/`, `designs/`, `ui/` y `platform/`. Regla: `engine/` y `platform/` nunca importan nada de `ui/`, `games/` ni `designs/`. Se vigila en las revisiones de código, porque el compilador no lo impide.
- **D2 Cómo se conectan las piezas:** **Hilt**, con KSP. Los juegos y los diseños se registran con multibinding (`@IntoMap` con su id de texto), así agregar uno no toca el registro central. El reloj (`Clock`) y el generador de azar (`Random`) se inyectan para poder reemplazarlos en las pruebas.
- **D3 Hasta dónde sube el volumen:** **hasta el volumen de alarma del usuario, nunca más.** Empieza al 40 % de ese volumen y sube por pasos (40 % → 70 % → 100 %) cada vez que se acaba el tiempo del juego. La app nunca cambia el volumen del sistema. Si el volumen de alarma del usuario está muy bajo (≤ 20 %), la pantalla de estado lo muestra como advertencia.
- **D4 Tonos:** **solo los del sistema**, con el selector de Android (`RingtoneManager.ACTION_RINGTONE_PICKER`, tipo alarma). Si no se elige ninguno, se usa el tono de alarma por defecto del teléfono. Si el tono guardado ya no existe o falla al reproducirse, suena el tono por defecto; si ese también falla, se usa un tono de respaldo incluido en la app (un solo archivo corto, para que nunca haya silencio) y se anota en el registro de eventos.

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
*   **Motivo del descarte:** Rechazada por el autor: un solo módulo con paquetes; la separación se vigila en las revisiones de código.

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

--------------------------------------------------------------------------------

## Requisitos no funcionales

- **Privacidad:** no se recopila ni se envía ningún dato. El registro de eventos se queda en el teléfono y solo sale si el usuario lo exporta a mano. Formulario de seguridad de datos de Play: "no se recopilan datos".
- **Fiabilidad:** que la alarma suene a la hora es más importante que cualquier otra función. Ningún cambio de diseño ni de juego puede tocar `engine/` o `platform/` sin pruebas de esas carpetas.
- **Actualizaciones:** Play no permite volver a una versión anterior. Un error solo se corrige publicando otra versión. Por eso las migraciones de la base de datos se prueban y nunca se usa `fallbackToDestructiveMigration`.
- **Copia de seguridad:** se mantiene la copia automática de Android. Después de restaurar, el primer arranque corre el reconciliador y vuelve a revisar los permisos.

### Mejoras futuras

- Juegos con sensores: sacudir el teléfono, escanear un código QR.
- Recordatorio nocturno opcional del tipo "Escuela está apagado y mañana es lunes".
- Widget con la próxima alarma.
- Más diseños.
- Traducción a inglés y portugués.

--------------------------------------------------------------------------------

## Plan de implementación detallado

Paquete base: `com.app.alarmsets`. Ruta base del código: `app/src/main/java/com/app/alarmsets/` (abreviada como `…/`). Las pruebas unitarias van en `app/src/test/java/com/app/alarmsets/` (abreviada como `test/…/`).

### Valores por defecto (para cumplir la meta de 3 toques)

| Campo | Valor por defecto |
|---|---|
| Hora de una alarma nueva | la hora actual redondeada a los siguientes 5 min |
| Días | los días de la última alarma creada en ese grupo; si es la primera, lunes a viernes |
| Juego | `design_default` (el gesto del diseño) |
| Dificultad | normal |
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
    *   Agregar Room (runtime, ktx, compiler), Hilt (android, compiler, navigation-compose), KSP, DataStore Preferences, Navigation Compose, lifecycle-viewmodel-compose, `desugar_jdk_libs`, kotlinx-coroutines-test, Turbine y Robolectric.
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
    *   `testOptions.unitTests.isIncludeAndroidResources = true` para Robolectric.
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
        *   notificaciones y servicio: `POST_NOTIFICATIONS`, `FOREGROUND_SERVICE` y el subtipo de servicio en primer plano que se confirme;
        *   sistema: `WAKE_LOCK`, `RECEIVE_BOOT_COMPLETED`, `VIBRATE` y `REQUEST_IGNORE_BATTERY_OPTIMIZATIONS`.
    *   `android:name=".AlarmSetsApp"`.
    *   **Componentes:**
        *   `AlarmReceiver` (no exportado, `directBootAware`);
        *   `SystemEventsReceiver` (exportado, con `directBootAware`), que escucha `BOOT_COMPLETED`, `LOCKED_BOOT_COMPLETED`, `MY_PACKAGE_REPLACED`, `TIME_SET`, `TIMEZONE_CHANGED` y `SCHEDULE_EXACT_ALARM_PERMISSION_STATE_CHANGED`;
        *   `RingingService` (`directBootAware`, con su tipo de primer plano);
        *   `RingActivity` (`showWhenLocked`, `turnScreenOn`, `excludeFromRecents`, `launchMode="singleInstance"`, `directBootAware`).
*   **Por qué:** sin esto la alarma no suena con el teléfono bloqueado ni después de un reinicio.

##### 6. `app/src/main/res/values/strings.xml` (modificar)
*   **Tipo:** textos.
*   **Cambios:** todos los textos de la interfaz en español, sin nombres de marcas.
*   **Por qué:** dejar la app lista para traducir en el futuro y cumplir la regla de Play.

##### 7. `app/src/main/res/raw/fallback_alarm.ogg` (crear)
*   **Tipo:** sonido.
*   **Cambios:** un tono corto, generado por nosotros o con licencia CC0.
*   **Por qué:** es el respaldo de D4 para que nunca haya silencio.

##### 8. `app/src/main/res/xml/backup_rules.xml` y `data_extraction_rules.xml` (modificar)
*   **Tipo:** reglas de copia de seguridad.
*   **Cambios:** incluir la base de datos y DataStore, y excluir el registro de eventos.
*   **Por qué:** restaurar las alarmas y los ajustes, pero no el registro, que no sirve en otro teléfono.

#### Arranque

##### 9. `…/AlarmSetsApp.kt` (crear)
*   **Tipo:** clase `Application` con `@HiltAndroidApp`.
*   **Cambios:** crear los canales de notificación ("Alarma sonando" con importancia alta y categoría alarma, "Estado"). Al arrancar, llamar al reconciliador en segundo plano.
*   **Por qué:** es el punto de entrada de Hilt y el lugar para revisar las alarmas al abrir la app.

##### 10. `…/MainActivity.kt` (modificar)
*   **Tipo:** actividad principal.
*   **Cambios:** `@AndroidEntryPoint`. Contiene el `NavHost` (primer uso → inicio → editor, asistente, ajustes y estado) y aplica el diseño activo con `AlarmSetsTheme(designSpec)`.
*   **Por qué:** reemplazar la pantalla de ejemplo de la plantilla.

#### Datos (`…/data/`)

##### 11. `data/db/AppDatabase.kt` (crear)
*   **Tipo:** base de datos Room, versión 1.
*   **Cambios:**
    *   Entidades: `GroupEntity`, `AlarmEntity`, `RingSessionEntity` y `EventLogEntity`.
    *   Se crea en almacenamiento protegido del dispositivo (`createDeviceProtectedStorageContext()`). Si existe una copia en el almacenamiento normal, se mueve una sola vez.
    *   Sin migración destructiva.
*   **Por qué:** la alarma tiene que poder leerse antes del primer desbloqueo.

##### 12. `data/db/GroupEntity.kt`, `AlarmEntity.kt`, `RingSessionEntity.kt`, `EventLogEntity.kt` (crear)
*   **Tipo:** tablas.
*   **Cambios:**
    *   Los campos del plan técnico.
    *   `AlarmEntity.groupId` es una clave foránea con `onDelete = CASCADE`.
    *   Índices en `groupId` y en `(hour, minute)`.
    *   `dismissGameId` y `difficulty` se guardan como `String`.
*   **Por qué:** es el modelo de datos acordado.

##### 13. `data/db/GroupDao.kt`, `AlarmDao.kt`, `RingSessionDao.kt`, `EventLogDao.kt` (crear)
*   **Tipo:** consultas.
*   **Cambios:**
    *   `Flow` de grupos con sus alarmas.
    *   Inserción en lote, para el asistente de rango.
    *   Borrar un grupo, que borra sus alarmas en cascada.
    *   El registro de eventos recorta a 500 entradas en cada inserción.
*   **Por qué:** dar acceso a los datos a las pantallas y al motor.

##### 14. `data/AlarmRepository.kt` (crear)
*   **Tipo:** repositorio.
*   **Cambios:**
    *   Crear, editar, borrar, encender y apagar alarmas y grupos.
    *   Crear alarmas por rango.
    *   Revisar choques llamando a `engine/ConflictChecker`.
    *   Después de **cada** cambio, llamar a `AlarmReconciler.reconcile()`.
*   **Por qué:** es el único camino para cambiar datos, así nunca se olvida reprogramar.

##### 15. `data/SettingsRepository.kt` (crear)
*   **Tipo:** DataStore de preferencias.
*   **Cambios:** `designId`, `purpose`, `onboardingDone` y `lastDaysUsedPerGroup`.
*   **Por qué:** guardar los ajustes que no son alarmas.

##### 16. `data/EventLogger.kt` (crear)
*   **Tipo:** registro.
*   **Cambios:** `log(type, alarmId?, reason, permissionsSnapshot)` y exportar como texto mediante un `Intent` de compartir.
*   **Por qué:** investigar "mi alarma no sonó" sin usar internet.

#### Motor (`…/engine/`): sin dependencias de UI, juegos ni diseños

##### 17. `engine/model/` (crear): `Alarm`, `Group`, `Days` (máscara de bits con sus utilidades), `Difficulty` y `RingState`
*   **Tipo:** modelos puros de Kotlin.
*   **Por qué:** separar las reglas de Room para poder probarlas sin Android.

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
*   **Cambios:** `reconcile()`:
    1. lee todo de la base de datos;
    2. calcula qué debe sonar y cuándo;
    3. cancela y vuelve a programar cada alarma por su `id` estable;
    4. respeta las sesiones pospuestas;
    5. cancela las sesiones de alarmas que ya no deben sonar.

    Usa un mutex para que dos llamadas no se pisen.
*   **Por qué:** es la única fuente de verdad para la programación.

##### 22. `engine/RingSessionController.kt` (crear)
*   **Tipo:** máquina de estados.
*   **Cambios:**
    *   Estados: `Ringing(difficulty, volumeStep)`, `Snoozed(count, until)`, `EmergencyHold`, `Dismissed`.
    *   Transiciones: `onTimeout`, `onSolved`, `onSnooze`, `onAlarmDisabled`.
    *   Una fila de espera para alarmas simultáneas.
    *   Guarda el estado en `RingSessionEntity` en cada cambio.
*   **Por qué:** las reglas de tiempo, volumen, dificultad y posponer, que tienen que sobrevivir aunque Android cierre la app.

##### 23. `engine/Timeouts.kt` (crear)
*   **Tipo:** tabla.
*   **Cambios:** fácil 30 s, normal 45 s y difícil 60 s. Pasos de volumen: 40 %, 70 % y 100 %.
*   **Por qué:** que los números estén en un solo lugar.

#### Plataforma (`…/platform/`): el único lugar con comprobaciones de versión de Android

##### 24. `platform/PlatformAlarmScheduler.kt` (crear)
*   **Tipo:** interfaz más implementación con `AlarmManager.setAlarmClock()`.
*   **Cambios:**
    *   `PendingIntent` con `requestCode = alarmId` y `FLAG_IMMUTABLE`.
    *   El "show intent" abre la app.
    *   `nextSystemAlarm()` envuelve `getNextAlarmClock()`.
*   **Por qué:** aislar `AlarmManager` para poder reemplazarlo en las pruebas.

##### 25. `platform/PermissionGate.kt` (crear)
*   **Tipo:** consulta de estado.
*   **Cambios:** alarma exacta, pantalla completa (`canUseFullScreenIntent()` en 34+), notificaciones, exclusión del ahorro de batería y volumen de alarma bajo (≤ 20 %). Cada uno con un `Intent` que abre la pantalla de ajustes correcta.
*   **Por qué:** la pantalla de estado y el primer uso dependen de esto.

##### 26. `platform/AlarmReceiver.kt` (crear)
*   **Tipo:** `BroadcastReceiver`.
*   **Cambios:** recibe el disparo, registra el evento e inicia `RingingService` como servicio en primer plano.
*   **Por qué:** es el punto de entrada cuando llega la hora.

##### 27. `platform/SystemEventsReceiver.kt` (crear)
*   **Tipo:** `BroadcastReceiver`.
*   **Cambios:** con cualquiera de los 6 eventos del sistema llama a `reconcile()` usando `goAsync()`.
*   **Por qué:** volver a programar las alarmas tras un reinicio, un cambio de hora o una actualización.

##### 28. `platform/RingingService.kt` (crear)
*   **Tipo:** servicio en primer plano.
*   **Cambios:**
    *   Notificación con `fullScreenIntent` hacia `RingActivity`.
    *   Reproduce el tono con `USAGE_ALARM`. La cadena de respaldo es: tono elegido → tono por defecto → `fallback_alarm.ogg`.
    *   Volumen según el paso actual; vibración.
    *   Wake lock.
    *   Recibe las órdenes del controlador de sesión.
*   **Por qué:** sonar aunque la app esté cerrada y la pantalla apagada.

##### 29. `platform/BatteryOptimizationHelper.kt` (crear)
*   **Tipo:** utilidad.
*   **Cambios:** abrir la petición de exclusión del ahorro de batería y la pantalla de batería de la marca cuando se conozca (Xiaomi, Huawei, Samsung, Oppo, Vivo), o la general si no.
*   **Por qué:** contrarrestar el cierre de la app por ahorro de batería.

##### 30. `platform/di/PlatformModule.kt`, `…/data/di/DataModule.kt` (crear)
*   **Tipo:** módulos de Hilt.
*   **Cambios:** proveer la base de datos, los DAOs, DataStore, `Clock`, `Random`, `AlarmManager` y `PlatformAlarmScheduler`.
*   **Por qué:** es la decisión D2.

#### Juegos (`…/games/`)

##### 31. `games/DismissGame.kt` (crear)
*   **Tipo:** interfaz.
*   **Cambios:** `id: String`, `supportedDifficulties` y `@Composable Content(difficulty, random, onSolved, onProgress)`.
*   **Por qué:** es el contrato común de todos los juegos.

##### 32. `games/GameRegistry.kt` (crear)
*   **Tipo:** registro.
*   **Cambios:** `Map<String, DismissGame>` armado por Hilt con `@IntoMap`. `resolve(id, designSpec)` traduce `design_default` al gesto del diseño. Si el id no existe, devuelve `hold`.
*   **Por qué:** agregar un juego es un archivo más, y siempre hay un respaldo.

##### 33. `games/math/MathProblemGenerator.kt` y `MathGame.kt` (crear)
*   **Tipo:** lógica pura más su pantalla.
*   **Cambios:**
    *   **Fácil:** números de 1 dígito.
    *   **Normal:** 2 dígitos.
    *   **Difícil:** 2 dígitos con llevada o préstamo, 3 operaciones seguidas.
    *   Nunca hay resultado negativo, ni +0, ni −0. Se responde con teclado numérico.
*   **Por qué:** el juego de matemáticas.

##### 34. `games/tictactoe/TicTacToeAi.kt` y `TicTacToeGame.kt` (crear)
*   **Tipo:** lógica pura más su pantalla.
*   **Cambios:**
    *   **Fácil:** la IA juega al azar.
    *   **Normal:** bloquea el 50 % de las veces.
    *   **Difícil:** bloquea el 85 % de las veces y nunca juega la jugada perfecta.
    *   El usuario empieza. Si hay empate, empieza otra partida.
*   **Por qué:** el gato que el usuario siempre puede ganar.

##### 35. `games/hold/HoldGame.kt` (crear)
*   **Tipo:** pantalla.
*   **Cambios:** 5, 10 o 15 s según la dificultad. Si se suelta, vuelve a cero y vibra. Con parámetro de 3 s, es también la salida de emergencia.
*   **Por qué:** el juego de mantener presionado y la salida de emergencia.

##### 36. `games/balloons/BalloonSpawner.kt` y `BalloonsGame.kt` (crear)
*   **Tipo:** lógica pura más su pantalla.
*   **Cambios:** 3, 6 o 10 globos según la dificultad (más rápidos en difícil). Área táctil ≥ 48dp. Respeta "reducir movimiento".
*   **Por qué:** el juego de los globos.

##### 37. `games/di/GamesModule.kt` (crear)
*   **Tipo:** módulo de Hilt.
*   **Cambios:** registrar los juegos con `@IntoMap @StringKey`.

#### Diseños (`…/designs/`)

##### 38. `designs/DesignSpec.kt` (crear)
*   **Tipo:** modelo.
*   **Cambios:** `id`, `ColorScheme` (claro y oscuro), `Typography`, `Shapes`, `gestureGameId` y las piezas `AlarmCard`, `GroupHeader` y `RingScaffold`. Cada pieza tiene una versión por defecto.
*   **Por qué:** cambiar el diseño sin tocar la lógica.

##### 39. `designs/DesignRegistry.kt` y `designs/di/DesignsModule.kt` (crear)
*   **Tipo:** registro.
*   **Cambios:** igual que el de los juegos. Si el id no existe, se usa el diseño base.

##### 40. `designs/base/` (crear)
*   **Tipo:** diseño base, con Material 3 neutro y el gesto "deslizar".
*   **Por qué:** es el respaldo y la referencia. En la fase 4 se agregan 1 o 2 diseños más con **unslop**, cada uno en su carpeta `designs/<id>/`.

##### 41. `ui/theme/Theme.kt`, `Color.kt`, `Type.kt` (modificar)
*   **Tipo:** tema.
*   **Cambios:** `AlarmSetsTheme(designSpec)` aplica el `ColorScheme`, la tipografía y las formas del diseño activo, y expone las piezas por `CompositionLocal`.
*   **Por qué:** conectar los diseños con Compose.

#### Pantallas (`…/ui/`)

##### 42. `ui/home/HomeScreen.kt` y `HomeViewModel.kt` (crear)
*   **Cambios:**
    *   Banner "Próxima alarma: en X h Y min" y aviso de permisos en rojo.
    *   Lista de grupos plegables con su interruptor (1 toque) y una sección "Sin grupo".
    *   Las alarmas que no sonarán se ven atenuadas y dicen "grupo apagado".
    *   Botón flotante: "Nueva alarma" o "Nuevo grupo".
*   **Por qué:** cumplir la meta de 1 toque y la de ver qué va a sonar.

##### 43. `ui/editor/AlarmEditorScreen.kt` y `AlarmEditorViewModel.kt` (crear)
*   **Cambios:**
    *   Selector de hora y días; guardar.
    *   Una sección "Más opciones" plegada: juego, dificultad, posponer, tono, vibración, etiqueta y grupo.
    *   Diálogo de choque antes de guardar.
*   **Por qué:** cumplir la meta de 3 toques.

##### 44. `ui/groupwizard/GroupWizardScreen.kt` y `GroupWizardViewModel.kt` (crear)
*   **Cambios:**
    *   Pide nombre; luego, opcionalmente, inicio, fin e intervalo (1, 2, 5, 10, 15 o 30 min); días; juego y dificultad.
    *   Muestra "Se crearán N alarmas" (máximo 50) y el diálogo de choques. Luego crea las alarmas.
*   **Por qué:** la decisión 4 del brainstorm.

##### 45. `ui/group/DeleteGroupDialog.kt` (crear)
*   **Cambios:** "¿Seguro? Se borrarán el grupo X y sus N alarmas".
*   **Por qué:** la decisión 6 del brainstorm.

##### 46. `ui/ring/RingActivity.kt`, `RingScreen.kt` y `RingViewModel.kt` (crear)
*   **Cambios:**
    *   Actividad sobre la pantalla de bloqueo.
    *   Anillo con la cuenta atrás y el número de segundos en el centro.
    *   El juego que toca, según `GameRegistry.resolve`.
    *   Botón "Posponer" separado del área del juego, que se oculta al agotar las veces.
    *   El estado vive en `RingSessionController` y sobrevive a la rotación y a que Android cierre la app.
    *   Si el juego falla al mostrarse, se usa `hold`.
*   **Por qué:** es la pantalla más importante de la app.

##### 47. `ui/onboarding/OnboardingScreen.kt` y `OnboardingViewModel.kt` (crear)
*   **Cambios:**
    1. Uso (se puede saltar).
    2. Diseño, con vista previa.
    3. Permisos, uno por uno, explicando para qué sirve cada uno.
    4. Ahorro de batería.
    5. Crea el grupo según la tabla de valores por defecto.
*   **Por qué:** el recorrido 1.

##### 48. `ui/status/StatusScreen.kt` y `StatusViewModel.kt` (crear)
*   **Cambios:**
    *   Permisos en verde o rojo, con un botón para arreglar cada uno.
    *   La próxima alarma según Android comparada con la base de datos.
    *   "Alarma de prueba en 1 min" y "Exportar registro".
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
    *   dos alarmas a la vez.

##### 51. `test/…/games/MathProblemGeneratorTest.kt`, `TicTacToeAiTest.kt`, `BalloonSpawnerTest.kt` (crear)
*   **Casos:**
    *   nunca hay resultados negativos ni +0 / −0;
    *   los rangos de cada dificultad se respetan;
    *   en 1000 partidas simuladas con semilla fija, un jugador que juega bien gana siempre en fácil y en normal, y nunca pierde en difícil;
    *   la cantidad de globos por dificultad es la correcta.

##### 52. `test/…/engine/AlarmReconcilerTest.kt` (crear, Robolectric)
*   **Casos:** volver a correrlo no duplica alarmas; cancela las que ya no deben sonar; respeta las sesiones pospuestas.

##### 53. `app/src/androidTest/java/com/app/alarmsets/data/MigrationTest.kt` (crear)
*   **Casos:** existe desde la versión 1 como plantilla. Cada versión nueva de la base de datos agrega su prueba de migración.

##### 54. `ExampleUnitTest.kt` y `ExampleInstrumentedTest.kt` (borrar)
*   **Por qué:** son ejemplos de la plantilla y no prueban nada.

#### Documentación

##### 55. `CLAUDE.md` (crear)
*   **Cambios:**
    *   La regla de que `engine/` y `platform/` no importan nada de UI, juegos ni diseños.
    *   Los comandos de compilación y de pruebas.
    *   Un enlace a este documento.
*   **Por qué:** que las sesiones futuras respeten la arquitectura.

##### 56. `docs/designs/alarmsets.md` (crear al finalizar este borrador)
*   **Por qué:** es la copia final de este diseño.

### Plan de verificación

*   **Compilación:** `./gradlew assembleDebug`
*   **Pruebas unitarias:** `./gradlew testDebugUnitTest`. Todas en verde antes de cada commit.
*   **Análisis estático:** `./gradlew lint` sin errores nuevos. Se busca a mano que ningún archivo de `engine/` ni de `platform/` importe `ui`, `games` o `designs`.
*   **Cobertura:** el 90 % o más de las líneas de `engine/` y de la lógica pura de `games/`.
*   **Pruebas en un teléfono real (lista manual al cerrar la fase 1 y antes de publicar):**
    1. una alarma suena con la pantalla bloqueada;
    2. suena después de reiniciar y **sin desbloquear**;
    3. suena tras cambiar la hora y la zona horaria a mano;
    4. suena en modo Doze (`adb shell dumpsys deviceidle force-idle`);
    5. suena con "No molestar" activado;
    6. suena después de actualizar la app instalando encima;
    7. al quitar el permiso de pantalla completa, la notificación y la pantalla de estado avisan;
    8. al dejar que se acabe el tiempo del juego, la dificultad baja y el volumen sube hasta la salida de emergencia;
    9. dos alarmas a la misma hora suenan una después de la otra.
*   **Antes de publicar:** revisión con **app-store-compliance**.

--------------------------------------------------------------------------------

*Borrador hecho con EGM*
