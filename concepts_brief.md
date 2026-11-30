# AlarmSets: alarmas en grupos con juegos para apagarlas

* **Autor:** KennethDom
* **Fecha:** 2026-11-30
* **Estado:** brainstorm cerrado (7 de 7 revisores). Diseño final: docs/designs/alarmsets.md

## Resumen

AlarmSets es una app de alarmas para Android, sin internet, sin cuentas, sin anuncios y sin pagos, pensada para estudiantes, trabajadores y gente que se queda dormida. El problema que resuelve: quien pone muchas alarmas (6:00, 6:05 … 6:30) termina con una lista enorme y tiene que bajar mucho para encontrar una. AlarmSets organiza las alarmas en **grupos** (Escuela, Trabajo, Fin de semana) que se encienden o apagan con un interruptor. Para apagar una alarma hay que resolver un **minijuego** con 3 niveles de dificultad. La app tiene varios **diseños visuales**, que se eligen al empezar. Se publicará en Google Play.

## Análisis (hallazgos de los 7 revisores)

### Lo que más preocupa

1. **Que la alarma suene siempre, a la hora exacta.** Es la parte más difícil y la que más importa: una sola alarma que no suena significa una reseña de 1 estrella. Lo que hay que cubrir:
   - usar `setAlarmClock()` con el permiso `USE_EXACT_ALARM`, que Google Play permite a las apps de alarma y que el usuario no puede quitar;
   - pantalla completa sobre la pantalla de bloqueo (`USE_FULL_SCREEN_INTENT`, que necesita una declaración en Play desde Android 14);
   - permiso de notificaciones desde Android 13 y un servicio en primer plano del tipo correcto mientras suena;
   - **volver a programar todas las alarmas** después de reiniciar el teléfono, cambiar la hora o la zona horaria, o actualizar la app;
   - que suene **antes de desbloquear** el teléfono por primera vez tras un reinicio (almacenamiento "direct boot");
   - el ahorro de batería agresivo de Xiaomi, Samsung o Huawei, que puede matar las alarmas: hay que guiar al usuario para excluir la app;
   - una pantalla de "estado" que avise si falta algún permiso, y un botón de "alarma de prueba en 1 minuto".

2. **El final del ciclo de posponer está mal resuelto.** Si al acabarse el tiempo la alarma se pospone y, después de 3 veces, se apaga del todo, quien no hace nada consigue que la alarma se calle sola. Es lo contrario de lo que busca la app. Además, con "posponer ilimitado", la alarma nunca termina. Y como posponer no pide juego, se puede esquivar el juego siempre.

3. **Nunca definimos si las alarmas se repiten por día de la semana** (lunes a viernes) o si suenan una sola vez. De eso dependen la base de datos, el aviso de alarmas a la misma hora y la meta de 3 toques.

4. **30 segundos no alcanzan en modo difícil**: 3 operaciones, 15 s de presionar, 10 globos rápidos, o un gato que se reinicia con cada empate.

5. **Alcance de la primera versión.** Cuatro juegos por 3 dificultades por varios diseños, cada uno con su propia distribución y su propio gesto, son muchas combinaciones que construir y probar. Un revisor propone lanzar con 1 diseño y 2 juegos. Otro propone de 2 a 3 diseños con piezas compartidas.

### Otros puntos

- **El gesto "por defecto" depende del diseño.** Si cambias el diseño, cambia en silencio cómo apagas todas esas alarmas, sin haberlo practicado antes. Habría que avisar y dejar probarlo.
- **Visibilidad.** Una alarma puede verse "encendida" y no sonar porque su grupo está apagado. La tarjeta debe mostrar el motivo ("grupo apagado"), y la pantalla principal "Próxima alarma: en X h Y min".
- **Olvidar encender un grupo.** Los grupos manuales tienen el riesgo de que el lunes no suene nada. Se puede mitigar sin automatizar: un banner con la próxima alarma y, opcionalmente, un aviso nocturno del tipo "Escuela está apagado y mañana es lunes".
- **Aviso de alarmas a la misma hora.** Tiene que comparar hora **y días**: un lunes a las 6:00 no choca con un sábado a las 6:00. Hay que definir si cuentan las alarmas sin grupo y si se revisa al encender un grupo.
- **Borrar un grupo.** ¿Sus alarmas se borran o pasan a "sin grupo"?
- **Si apagas el grupo mientras la alarma suena o está pospuesta:** se cancela.
- **Accesibilidad.** El gato y los globos necesitan buena vista y precisión con el dedo. Hace falta al menos un método usable con TalkBack (el lector de pantalla), botones de 48dp o más y respetar "reducir movimiento".
- **Riesgo de marca en Google Play.** No usar nombres de fabricantes en la app, la tienda ni las capturas. Los gestos deben ser claramente distintos de los originales.
- **Sonido.** Elegir tono, subir el volumen poco a poco, vibración, qué pasa durante una llamada y en "No molestar".
- **Matemáticas.** Las restas nunca dan negativo. Sin operaciones triviales (+0, −0). Teclado numérico para responder.

### Arquitectura propuesta (decisión técnica, no requiere tu opinión)

