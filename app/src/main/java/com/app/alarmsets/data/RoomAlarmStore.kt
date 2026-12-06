package com.app.alarmsets.data

import androidx.room.withTransaction
import com.app.alarmsets.data.db.AlarmEntity
import com.app.alarmsets.data.db.AppDatabase
import com.app.alarmsets.data.db.EventLogEntity
import com.app.alarmsets.data.db.GroupEntity
import com.app.alarmsets.data.db.RingSessionEntity
import com.app.alarmsets.data.db.ScheduledIdEntity
import com.app.alarmsets.engine.model.Alarm
import com.app.alarmsets.engine.model.Difficulty
import com.app.alarmsets.engine.model.Group
import com.app.alarmsets.engine.model.RingSession
import com.app.alarmsets.engine.model.RingState
import com.app.alarmsets.engine.model.ScheduledId
import com.app.alarmsets.engine.ports.AlarmStore
import com.app.alarmsets.engine.ports.PermissionSnapshot
import java.time.Clock
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class RoomAlarmStore @Inject constructor(
    private val db: AppDatabase,
    private val clock: Clock,
    private val permissions: PermissionSnapshot,
) : AlarmStore {
    override suspend fun <T> transaction(block: suspend () -> T): T = db.withTransaction { block() }
    override suspend fun alarms() = db.alarms().all().map { it.toModel() }
    override suspend fun groups() = db.groups().all().map { it.toModel() }
    override suspend fun alarm(id: Long) = db.alarms().get(id)?.toModel()
    override suspend fun group(id: Long) = db.groups().get(id)?.toModel()
    override suspend fun setAlarmEnabled(id: Long, enabled: Boolean) = db.alarms().setEnabled(id, enabled)
    override suspend fun sessions() = db.sessions().all().map { it.toModel() }
    override suspend fun session(alarmId: Long) = db.sessions().get(alarmId)?.toModel()
    override suspend fun saveSession(session: RingSession) = db.sessions().upsert(session.toEntity())
    override suspend fun deleteSession(alarmId: Long) = db.sessions().delete(alarmId)
    override suspend fun setTimer(alarmId: Long, endsAt: Long?) = db.sessions().setTimer(alarmId, endsAt)
    override suspend fun scheduledIds() = db.scheduled().all().map { ScheduledId(it.alarmId, it.at, it.firedAt) }
    override suspend fun replaceScheduledIds(ids: List<ScheduledId>) =
        db.scheduled().replace(ids.map { ScheduledIdEntity(it.alarmId, it.at, it.firedAt) })
    override suspend fun markFired(alarmId: Long, at: Long) = db.scheduled().markFired(alarmId, at)
    // Leer los permisos es solo diagnóstico: si falla, no puede revertir la transacción de la alarma.
    override suspend fun log(type: String, alarmId: Long?, reason: String) {
        val snapshot = runCatching { permissions.describe() }.getOrDefault("desconocido")
        db.events().add(EventLogEntity(at = clock.millis(), type = type, alarmId = alarmId, reason = reason, permissions = snapshot))
    }
}

fun GroupEntity.toModel() = Group(id, name, enabled, createdAt, icon)

fun AlarmEntity.toModel() = Alarm(
    id, groupId, hour, minute, days, enabled, label, dismissGameId,
    Difficulty.of(difficulty), snoozeMinutes, snoozeMax, ringtone, vibrate, skipUntil, background,
)

fun Alarm.toEntity() = AlarmEntity(
    id, groupId, hour, minute, days, enabled, label, dismissGameId,
    difficulty.key, snoozeMinutes, snoozeMax, ringtone, vibrate, skipUntil, background,
)

fun RingSessionEntity.toModel() = RingSession(
    alarmId, RingState.valueOf(state), snoozeCount, timeoutCount,
    Difficulty.of(currentDifficulty), nextFireAt, queuedAt, startedAt, timerEndsAt,
)

fun RingSession.toEntity() = RingSessionEntity(
    alarmId, state.name, snoozeCount, timeoutCount,
    currentDifficulty.key, nextFireAt, queuedAt, startedAt, timerEndsAt,
)
