# AlarmSets

App de alarmas para Android (Kotlin, Compose, Hilt, Room). El diseño completo y las reglas están en
[`docs/designs/alarmsets.md`](docs/designs/alarmsets.md). Si un archivo del plan detallado contradice el plan técnico, manda el plan técnico.

## Reglas de arquitectura

- Dependencias: `ui → data → engine ← platform`. `ArchitectureTest` falla si `engine/` importa Android, Dagger, `data/`, `platform/`, `ui/`, `games/` o `designs/`, o si `platform/` importa `data/`, `ui/`, `games/` o `designs/`.
- `engine/` es Kotlin puro; habla con el mundo solo por `engine/ports` (`AlarmStore`, `AlarmScheduler`, `RingOutput`, `PermissionSnapshot`).
- Todo cambio de datos termina en `AlarmReconciler.reconcile()`. Las transiciones de `RingSessionController` que cambian qué se programa (fire, solved, snooze) van seguidas de `reconcile()`.
- Reconciliador y controlador comparten `EngineLock` (un `Mutex`): nunca se pisan.
- Nada del camino de la alarma (engine, platform, pantalla que suena, `AlarmSetsApp`) usa almacenamiento normal: solo el protegido del dispositivo (`createDeviceProtectedStorageContext()`).
- Comprobaciones de versión de Android solo en `platform/`.
- La pantalla de emergencia (`ui/ring/EmergencyHoldScreen.kt`) no usa diseños ni `games/`.
- Textos de la interfaz en `res/values*/strings.xml`, sin nombres de marcas, en 6 idiomas: inglés en `values/` (es el respaldo), español en `values-es/`, más `values-pt-rBR/`, `values-fr/`, `values-de/` y `values-it/`. Todo texto nuevo va en los seis (lint falla si falta uno). Sin punto final en las oraciones.
- Colores solo de `ui/theme/Color.kt` (paleta Dormitorio de noche, acento salvia, y los fondos de la pantalla que suena `RingBackdrops`) y letra Outfit (`res/font/`). Todos los diseños (`designs/Design.kt`: Clásico, Amplio) usan esa misma paleta; solo cambian formas y acomodo. Sus piezas viven en `ui/` y se eligen con `LocalDesign`. Los nombres de diseño son un adjetivo, sin marcas.

## Comandos

- Compilar: `./gradlew assembleDebug`
- Pruebas: `./gradlew testDebugUnitTest` (en verde antes de cada commit)
- Lint: `./gradlew lintDebug`

## Repositorio

Público. Antes de cada push, revisar que no haya claves, contraseñas ni keystores. Los commits usan el correo noreply de GitHub.
