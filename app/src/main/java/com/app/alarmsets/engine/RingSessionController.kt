package com.app.alarmsets.engine

import com.app.alarmsets.engine.model.RingSession
import com.app.alarmsets.engine.model.RingState
import com.app.alarmsets.engine.ports.AlarmScheduler
import com.app.alarmsets.engine.ports.AlarmStore
import com.app.alarmsets.engine.ports.EventType
import com.app.alarmsets.engine.ports.RingOutput
import kotlinx.coroutines.sync.withLock
import java.time.Clock
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Máquina de estados de las alarmas que suenan (reglas 5, 6 y 9).
 * Cada transición corre bajo [EngineLock] y dentro de una transacción.
 * Las que cambian qué hay que programar (fire, solved, snooze) deben ir seguidas de `reconcile()`.
 */
@Singleton
class RingSessionController @Inject constructor(
    private val store: AlarmStore,
    private val scheduler: AlarmScheduler,
    private val output: RingOutput,
    private val clock: Clock,
    private val lock: EngineLock,
) {
    private suspend fun <T> locked(block: suspend () -> T): T =
        lock.mutex.withLock { store.transaction(block) }

    suspend fun onFire(alarmId: Long) = locked {
        store.markFired(alarmId, clock.millis())
        val alarm = store.alarm(alarmId)
        val group = alarm?.groupId?.let { store.group(it) }
        if (alarm == null || !shouldRing(alarm, group)) {
            store.log(EventType.CANCELLED, alarmId, "disparo de una alarma que ya no debe sonar")
            return@locked
        }
        val existing = store.session(alarmId)
        if (existing?.isActive == true) return@locked
        store.log(EventType.FIRED, alarmId, "")
        val now = clock.millis()
        val base = RingSession(
            alarmId = alarmId,
            state = RingState.RINGING,
            snoozeCount = existing?.snoozeCount ?: 0,
            timeoutCount = existing?.timeoutCount ?: 0, // las veces que ya se pospuso sola
            currentDifficulty = alarm.difficulty,
            startedAt = now,
        )
        if (store.sessions().any { it.isActive }) {
            store.saveSession(base.copy(state = RingState.QUEUED, queuedAt = now))
        } else {
            start(base)
        }
    }

    /**
     * Sonó [Timeouts.RING_LIMIT_MS] sin que nadie la apagara: se pospone sola [Timeouts.AUTO_SNOOZES] veces
     * (sin gastar las del usuario) y después se apaga con un aviso. Después hay que llamar a `reconcile()`.
     */
    suspend fun onTimeout(alarmId: Long) = locked {
        val s = store.session(alarmId)?.takeIf { it.isActive } ?: return@locked
        val alarm = store.alarm(alarmId) ?: return@locked
        store.log(EventType.TIMEOUT, alarmId, "")
        if (s.timeoutCount < Timeouts.AUTO_SNOOZES) {
            output.stopRinging(alarmId)
            scheduler.cancelWatchdog(alarmId)
            store.saveSession(
                s.copy(
                    state = RingState.SNOOZED,
                    timeoutCount = s.timeoutCount + 1,
                    currentDifficulty = alarm.difficulty,
                    nextFireAt = clock.millis() + alarm.snoozeMinutes * 60_000L,
                    timerEndsAt = null,
                )
            )
            promoteQueued()
        } else {
            store.turnOffIfOneShot(alarmId)
            output.notifyMissed(alarmId, s.startedAt, unanswered = true)
            endActive(alarmId)
        }
    }

    suspend fun onSolved(alarmId: Long) = locked {
        val s = store.session(alarmId)?.takeIf { it.isActive } ?: return@locked
        store.log(EventType.DISMISSED, alarmId, "")
        store.turnOffIfOneShot(alarmId)
        endActive(s.alarmId)
    }

    /** [minutes]: los que eligió en la pantalla que suena (diseño Amplio); null = los de la alarma. */
    suspend fun onSnooze(alarmId: Long, minutes: Int? = null) = locked {
        val s = store.session(alarmId)?.takeIf { it.isActive } ?: return@locked
        val alarm = store.alarm(alarmId) ?: return@locked
        if (s.snoozeCount >= alarm.snoozeMax) return@locked
        store.log(EventType.SNOOZED, alarmId, "")
        output.stopRinging(alarmId)
        scheduler.cancelWatchdog(alarmId)
        store.saveSession(
            s.copy(
                state = RingState.SNOOZED,
                snoozeCount = s.snoozeCount + 1,
                timeoutCount = 0,
                currentDifficulty = alarm.difficulty,
                nextFireAt = clock.millis() + (minutes?.coerceIn(1, MAX_SNOOZE_MINUTES) ?: alarm.snoozeMinutes) * 60_000L,
                timerEndsAt = null,
            )
        )
        promoteQueued()
    }

    /** El juego guardado no existe: se usa el único respaldo. */
    suspend fun onGameMissing(alarmId: Long) = locked {
        val s = store.session(alarmId)?.takeIf { it.state == RingState.RINGING } ?: return@locked
        store.log(EventType.FAILED, alarmId, "juego desconocido")
        store.saveSession(s.copy(state = RingState.EMERGENCY_HOLD, timerEndsAt = null))
        output.update(alarmId)
    }

    suspend fun onWatchdog(alarmId: Long) = locked {
        val s = store.session(alarmId)?.takeIf { it.isActive }
        if (s == null) {
            scheduler.cancelWatchdog(alarmId)
            return@locked
        }
        if (!output.isRinging(alarmId)) {
            store.log(EventType.FAILED, alarmId, "la app se cerró mientras sonaba")
            store.saveSession(s.copy(state = RingState.EMERGENCY_HOLD, timerEndsAt = null))
            ring(alarmId)
        }
        scheduler.scheduleWatchdog(alarmId, clock.millis() + Timeouts.WATCHDOG_MS)
    }

    /** Regla 9. Después hay que llamar a `reconcile(BOOT)`. */
    suspend fun onBoot() = locked {
        val now = clock.millis()
        val sessions = store.sessions()
        val due = mutableListOf<RingSession>()
        for (s in sessions) {
            val since = when (s.state) {
                RingState.RINGING, RingState.EMERGENCY_HOLD -> s.startedAt
                RingState.SNOOZED -> s.nextFireAt?.takeIf { it <= now } ?: continue
                RingState.QUEUED -> s.startedAt
            }
            if (now - since > Timeouts.STALE_SESSION_MS) {
                store.deleteSession(s.alarmId)
                store.log(EventType.MISSED, s.alarmId, "sesión de hace más de 2 horas al reiniciar")
                output.notifyMissed(s.alarmId, since)
                store.turnOffIfOneShot(s.alarmId)
            } else {
                due += s
            }
        }
        val ordered = due.filter { it.isActive } +
            due.filter { it.state == RingState.SNOOZED }.sortedBy { it.nextFireAt } +
            due.filter { it.state == RingState.QUEUED }.sortedBy { it.queuedAt }
        ordered.forEachIndexed { i, s ->
            if (i == 0) {
                val alarm = store.alarm(s.alarmId)
                start(
                    s.copy(
                        state = if (s.state == RingState.EMERGENCY_HOLD) s.state else RingState.RINGING,
                        startedAt = if (s.isActive) s.startedAt else now,
                        currentDifficulty = if (s.isActive) s.currentDifficulty else alarm?.difficulty ?: s.currentDifficulty,
                        timerEndsAt = null,
                    )
                )
            } else {
                store.saveSession(s.copy(state = RingState.QUEUED, queuedAt = now + i, timerEndsAt = null))
            }
        }
    }

    /** La alarma o su grupo ya no deben sonar. Solo se llama desde dentro del lock (reconciliador). */
    internal suspend fun cancelLocked(alarmId: Long) {
        val s = store.session(alarmId) ?: return
        store.log(EventType.CANCELLED, alarmId, "se apagó la alarma o su grupo")
        if (s.isActive) endActive(alarmId) else store.deleteSession(alarmId)
    }

    private suspend fun start(s: RingSession) {
        store.saveSession(s)
        ring(s.alarmId)
        scheduler.scheduleWatchdog(s.alarmId, clock.millis() + Timeouts.WATCHDOG_MS)
    }

    private suspend fun ring(alarmId: Long) {
        if (!output.startRinging(alarmId)) store.log(EventType.FAILED, alarmId, "Android no dejó iniciar el sonido; lo reintenta el vigilante")
    }

    private suspend fun endActive(alarmId: Long) {
        store.deleteSession(alarmId)
        output.stopRinging(alarmId)
        scheduler.cancelWatchdog(alarmId)
        promoteQueued()
    }

    /** Regla 6: cualquier salida de la que sonaba hace sonar la `QUEUED` más antigua. */
    private suspend fun promoteQueued() {
        val next = store.sessions().filter { it.state == RingState.QUEUED }.minByOrNull { it.queuedAt ?: 0 } ?: return
        val alarm = store.alarm(next.alarmId)
        start(
            next.copy(
                state = RingState.RINGING,
                queuedAt = null,
                currentDifficulty = alarm?.difficulty ?: next.currentDifficulty,
                startedAt = clock.millis(),
            )
        )
    }
}

/** Tope al elegir los minutos de aplazar en la pantalla que suena. */
const val MAX_SNOOZE_MINUTES = 60
