package com.app.alarmsets.data

import androidx.room.withTransaction
import com.app.alarmsets.data.db.AlarmEntity
import com.app.alarmsets.data.db.AppDatabase
import com.app.alarmsets.data.db.GroupEntity
import com.app.alarmsets.engine.AlarmReconciler
import com.app.alarmsets.engine.MAX_ALARMS
import com.app.alarmsets.engine.conflicts
import com.app.alarmsets.engine.defaultNewAlarmMinute
import com.app.alarmsets.engine.model.Alarm
import com.app.alarmsets.engine.model.Days
import com.app.alarmsets.engine.model.Difficulty
import com.app.alarmsets.engine.model.GameIds
import com.app.alarmsets.engine.model.Group
import com.app.alarmsets.engine.model.Reason
import com.app.alarmsets.engine.model.RingSession
import com.app.alarmsets.engine.shouldRing
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import java.time.Clock
import java.time.Instant
import java.time.ZoneId
import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter
import javax.inject.Inject
import javax.inject.Singleton

data class GroupWithAlarms(val group: Group, val alarms: List<Alarm>)
data class HomeData(val groups: List<GroupWithAlarms>, val ungrouped: List<Alarm>)

/** El único camino para cambiar datos: después de cada cambio, reconcilia. */
@Singleton
class AlarmRepository @Inject constructor(
    private val db: AppDatabase,
    private val reconciler: AlarmReconciler,
    private val clock: Clock,
) {
    val home: Flow<HomeData> = combine(db.groups().observeAll(), db.alarms().observeAll()) { groups, alarms ->
        val models = alarms.map { it.toModel() }
        HomeData(
            groups.map { g -> GroupWithAlarms(g.toModel(), models.filter { it.groupId == g.id }) },
            models.filter { it.groupId == null },
        )
    }

    val nextAlarmAt: Flow<Long?> = db.scheduled().observeNext()

    val activeRinging: Flow<Pair<RingSession, Alarm>?> = db.sessions().observeActive().map { s ->
        s?.let { db.alarms().get(it.alarmId)?.let { a -> it.toModel() to a.toModel() } }
    }

    suspend fun alarm(id: Long) = db.alarms().get(id)?.toModel()
    suspend fun groups() = db.groups().all().map { it.toModel() }
    suspend fun alarmCount() = db.alarms().count()

    /** Valores por defecto de una alarma nueva (meta de 3 toques). */
    suspend fun newAlarm(groupId: Long?): Alarm {
        val minute = defaultNewAlarmMinute(ZonedDateTime.now(clock))
        return Alarm(
            id = 0, groupId = groupId, hour = minute / 60, minute = minute % 60,
            days = db.alarms().lastDays(groupId) ?: Days.WEEKDAYS, enabled = true, label = "",
            dismissGameId = GameIds.DESIGN_DEFAULT, difficulty = Difficulty.NORMAL,
            snoozeMinutes = 5, snoozeMax = 3, ringtone = null, vibrate = true,
        )
    }

    /** Alarmas que ya existen y chocan con alguna de [candidates] (regla 4). */
    suspend fun conflictsFor(candidates: List<Alarm>): List<Alarm> {
        val existing = db.alarms().all().map { it.toModel() }
        val groups = groups().associateBy { it.id }
        val now = ZonedDateTime.now(clock)
        return candidates.flatMap { conflicts(it, existing, groups, now) }.distinctBy { it.id }
    }

    /** Guarda una alarma nueva o editada. Devuelve false si se llegó al tope de alarmas. */
    suspend fun saveAlarm(alarm: Alarm): Boolean {
        if (alarm.id == 0L && alarmCount() >= MAX_ALARMS) return false
        db.alarms().upsert(alarm.toEntity())
        reconciler.reconcile(Reason.DATA_CHANGED)
        return true
    }

    /** Crea el grupo y sus alarmas en una sola transacción. Devuelve false si se pasaría del tope. */
    suspend fun createGroup(name: String, alarms: List<Alarm>): Boolean {
        if (alarmCount() + alarms.size > MAX_ALARMS) return false
        db.withTransaction {
            val id = db.groups().insert(GroupEntity(name = name, enabled = true, createdAt = clock.millis()))
            db.alarms().insertAll(alarms.map { it.copy(id = 0, groupId = id).toEntity() })
        }
        reconciler.reconcile(Reason.DATA_CHANGED)
        return true
    }

    /** Al encender un grupo devuelve las alarmas de otros grupos que chocan con las suyas (el grupo se enciende igual). */
    suspend fun setGroupEnabled(id: Long, enabled: Boolean): List<Alarm> {
        db.groups().setEnabled(id, enabled)
        reconciler.reconcile(Reason.DATA_CHANGED)
        if (!enabled) return emptyList()
        val group = db.groups().get(id)?.toModel()
        val own = db.alarms().all().map { it.toModel() }.filter { it.groupId == id && shouldRing(it, group) }
        return conflictsFor(own)
    }

    suspend fun setAlarmEnabled(id: Long, enabled: Boolean) {
        db.alarms().setEnabled(id, enabled)
        reconciler.reconcile(Reason.DATA_CHANGED)
    }

    suspend fun deleteAlarm(id: Long) {
        db.alarms().delete(id)
        reconciler.reconcile(Reason.DATA_CHANGED)
    }

    /** Borra el grupo y, en cascada, sus alarmas. */
    suspend fun deleteGroup(id: Long) {
        db.groups().delete(id)
        reconciler.reconcile(Reason.DATA_CHANGED)
    }

    /** "Alarma de prueba en 1 min": reutiliza siempre la misma alarma, para no llenar la lista. */
    suspend fun createTestAlarm() {
        // Siguiente minuto completo que esté a 60 s o más: nunca suena "en un segundo".
        val at = clock.instant().plusSeconds(119).atZone(clock.zone)
        val existing = db.alarms().findByLabel(TEST_LABEL)
        db.alarms().upsert(
            AlarmEntity(
                id = existing?.id ?: 0, groupId = null, hour = at.hour, minute = at.minute, days = 0,
                enabled = true, label = TEST_LABEL, dismissGameId = GameIds.HOLD, difficulty = Difficulty.EASY.key,
                snoozeMinutes = 5, snoozeMax = 3, ringtone = null, vibrate = true,
            )
        )
        reconciler.reconcile(Reason.DATA_CHANGED)
    }

    suspend fun exportLog(): String {
        val fmt = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss").withZone(ZoneId.systemDefault())
        return db.events().all().joinToString("\n") {
            "${fmt.format(Instant.ofEpochMilli(it.at))} | ${it.type} | alarma ${it.alarmId ?: "-"} | ${it.reason} | ${it.permissions}"
        }
    }

    suspend fun hasAlarms() = db.alarms().count() > 0

    /** Tras restaurar una copia: lo que no sirve en otro teléfono se borra. */
    suspend fun clearAfterRestore() {
        db.sessions().clear()
        db.scheduled().clear()
        db.events().clear()
        reconciler.reconcile(Reason.RESTORED)
    }

    companion object {
        const val TEST_LABEL = "Alarma de prueba"
    }
}
