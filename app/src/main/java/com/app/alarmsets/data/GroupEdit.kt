package com.app.alarmsets.data

import com.app.alarmsets.engine.model.Alarm

/**
 * Opciones de grupo: a cada alarma se le pasa solo lo que cambió de [from] a [to]; lo demás (hora, nombre,
 * y lo que cada una tenga distinto) se queda. El desafío va con su dificultad y posponer con sus veces.
 * Si cambian los días, el descarte viejo podría saltarse una que sí debe sonar: se quita, como al guardar una alarma.
 */
internal fun applyGroupEdit(alarm: Alarm, from: Alarm, to: Alarm): Alarm {
    fun <T> pick(field: (Alarm) -> T, current: T): T = if (field(to) != field(from)) field(to) else current
    val days = pick(Alarm::days, alarm.days)
    val (game, difficulty) = pick({ it.dismissGameId to it.difficulty }, alarm.dismissGameId to alarm.difficulty)
    val (snoozeMinutes, snoozeMax) = pick({ it.snoozeMinutes to it.snoozeMax }, alarm.snoozeMinutes to alarm.snoozeMax)
    return alarm.copy(
        days = days,
        ringtone = pick(Alarm::ringtone, alarm.ringtone),
        vibrate = pick(Alarm::vibrate, alarm.vibrate),
        dismissGameId = game, difficulty = difficulty,
        snoozeMinutes = snoozeMinutes, snoozeMax = snoozeMax,
        background = pick(Alarm::background, alarm.background),
        skipUntil = if (days != alarm.days) 0 else alarm.skipUntil,
    )
}
