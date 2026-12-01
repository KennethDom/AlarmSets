package com.app.alarmsets.engine

import com.app.alarmsets.engine.model.Alarm
import com.app.alarmsets.engine.model.Group
import java.time.ZonedDateTime

/**
 * Regla 4: hay choque si otra alarma que debe sonar tiene la misma hora y minuto, comparte al menos un día
 * y está en otro grupo (o las dos están sin grupo). Una alarma de una sola vez cuenta solo para el día en que va a sonar.
 */
fun conflicts(candidate: Alarm, existing: List<Alarm>, groups: Map<Long, Group>, now: ZonedDateTime): List<Alarm> {
    val days = effectiveDays(candidate, now)
    return existing.filter { other ->
        other.id != candidate.id &&
            other.hour == candidate.hour && other.minute == candidate.minute &&
            (other.groupId != candidate.groupId || other.groupId == null) &&
            shouldRing(other, other.groupId?.let(groups::get)) &&
            effectiveDays(other, now) and days != 0
    }
}

/** Los días de la alarma; para una de una sola vez, solo el día de su próximo disparo. */
private fun effectiveDays(alarm: Alarm, now: ZonedDateTime): Int {
    if (alarm.days != 0) return alarm.days
    val day = nextTrigger(alarm.copy(enabled = true), now)?.atZone(now.zone)?.dayOfWeek ?: return 0
    return 1 shl (day.value - 1)
}

/** Las horas del asistente de rango: de [startMin] a [endMin] (minutos del día) cada [interval] min. Cruza la medianoche si fin < inicio. */
fun rangeTimes(startMin: Int, endMin: Int, interval: Int): List<Int> {
    val end = if (endMin < startMin) endMin + 24 * 60 else endMin
    return (startMin..end step interval).map { it % (24 * 60) }
}

/** Hora de una alarma nueva: la actual redondeada a los siguientes 5 min, en minutos del día. */
fun defaultNewAlarmMinute(now: ZonedDateTime): Int {
    val m = now.hour * 60 + now.minute + 1
    return ((m + 4) / 5 * 5) % (24 * 60)
}

const val MAX_ALARMS = 200
const val MAX_RANGE_ALARMS = 50
