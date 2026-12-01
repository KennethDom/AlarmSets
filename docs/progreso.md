# Avance de AlarmSets

Nota para retomar el trabajo. Última actualización: 1 de diciembre de 2026.

## Dónde vamos

- **Fase 1 (motor) y fase 2 (grupos):** hechas y probadas.
- **Diseño de la maqueta pasado a la app:** tema, barra de abajo (Inicio, Agregar, Ajustes), Inicio con tarjetas de grupo, Agregar (una alarma o un grupo), Ajustes y pantalla que suena con el contador pequeño arriba a la izquierda.
- **Juegos (fase 3):** matemáticas, gato (el usuario juega con O), mantener presionado, globos y deslizar, con sus 3 dificultades.
- **Primer uso:** bienvenida, idioma, uso (crea los grupos Escuela/Trabajo vacíos), juego por defecto y un permiso por pantalla. Notificaciones y ahorro de batería son obligatorios (sin "Ahora no"). No hay pantalla final: "Terminar" lleva a Inicio.
- **Idiomas:** 6 (inglés de respaldo, español, portugués de Brasil, francés, alemán e italiano). Sin punto final en las oraciones.
- Todo compila, las pruebas pasan y lint está limpio. Nada se ha subido a GitHub todavía.

## Decisiones de diseño vigentes

- Tema oscuro: fondo #0E0E0E, tarjetas #1B1B1D, relieve #262628, acento salvia #A6C49F. Tema claro: "Dormitorio de noche" (#F7F5F1, acento #466B41).
- Letra Outfit. Botón principal relleno (casi blanco en oscuro, casi negro en claro); "Anterior" solo con borde.
- Al pulsar no se ilumina ningún recuadro: solo cambia el propio control.
- Íconos de la barra animados por partes (techo de la casa, + y engrane).
- En Inicio, las horas de cada grupo van en el orden en que sonarán; la siguiente lleva borde salvia.
- Ajustes: Tema, Idioma (6, sin "idioma del teléfono"), Vibrar, Estado de las alarmas y Versión. Sin tono por defecto: siempre el del teléfono.

## Pendiente

- Probar todo en el teléfono real (moto g51, Android 11).
- Fase 4: sistema de diseños (`DesignSpec`); hoy hay un solo diseño.
- Revisar con el autor el resto de las pantallas en el emulador.
- Subir los commits a GitHub cuando el autor lo pida (antes, revisar que no haya claves).

## Archivos útiles

- `docs/maqueta/pantallas.html`: copia de la maqueta aprobada (se abre en el navegador).
- `tools/gen_strings.py`: genera los `strings.xml` de los 6 idiomas. Para cambiar o agregar un texto, editar la tabla y correr `python tools/gen_strings.py app/src/main/res`.
- `tools/ring_soon.sh <juego> [dificultad]` y `tools/wait_ring.sh`: en el emulador, hacen sonar una alarma en el siguiente minuto para probar los juegos (`math`, `tictactoe`, `balloons`, `hold`, `design_default`). Bloquear el emulador para que la pantalla aparezca sola.
