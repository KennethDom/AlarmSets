package com.app.alarmsets.engine.model

import java.time.DayOfWeek

data class Group(
    val id: Long,
    val name: String,
    val enabled: Boolean,
    val createdAt: Long,
    /** Clave del ícono que se ve en la tarjeta del grupo. */
    val icon: String = "bell",
)

data class Alarm(
    val id: Long,
    val groupId: Long?,
    val hour: Int,
    val minute: Int,
    /** Bit 0 = lunes … bit 6 = domingo. 0 = suena una sola vez. */
    val days: Int,
    val enabled: Boolean,
    val label: String,
    val dismissGameId: String,
    val difficulty: Difficulty,
    val snoozeMinutes: Int,
    val snoozeMax: Int,
    val ringtone: String?,
    val vibrate: Boolean,
    /** "Descartar": no suena en ninguna hora hasta este instante (epoch ms), incluido; 0 = nada descartado. */
    val skipUntil: Long = 0L,
    /** Fondo de la pantalla que suena en el diseño Amplio (id estable; uno desconocido usa el primero). */
    val background: String = DEFAULT_BACKGROUND,
)

const val DEFAULT_BACKGROUND = "dusk"

object Days {
    const val WEEKDAYS = 0b0011111
    fun has(days: Int, day: DayOfWeek) = days and (1 shl (day.value - 1)) != 0
}

enum class Difficulty(val key: String) {
    EASY("easy"), NORMAL("normal"), HARD("hard");

    /** Un nivel más fácil, o null si ya es fácil. */
    fun easier(): Difficulty? = entries.getOrNull(ordinal - 1)

    companion object {
        fun of(key: String) = entries.firstOrNull { it.key == key } ?: NORMAL
    }
}

enum class RingState { RINGING, QUEUED, SNOOZED, EMERGENCY_HOLD }

data class RingSession(
    val alarmId: Long,
    val state: RingState,
    val snoozeCount: Int = 0,
    /** Veces que se pospuso sola porque nadie la apagó; se reinicia cuando el usuario pospone. */
    val timeoutCount: Int = 0,
    val currentDifficulty: Difficulty,
    val nextFireAt: Long? = null,
    val queuedAt: Long? = null,
    /** Hora del reloj en que empezó a sonar (regla 9). */
    val startedAt: Long,
    /** `elapsedRealtime` en que se acaba el tiempo para apagarla; lo escribe el servicio. */
    val timerEndsAt: Long? = null,
) {
    val isActive get() = state == RingState.RINGING || state == RingState.EMERGENCY_HOLD
}

data class ScheduledId(val alarmId: Long, val at: Long, val firedAt: Long?)

enum class Reason { APP_OPEN, BOOT, TIME_CHANGED, APP_UPDATED, PERMISSION_CHANGED, DATA_CHANGED, RESTORED }

object GameIds {
    const val DESIGN_DEFAULT = "design_default"
    const val HOLD = "hold"
    const val MATH = "math"
    const val TICTACTOE = "tictactoe"
    const val BALLOONS = "balloons"
    fun isGesture(id: String) = id == DESIGN_DEFAULT || id.startsWith("gesture_")
}
