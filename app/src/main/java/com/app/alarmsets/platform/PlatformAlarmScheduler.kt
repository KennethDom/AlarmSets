package com.app.alarmsets.platform

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.SystemClock
import com.app.alarmsets.engine.ports.AlarmScheduler
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton

object Actions {
    const val FIRE = "com.app.alarmsets.action.FIRE"
    const val WATCHDOG = "com.app.alarmsets.action.WATCHDOG"
    const val EXTRA_ALARM_ID = "alarmId"
    /** Se abre por nombre de clase para que `platform/` no importe `ui/`. */
    const val RING_ACTIVITY = "com.app.alarmsets.ui.ring.RingActivity"
    const val MAIN_ACTIVITY = "com.app.alarmsets.MainActivity"
    /** Abre la pantalla de estado (la guía de batería) desde la notificación "no sonó". */
    const val EXTRA_OPEN_STATUS = "openStatus"
}

@Singleton
class PlatformAlarmScheduler @Inject constructor(
    @ApplicationContext private val context: Context,
) : AlarmScheduler {
    private val alarmManager = context.getSystemService(AlarmManager::class.java)

    private fun pending(action: String, code: Int, alarmId: Long, flags: Int): PendingIntent? =
        PendingIntent.getBroadcast(
            context, code,
            Intent(context, AlarmReceiver::class.java).setAction(action).putExtra(Actions.EXTRA_ALARM_ID, alarmId),
            flags or PendingIntent.FLAG_IMMUTABLE,
        )

    private fun showIntent(): PendingIntent = PendingIntent.getActivity(
        context, 0,
        context.packageManager.getLaunchIntentForPackage(context.packageName) ?: Intent().setPackage(context.packageName),
        PendingIntent.FLAG_IMMUTABLE,
    )

    /** `setAlarmClock` despierta al teléfono en Doze y no tiene límite de frecuencia. */
    private fun set(action: String, code: Int, alarmId: Long, at: Long, show: PendingIntent?): Boolean = try {
        alarmManager.setAlarmClock(
            AlarmManager.AlarmClockInfo(at, show),
            pending(action, code, alarmId, PendingIntent.FLAG_UPDATE_CURRENT)!!,
        )
        true
    } catch (e: SecurityException) {
        false // Android 12: el usuario revocó el permiso de alarma exacta
    }

    private fun clear(action: String, code: Int, alarmId: Long) {
        pending(action, code, alarmId, PendingIntent.FLAG_NO_CREATE)?.let(alarmManager::cancel)
    }

    override fun schedule(alarmId: Long, at: Long) = set(Actions.FIRE, alarmId.toInt(), alarmId, at, showIntent())
    override fun cancel(alarmId: Long) = clear(Actions.FIRE, alarmId.toInt(), alarmId)
    override fun scheduleWatchdog(alarmId: Long, at: Long) {
        // Sin showIntent: así HealthCheck.nextSystemAlarmIsOurs no lo confunde con una alarma
        set(Actions.WATCHDOG, -alarmId.toInt(), alarmId, at, null)
    }
    override fun cancelWatchdog(alarmId: Long) = clear(Actions.WATCHDOG, -alarmId.toInt(), alarmId)
    override fun bootTimeMillis() = System.currentTimeMillis() - SystemClock.elapsedRealtime()
}