- **El motor de la alarma va separado de los diseños y los juegos.** Si un juego o un diseño falla, la alarma sigue sonando y usa un juego de respaldo ("mantener presionado 5 s").
- **Una sola regla decide qué suena:** el interruptor de la alarma **y** el de su grupo. Un solo componente recalcula y vuelve a programar todo cada vez que algo cambia.
- **Estados del sonido explícitos:** programada → sonando → apagada, pospuesta o detenida. Se guardan en disco para sobrevivir si el sistema cierra la app o si se reinicia el teléfono.
- **Juegos y diseños como piezas que se enchufan:** agregar un juego nuevo es un archivo más una línea. Las dificultades están en tablas de datos, no en código lleno de condiciones.
- **Base de datos Room** con identificadores estables y migraciones desde la versión 1. Nunca se borran datos al actualizar.
- **Registro local de eventos** (programada, sonó, pospuesta, apagada) para poder investigar "mi alarma no sonó" sin usar internet.

### Resultado ideal

Toda alarma que el usuario quiere encendida suena, pase lo que pase con el sistema, los reinicios o los olvidos. **Nunca se calla solo porque nadie respondió**, pero siempre existe una salida deliberada de unos segundos para emergencias. El usuario controla los grupos a mano y la app le muestra qué va a sonar mañana. Crear una alarma es elegir la hora y guardar.

## Metas y lo que queda fuera

**Dentro de la primera versión:**
- Grupos con interruptor manual. Alarmas sin grupo. Una alarma pertenece a un solo grupo como máximo.
- Aviso de alarmas a la misma hora en otro grupo encendido.
- Juegos para apagar la alarma, con 3 dificultades y contador de 30 s.
- Posponer configurable.
- Diseños elegibles al empezar y cambiables después.
- Pantalla de inicio que crea un grupo según el uso.
- Funcionamiento 100 % sin internet.
- Meta: 3 toques para crear una alarma y 1 toque para encender o apagar un grupo.

**Fuera:**
- Cuentas de usuario, internet, anuncios y pagos.
- Grupos que se activan solos por día (decisión del autor: se manejan a mano).

## Alternativas descartadas

- **Grupos programados por día de la semana:** descartado por el autor, que prefiere control manual.
- **Que la alarma se apague sola a los 30 s:** descartado porque quien se queda dormido solo tendría que esperar. Se reemplazó por posponer.
- **Alarma que se apaga sola al agotar las veces de posponer:** descartada porque recompensa no hacer nada. Se reemplazó por subir el volumen, bajar la dificultad y dejar una salida de 3 s.
- **"Serie de alarmas" como una sola tarjeta:** descartada por el autor. Prefiere que el rango genere alarmas individuales editables.
- **Mover las alarmas a "sin grupo" al borrar el grupo:** descartado por el autor. Se borran, con una pantalla de confirmación.
- **Lanzar con 1 solo diseño y 2 juegos (propuesta de un revisor):** descartado. Los 4 juegos son el diferenciador; se lanza con 2 o 3 diseños.
- **Copiar exactamente los diseños de Samsung, Motorola o Apple:** descartado por riesgo de rechazo en Google Play. Los diseños serán inspirados, con nombre e identidad propios.

## Decisiones tomadas y pendientes

**Tomadas:**
- Grupos manuales; una alarma pertenece a un solo grupo como máximo; puede haber alarmas sin grupo.
- Suena solo si la alarma **y** su grupo están encendidos.
- Juegos: matemáticas (máximo 2 números), gato con IA débil, mantener presionado, globos y el gesto del diseño. Los 4 primeros con 3 dificultades.
- Contador con rueda (luego ajustado: ver decisiones 2 y 3 abajo).
- Posponer como en Samsung (intervalo y número de veces), 5 min × 3 por defecto. Posponer es un botón sin juego.
- Diseños inspirados en fabricantes, con nombre propio.
- La pantalla de inicio crea un grupo por defecto según el uso.

**Resueltas en la segunda ronda (2026-11-30):**
1. **Días de la semana:** cada alarma elige en qué días se repite (L M M J V S D), como en cualquier reloj. El aviso de alarmas a la misma hora compara hora **y** días.
2. **La alarma nunca se calla sola.** Cuando se acaba el tiempo del juego, sube el volumen y el juego baja un nivel (difícil → normal → fácil). Al final queda una salida de emergencia: mantener presionado 3 s. Siempre hace falta una acción deliberada para apagarla.
3. **El tiempo del juego depende de la dificultad:** fácil 30 s, normal 45 s, difícil 60 s.
4. **Crear alarmas en serie al crear un grupo.** El asistente para crear un grupo pide:
   - hora de inicio, hora de fin e intervalo (por ejemplo, de 6:00 a 6:30 cada 5 min);
   - los días;
   - el minijuego y su dificultad.

   Al tocar "Crear", la app genera **alarmas individuales** (6:00, 6:05 … 6:30) dentro del grupo, en lista vertical, y cada una se puede editar o apagar por separado. No hay una tarjeta de serie: el rango solo es un atajo para crearlas.
5. **Alcance de la primera versión:** los 4 juegos más el gesto del diseño, con 3 dificultades. Entre 2 y 3 diseños. Los demás diseños llegarán en actualizaciones.
6. **Borrar un grupo borra también sus alarmas**, siempre después de una pantalla de confirmación ("¿Seguro? Se borrarán el grupo y sus N alarmas").

7. **El rango del asistente es opcional:** también se puede crear un grupo vacío y agregar alarmas una por una.
8. **Posponer: 3 o 5 veces, sin opción "ilimitado".** Al agotar las veces se aplica la regla del punto 2: nunca se calla sola.

**Estado:** brainstorm cerrado; todas las decisiones están confirmadas por el autor. Siguiente paso: egm-draft.
