package com.app.alarmsets.data

import com.app.alarmsets.data.db.AlarmEntity
import com.app.alarmsets.data.db.AppDatabase
import com.app.alarmsets.engine.AlarmReconciler
import com.app.alarmsets.engine.model.Alarm
import com.app.alarmsets.engine.model.Difficulty
import com.app.alarmsets.engine.model.GameIds
import com.app.alarmsets.engine.model.Reason
import com.app.alarmsets.engine.model.RingSession
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.time.Clock
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import javax.inject.Inject
import javax.inject.Singleton

/** El único camino para cambiar datos: después de cada cambio, reconcilia. */
@Singleton
class AlarmRepository @Inject constructor(
    private val db: AppDatabase,
    private val reconciler: AlarmReconciler,
    private val clock: Clock,
) {
    val activeRinging: Flow<Pair<RingSession, Alarm>?> = db.sessions().observeActive().map { s ->
        s?.let { db.alarms().get(it.alarmId)?.let { a -> it.toModel() to a.toModel() } }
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
