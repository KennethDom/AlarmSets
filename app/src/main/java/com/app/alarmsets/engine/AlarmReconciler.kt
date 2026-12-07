package com.app.alarmsets.engine

import com.app.alarmsets.engine.model.Reason
import com.app.alarmsets.engine.model.RingState
import com.app.alarmsets.engine.model.ScheduledId
import com.app.alarmsets.engine.ports.AlarmScheduler
import com.app.alarmsets.engine.ports.AlarmStore
import com.app.alarmsets.engine.ports.EventType
import com.app.alarmsets.engine.ports.RingOutput
import kotlinx.coroutines.sync.withLock
import java.time.Clock
import java.time.ZonedDateTime
import javax.inject.Inject
import javax.inject.Singleton

/** Reglas 3 y 8: recalcula todo lo que debe sonar y lo vuelve a programar desde cero. */
@Singleton
class AlarmReconciler @Inject constructor(
    private val store: AlarmStore,
    private val scheduler: AlarmScheduler,
    private val output: RingOutput,
    private val controller: RingSessionController,
    private val clock: Clock,
    private val lock: EngineLock,
) {
    suspend fun reconcile(reason: Reason) = lock.mutex.withLock {
        store.transaction {
            val now = clock.millis()
            val old = store.scheduledIds()

            // Regla 8: primero, las alarmas que debieron sonar y no sonaron.
            if (reason != Reason.TIME_CHANGED) {
                val boot = scheduler.bootTimeMillis()
                old.filter { it.firedAt == null && it.at < now - Timeouts.MISSED_GRACE_MS && it.at > boot }
                    .forEach {
                        store.log(EventType.MISSED, it.alarmId, "motivo: $reason")
                        output.notifyMissed(it.alarmId, it.at)
                        store.turnOffIfOneShot(it.alarmId)
                    }
            }

            val groups = store.groups().associateBy { it.id }
            val alarms = store.alarms()
            val ringing = alarms.filter { shouldRing(it, it.groupId?.let(groups::get)) }
            val ringingIds = ringing.map { it.id }.toSet()

            // Sesiones de alarmas que ya no deben sonar (o que se borraron).
            store.sessions().filter { it.alarmId !in ringingIds }.forEach { controller.cancelLocked(it.alarmId) }
            val snoozed = store.sessions().filter { it.state == RingState.SNOOZED }.associate { it.alarmId to it.nextFireAt }

            val zonedNow = ZonedDateTime.now(clock)
            val desired = ringing.mapNotNull { alarm ->
                val at = listOfNotNull(nextTrigger(alarm, zonedNow)?.toEpochMilli(), snoozed[alarm.id]).minOrNull()
                at?.let { alarm.id to it }
            }.toMap()

            val oldById = old.associateBy { it.alarmId }
            val refused = mutableSetOf<Long>()
            for ((id, at) in desired) {
                if (!scheduler.schedule(id, at)) {
                    store.log(EventType.FAILED, id, "Android no dejó programar la alarma exacta")
                    refused += id
                } else if (oldById[id]?.at != at) {
                    store.log(EventType.SCHEDULED, id, "a las $at")
                }
            }
            old.filter { it.alarmId !in desired }.forEach { scheduler.cancel(it.alarmId) }
            // Solo las que Android aceptó: Inicio muestra la siguiente según esta lista.
            store.replaceScheduledIds(
                (desired - refused).map { (id, at) -> ScheduledId(id, at, oldById[id]?.takeIf { it.at == at }?.firedAt) }
            )
        }
    }
}
