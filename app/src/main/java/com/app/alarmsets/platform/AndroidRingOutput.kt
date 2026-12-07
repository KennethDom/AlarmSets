package com.app.alarmsets.platform

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import com.app.alarmsets.R
import com.app.alarmsets.engine.ports.RingOutput
import dagger.hilt.android.qualifiers.ApplicationContext
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class AndroidRingOutput @Inject constructor(
    @ApplicationContext private val context: Context,
) : RingOutput {
    override fun startRinging(alarmId: Long): Boolean = try {
        RingingService.start(context)
        true
    } catch (e: IllegalStateException) {
        false // Android no dejó iniciar el servicio desde segundo plano; el controlador lo anota y el vigilante lo reintenta
    }

    override fun update(alarmId: Long) {
        startRinging(alarmId)
    }

    // El servicio vuelve a leer la sesión activa: se detiene o pasa a la siguiente de la fila.
    override fun stopRinging(alarmId: Long) {
        if (RingingService.activeAlarmId != null) startRinging(alarmId)
    }

    override fun isRinging(alarmId: Long) = RingingService.activeAlarmId == alarmId

    override fun notifyMissed(alarmId: Long, at: Long, unanswered: Boolean) {
        val time = DateTimeFormatter.ofPattern("HH:mm").withZone(ZoneId.systemDefault()).format(Instant.ofEpochMilli(at))
        // Por nombre de clase: antes del primer desbloqueo getLaunchIntentForPackage devuelve null y la app se caía.
        val status = Intent().setComponent(ComponentName(context.packageName, Actions.MAIN_ACTIVITY))
            .putExtra(Actions.EXTRA_OPEN_STATUS, true)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP)
        val open = PendingIntent.getActivity(context, 0, status, PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)
        val notification = NotificationCompat.Builder(context, Notifications.CHANNEL_STATUS)
            .setSmallIcon(R.drawable.ic_stat_alarm)
            .setContentTitle(AppLanguage.wrap(context).getString(if (unanswered) R.string.unanswered_title else R.string.missed_title, time))
            .setContentText(AppLanguage.wrap(context).getString(if (unanswered) R.string.unanswered_text else R.string.missed_text))
            .setContentIntent(open)
            .setAutoCancel(true)
            .build()
        try {
            NotificationManagerCompat.from(context).notify(Notifications.MISSED_BASE + alarmId.toInt(), notification)
        } catch (e: SecurityException) {
            // sin permiso de notificaciones; la pantalla de estado ya lo muestra en rojo
        }
    }
}

object Notifications {
    const val CHANNEL_RINGING = "ringing"
    const val CHANNEL_STATUS = "status"
    /** Sin aviso arriba: se usa cuando el servicio ya abre la pantalla de la alarma por su cuenta. */
    const val CHANNEL_RINGING_OPEN = "ringing_open"
    const val MISSED_BASE = 1000

    fun createChannels(context: Context) {
        if (Build.VERSION.SDK_INT < 26) return
        context.getSystemService(NotificationManager::class.java).createNotificationChannels(
            listOf(
                NotificationChannel(CHANNEL_RINGING, context.getString(R.string.channel_ringing), NotificationManager.IMPORTANCE_HIGH)
                    .apply { setSound(null, null) }, // el sonido lo pone el servicio
                NotificationChannel(CHANNEL_RINGING_OPEN, context.getString(R.string.channel_ringing_open), NotificationManager.IMPORTANCE_LOW),
                NotificationChannel(CHANNEL_STATUS, context.getString(R.string.channel_status), NotificationManager.IMPORTANCE_DEFAULT),
            )
        )
    }
}
