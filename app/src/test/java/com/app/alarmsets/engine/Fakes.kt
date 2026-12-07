package com.app.alarmsets.engine

import com.app.alarmsets.engine.model.Alarm
import com.app.alarmsets.engine.model.Difficulty
import com.app.alarmsets.engine.model.GameIds
import com.app.alarmsets.engine.model.Group
import com.app.alarmsets.engine.model.RingSession
import com.app.alarmsets.engine.model.ScheduledId
import com.app.alarmsets.engine.ports.AlarmScheduler
import com.app.alarmsets.engine.ports.AlarmStore
import com.app.alarmsets.engine.ports.RingOutput
import java.time.Clock
import java.time.Instant
import java.time.ZoneId
import java.time.ZonedDateTime

class MutableClock(var now: Instant, private val zone: ZoneId = ZoneId.of("America/Mexico_City")) : Clock() {
    override fun getZone() = zone
    override fun withZone(zone: ZoneId) = MutableClock(now, zone)
    override fun instant() = now
    fun advance(ms: Long) { now = now.plusMillis(ms) }
}

class FakeStore : AlarmStore {
    val alarms = mutableMapOf<Long, Alarm>()
    val groups = mutableMapOf<Long, Group>()
    val sessions = mutableMapOf<Long, RingSession>()
    var scheduled = listOf<ScheduledId>()
    val events = mutableListOf<Pair<String, Long?>>()

    override suspend fun <T> transaction(block: suspend () -> T) = block()
    override suspend fun alarms() = alarms.values.toList()
    override suspend fun groups() = groups.values.toList()
    override suspend fun alarm(id: Long) = alarms[id]
    override suspend fun group(id: Long) = groups[id]
    override suspend fun setAlarmEnabled(id: Long, enabled: Boolean) { alarms[id]?.let { alarms[id] = it.copy(enabled = enabled) } }
    override suspend fun sessions() = sessions.values.toList()
    override suspend fun session(alarmId: Long) = sessions[alarmId]
    override suspend fun saveSession(session: RingSession) { sessions[session.alarmId] = session }
    override suspend fun deleteSession(alarmId: Long) { sessions.remove(alarmId) }
    override suspend fun setTimer(alarmId: Long, endsAt: Long?) { sessions[alarmId]?.let { sessions[alarmId] = it.copy(timerEndsAt = endsAt) } }
    override suspend fun scheduledIds() = scheduled
    override suspend fun replaceScheduledIds(ids: List<ScheduledId>) { scheduled = ids }
    override suspend fun markFired(alarmId: Long, at: Long) { scheduled = scheduled.map { if (it.alarmId == alarmId) it.copy(firedAt = at) else it } }
    override suspend fun log(type: String, alarmId: Long?, reason: String) { events += type to alarmId }
}

class FakeScheduler(var bootTime: Long = 0) : AlarmScheduler {
    val alarms = mutableMapOf<Long, Long>()
    val watchdogs = mutableMapOf<Long, Long>()
    /** Alarmas que Android no deja programar (sin permiso de alarmas exactas, por ejemplo). */
    val refused = mutableSetOf<Long>()
    override fun schedule(alarmId: Long, at: Long): Boolean {
        if (alarmId in refused) return false
        alarms[alarmId] = at
        return true
    }
    override fun cancel(alarmId: Long) { alarms.remove(alarmId) }
    override fun scheduleWatchdog(alarmId: Long, at: Long) { watchdogs[alarmId] = at }
    override fun cancelWatchdog(alarmId: Long) { watchdogs.remove(alarmId) }
    override fun bootTimeMillis() = bootTime
}

class FakeOutput : RingOutput {
    /** Lo que suena ahora, como lo vería el servicio en este proceso. */
    var ringing: Long? = null
    val missed = mutableListOf<Pair<Long, Long>>()
    val unanswered = mutableListOf<Long>()
    /** Android no deja iniciar el servicio que suena (desde segundo plano, por ejemplo). */
    var refuseStart = false
    override fun startRinging(alarmId: Long): Boolean {
        if (refuseStart) return false
        ringing = alarmId
        return true
    }
    override fun update(alarmId: Long) {}
    override fun stopRinging(alarmId: Long) { if (ringing == alarmId) ringing = null }
    override fun isRinging(alarmId: Long) = ringing == alarmId
    override fun notifyMissed(alarmId: Long, at: Long, unanswered: Boolean) {
        if (unanswered) this.unanswered += alarmId else missed += alarmId to at
    }
}

fun alarm(
    id: Long, hour: Int = 6, minute: Int = 0, days: Int = 0, groupId: Long? = null, enabled: Boolean = true,
    game: String = GameIds.HOLD, difficulty: Difficulty = Difficulty.HARD, snoozeMax: Int = 3,
) = Alarm(id, groupId, hour, minute, days, enabled, "", game, difficulty, 5, snoozeMax, null, true)

/** Un mundo de prueba: lunes 2026-11-30 05:00 en Ciudad de México. */
class World {
    val clock = MutableClock(ZonedDateTime.of(2026, 11, 30, 5, 0, 0, 0, ZoneId.of("America/Mexico_City")).toInstant())
    val store = FakeStore()
    val scheduler = FakeScheduler()
    val output = FakeOutput()
    private val lock = EngineLock()
    val controller = RingSessionController(store, scheduler, output, clock, lock)
    val reconciler = AlarmReconciler(store, scheduler, output, controller, clock, lock)

    fun add(vararg a: Alarm) = a.forEach { store.alarms[it.id] = it }
}
