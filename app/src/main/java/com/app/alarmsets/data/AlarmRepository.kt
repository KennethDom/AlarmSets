package com.app.alarmsets.data

import androidx.room.withTransaction
import com.app.alarmsets.data.db.AppDatabase
import com.app.alarmsets.data.db.GroupEntity
import com.app.alarmsets.engine.AlarmReconciler
import com.app.alarmsets.engine.MAX_ALARMS
import com.app.alarmsets.engine.conflicts
import com.app.alarmsets.engine.defaultNewAlarmMinute
import com.app.alarmsets.engine.nextTrigger
import com.app.alarmsets.engine.model.Alarm
import com.app.alarmsets.engine.model.Days
import com.app.alarmsets.engine.model.Difficulty
import com.app.alarmsets.engine.model.GameIds
import com.app.alarmsets.engine.model.Group
import com.app.alarmsets.engine.model.Reason
import com.app.alarmsets.engine.model.RingSession
import com.app.alarmsets.engine.shouldRing
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import java.time.Clock
import java.time.ZonedDateTime
import javax.inject.Inject
import javax.inject.Singleton

data class GroupWithAlarms(val group: Group, val alarms: List<Alarm>)
/** [snoozedUntil]: alarma pospuesta → cuándo vuelve a sonar (ms), para que "Siguiente" la cuente. */
data class HomeData(val groups: List<GroupWithAlarms>, val ungrouped: List<Alarm>, val snoozedUntil: Map<Long, Long> = emptyMap())

