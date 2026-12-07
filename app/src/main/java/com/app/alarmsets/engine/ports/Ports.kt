package com.app.alarmsets.engine.ports

import com.app.alarmsets.engine.model.Alarm
import com.app.alarmsets.engine.model.Group
import com.app.alarmsets.engine.model.RingSession
import com.app.alarmsets.engine.model.ScheduledId

/** Datos del motor. Lo implementa `data/`. */
interface AlarmStore {
    suspend fun <T> transaction(block: suspend () -> T): T
    suspend fun alarms(): List<Alarm>
    suspend fun groups(): List<Group>
    suspend fun alarm(id: Long): Alarm?
    suspend fun group(id: Long): Group?
    suspend fun setAlarmEnabled(id: Long, enabled: Boolean)
    suspend fun sessions(): List<RingSession>
    suspend fun session(alarmId: Long): RingSession?
    suspend fun saveSession(session: RingSession)
    suspend fun deleteSession(alarmId: Long)
    /** Solo escribe la columna del temporizador; lo usa el servicio que suena. */
    suspend fun setTimer(alarmId: Long, endsAt: Long?)
    suspend fun scheduledIds(): List<ScheduledId>
    suspend fun replaceScheduledIds(ids: List<ScheduledId>)
    suspend fun markFired(alarmId: Long, at: Long)
    suspend fun log(type: String, alarmId: Long?, reason: String)
}

/** Alarmas de Android. Lo implementa `platform/`. */
interface AlarmScheduler {
    /** Devuelve false si Android no dejó programar (permiso de alarma exacta revocado). */
    fun schedule(alarmId: Long, at: Long): Boolean
    fun cancel(alarmId: Long)
    fun scheduleWatchdog(alarmId: Long, at: Long)
    fun cancelWatchdog(alarmId: Long)
    /** Hora del reloj en que arrancó el teléfono. */
    fun bootTimeMillis(): Long
}

/** Sonido y avisos. Lo implementa `platform/`. */
interface RingOutput {
    /** False si Android no dejó iniciar el servicio que suena; el vigilante lo reintenta. */
    fun startRinging(alarmId: Long): Boolean
    /** El estado de la sesión cambió (volumen, tiempo, emergencia): el servicio lo vuelve a leer. */
    fun update(alarmId: Long)
    fun stopRinging(alarmId: Long)
    /** ¿El servicio que suena está vivo en este proceso para esta alarma? */
    fun isRinging(alarmId: Long): Boolean
    /** [unanswered]: sí sonó, pero nadie la apagó y se apagó sola. */
    fun notifyMissed(alarmId: Long, at: Long, unanswered: Boolean = false)
}

/** Estado de los permisos en texto, para guardarlo con cada evento. Lo implementa `platform/`. */
fun interface PermissionSnapshot {
    fun describe(): String
}

object EventType {
    const val SCHEDULED = "programada"
    const val CANCELLED = "cancelada"
    const val FIRED = "sonó"
    const val SNOOZED = "pospuesta"
    const val DISMISSED = "apagada"
    const val TIMEOUT = "se acabó el tiempo"
    const val FAILED = "falló"
    const val MISSED = "no sonó"
}
