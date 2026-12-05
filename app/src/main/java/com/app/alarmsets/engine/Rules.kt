package com.app.alarmsets.engine

import com.app.alarmsets.engine.model.Alarm
import com.app.alarmsets.engine.model.Days
import com.app.alarmsets.engine.model.GameIds
import com.app.alarmsets.engine.model.Group
import com.app.alarmsets.engine.model.RingSession
import com.app.alarmsets.engine.model.RingState
import com.app.alarmsets.engine.model.Difficulty
import com.app.alarmsets.engine.ports.AlarmStore
import kotlinx.coroutines.sync.Mutex
import java.time.Instant
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.ZonedDateTime
import javax.inject.Inject
import javax.inject.Singleton

/** Regla 7: una alarma de una sola vez queda apagada después de su hora, sonara o no. */
suspend fun AlarmStore.turnOffIfOneShot(alarmId: Long) {
    if (alarm(alarmId)?.days == 0) setAlarmEnabled(alarmId, false)
}

/** Regla 1: la única definición de "¿debe sonar?". */
fun shouldRing(alarm: Alarm, group: Group?): Boolean =
    alarm.enabled && (alarm.groupId == null || group?.enabled == true)

/**
 * Regla 2: próximo disparo estrictamente después de [now].
 * Hora inexistente (horario de verano) → primer minuto válido; hora repetida → la primera vez.
 */
fun nextTrigger(alarm: Alarm, now: ZonedDateTime): Instant? {
    val time = LocalTime.of(alarm.hour, alarm.minute)
    // Hasta 14 días: si se descartó la única de la semana, la siguiente puede caer 7 días después de esa.
    for (i in 0..14) {
        val date = now.toLocalDate().plusDays(i.toLong())
        if (alarm.days != 0 && !Days.has(alarm.days, date.dayOfWeek)) continue
        val local = LocalDateTime.of(date, time)
        val transition = now.zone.rules.getTransition(local)
        val zoned = if (transition != null && transition.isGap) {
            transition.dateTimeAfter.atZone(now.zone)
        } else {
            ZonedDateTime.ofLocal(local, now.zone, null) // en un solapamiento, Java elige el primer offset
        }
        if (zoned.isAfter(now) && zoned.toInstant().toEpochMilli() > alarm.skipUntil) return zoned.toInstant()
    }
    return null
}

/** Los números de la regla 5, del vigilante y de la regla 9, en un solo lugar. */
object Timeouts {
    const val WATCHDOG_MS = 10_000L
    const val WATCHDOG_AFTER_CRASH_MS = 2_000L
    const val MISSED_GRACE_MS = 2 * 60_000L
    const val STALE_SESSION_MS = 2 * 60 * 60_000L
    const val GESTURE_MAX_TIMEOUTS = 2
    const val EMERGENCY_HOLD_MS = 3_000L

    fun gameMillis(gameId: String, difficulty: Difficulty): Long = when {
        GameIds.isGesture(gameId) -> 30_000L
        difficulty == Difficulty.EASY -> 30_000L
        difficulty == Difficulty.NORMAL -> 45_000L
        else -> 60_000L
    }

    /** Fracción del volumen de alarma del usuario: 40 % → 70 % → 100 %. */
    fun volume(session: RingSession): Float = when {
        session.state == RingState.EMERGENCY_HOLD -> 1f
        session.timeoutCount == 0 -> 0.4f
        session.timeoutCount == 1 -> 0.7f
        else -> 1f
    }
}

/** El único punto de orden del motor: reconciliador y controlador de sesiones nunca se pisan. */
@Singleton
class EngineLock @Inject constructor() {
    val mutex = Mutex()
}