/** El único camino para cambiar datos: después de cada cambio, reconcilia. */
@Singleton
class AlarmRepository @Inject constructor(
    private val db: AppDatabase,
    private val reconciler: AlarmReconciler,
    private val clock: Clock,
    private val settings: SettingsRepository,
) {
    val home: Flow<HomeData> = combine(db.groups().observeAll(), db.alarms().observeAll(), db.sessions().observeSnoozed()) { groups, alarms, snoozed ->
        val models = alarms.map { it.toModel() }
        HomeData(
            groups.map { g -> GroupWithAlarms(g.toModel(), models.filter { it.groupId == g.id }) },
            models.filter { it.groupId == null },
            snoozed.mapNotNull { s -> s.nextFireAt?.let { s.alarmId to it } }.toMap(),
        )
    }

    val nextAlarmAt: Flow<Long?> = db.scheduled().observeNext()

    val activeRinging: Flow<Pair<RingSession, Alarm>?> = db.sessions().observeActive().map { s ->
        s?.let { db.alarms().get(it.alarmId)?.let { a -> it.toModel() to a.toModel() } }
    }

    suspend fun alarm(id: Long) = db.alarms().get(id)?.toModel()
    suspend fun groups() = db.groups().all().map { it.toModel() }
    suspend fun group(id: Long) = db.groups().get(id)?.toModel()
    suspend fun alarmCount() = db.alarms().count()

    /** Valores por defecto de una alarma nueva (meta de 3 toques). */
    suspend fun newAlarm(groupId: Long?): Alarm {
        val minute = defaultNewAlarmMinute(ZonedDateTime.now(clock))
        val vibrate = settings.defaultVibrate.first()
        return Alarm(
            id = 0, groupId = groupId, hour = minute / 60, minute = minute % 60,
            days = db.alarms().lastDays(groupId) ?: Days.WEEKDAYS, enabled = true, label = "",
            dismissGameId = settings.defaultGame.first(), difficulty = Difficulty.NORMAL,
            snoozeMinutes = 5, snoozeMax = 3, ringtone = null, vibrate = vibrate,
        )
    }

    /** Alarmas que ya existen y chocan con alguna de [candidates] (regla 4). */
    suspend fun conflictsFor(candidates: List<Alarm>): List<Alarm> {
        val existing = db.alarms().all().map { it.toModel() }
        val groups = groups().associateBy { it.id }
        val now = ZonedDateTime.now(clock)
        return candidates.flatMap { conflicts(it, existing, groups, now) }.distinctBy { it.id }
    }

    /**
     * Escribe y reconcilia sin que salir de la pantalla (que cancela su scope) corte entre los dos pasos:
     * si no, el interruptor diría "encendida" pero Android nunca recibiría la alarma.
     */
    private suspend fun change(reason: Reason = Reason.DATA_CHANGED, write: suspend () -> Unit) =
        withContext(NonCancellable) {
            write()
            reconciler.reconcile(reason)
        }

    /** Guarda una alarma nueva o editada. Devuelve la alarma tal como quedó, o null si se llegó al tope de alarmas. */
    suspend fun saveAlarm(alarm: Alarm): Alarm? {
        if (alarm.id == 0L && alarmCount() >= MAX_ALARMS) return null
        // "Descartar" sigue si no cambió cuándo suena; con otra hora o días, el descarte viejo podría saltarse una que sí debe sonar.
        val old = if (alarm.id == 0L) null else db.alarms().get(alarm.id)
        val skip = old?.takeIf { it.hour == alarm.hour && it.minute == alarm.minute && it.days == alarm.days }?.skipUntil ?: 0
        val saved = alarm.copy(skipUntil = skip)
        change { db.alarms().upsert(saved.toEntity()) }
        return saved
    }

    /** Crea el grupo y sus alarmas en una sola transacción. Devuelve false si se pasaría del tope. */
    suspend fun createGroup(name: String, icon: String, alarms: List<Alarm>): Boolean {
        if (alarmCount() + alarms.size > MAX_ALARMS) return false
        change {
            db.withTransaction {
                val id = db.groups().insert(GroupEntity(name = name, enabled = true, createdAt = clock.millis(), icon = icon))
                db.alarms().insertAll(alarms.map { it.copy(id = 0, groupId = id).toEntity() })
            }
        }
        return true
    }

    /** Mete alarmas que ya existen en un grupo (al soltar una alarma sobre un grupo en Inicio). */
    suspend fun moveToGroup(alarmIds: List<Long>, groupId: Long) = change {
        db.withTransaction { setGroup(alarmIds, groupId) }
    }

    /** Crea un grupo con alarmas que ya existen (al soltar una alarma sobre otra en Inicio); conservan su id y ajustes. */
    suspend fun groupTogether(name: String, icon: String, alarmIds: List<Long>) = change {
        db.withTransaction {
            val id = db.groups().insert(GroupEntity(name = name, enabled = true, createdAt = clock.millis(), icon = icon))
            setGroup(alarmIds, id)
        }
    }

    private suspend fun setGroup(alarmIds: List<Long>, groupId: Long) =
        alarmIds.forEach { id -> db.alarms().get(id)?.let { db.alarms().upsert(it.copy(groupId = groupId)) } }

    suspend fun groupAlarms(groupId: Long) = db.alarms().all().map { it.toModel() }.filter { it.groupId == groupId }

    /** Opciones de grupo: nombre e ícono, y en todas sus alarmas lo que cambió de [from] a [to] ([applyGroupEdit]). */
    suspend fun updateGroup(id: Long, name: String, icon: String, from: Alarm, to: Alarm) = change {
        db.withTransaction {
            db.groups().rename(id, name, icon)
            groupAlarms(id).forEach { a ->
                val edited = applyGroupEdit(a, from, to)
                if (edited != a) db.alarms().upsert(edited.toEntity())
            }
        }
    }

    /** Al encender un grupo devuelve las alarmas de otros grupos que chocan con las suyas (el grupo se enciende igual). */
    suspend fun setGroupEnabled(id: Long, enabled: Boolean): List<Alarm> {
        change { db.groups().setEnabled(id, enabled) }
        if (!enabled) return emptyList()
        val group = db.groups().get(id)?.toModel()
        val own = db.alarms().all().map { it.toModel() }.filter { it.groupId == id && shouldRing(it, group) }
        return conflictsFor(own)
    }

    suspend fun setAlarmEnabled(id: Long, enabled: Boolean) = change { db.alarms().setEnabled(id, enabled) }

    /**
     * "Descartar": la próxima vez que iba a sonar ya no suena; las demás sí.
     * Si está pospuesta, lo próximo es la pospuesta: se quita esa y la hora normal queda igual.
     */
    suspend fun skipNext(id: Long) {
        val alarm = alarm(id) ?: return
        change {
            if (db.sessions().deleteSnoozed(id) == 0) {
                nextTrigger(alarm, ZonedDateTime.now(clock))?.let { db.alarms().setSkipUntil(id, it.toEpochMilli()) }
            }
        }
    }

    suspend fun deleteAlarm(id: Long) = change { db.alarms().delete(id) }

    /** Borra el grupo y, en cascada, sus alarmas. */
    suspend fun deleteGroup(id: Long) = change { db.groups().delete(id) }

    suspend fun hasAlarms() = db.alarms().count() > 0

    /** Tras restaurar una copia: lo que no sirve en otro teléfono se borra. */
    suspend fun clearAfterRestore() = change(Reason.RESTORED) {
        db.sessions().clear()
        db.scheduled().clear()
        db.events().clear()
    }
}
