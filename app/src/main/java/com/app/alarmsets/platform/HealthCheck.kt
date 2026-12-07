package com.app.alarmsets.platform

import android.Manifest
import android.app.Activity
import android.app.AlarmManager
import android.app.NotificationManager
import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.media.AudioManager
import android.net.Uri
import android.os.Build
import android.os.PowerManager
import android.provider.Settings
import android.view.WindowManager
import androidx.core.app.NotificationManagerCompat
import com.app.alarmsets.R
import com.app.alarmsets.engine.ports.PermissionSnapshot
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton

data class HealthItem(val key: String, val title: String, val ok: Boolean, val problem: String, val fix: Intent?)

/** El chequeo de salud: permisos, ahorro de batería y volumen de alarma. */
@Singleton
class HealthCheck @Inject constructor(
    @ApplicationContext private val context: Context,
) : PermissionSnapshot {
    private val pkg = Uri.parse("package:${context.packageName}")

    /** Solo qué está bien y qué no, sin textos ni pantallas: el historial lo guarda en cada anotación y debe ser ligero. */
    private fun checks(): Map<String, Boolean> {
        val alarms = context.getSystemService(AlarmManager::class.java)
        val notifications = context.getSystemService(NotificationManager::class.java)
        val power = context.getSystemService(PowerManager::class.java)
        val audio = context.getSystemService(AudioManager::class.java)
        val volume = audio.getStreamVolume(AudioManager.STREAM_ALARM).toFloat() / audio.getStreamMaxVolume(AudioManager.STREAM_ALARM)
        return linkedMapOf(
            "exact" to (Build.VERSION.SDK_INT < 31 || alarms.canScheduleExactAlarms()),
            "notifications" to NotificationManagerCompat.from(context).areNotificationsEnabled(),
            "fullscreen" to (Build.VERSION.SDK_INT < 34 || notifications.canUseFullScreenIntent()),
            "overlay" to Settings.canDrawOverlays(context),
            "battery" to power.isIgnoringBatteryOptimizations(context.packageName),
            "volume" to (volume > 0.2f),
        )
    }

    fun items(): List<HealthItem> {
        val ok = checks()
        val texts = AppLanguage.wrap(context) // una vez: armar el contexto del idioma es lo más caro de esta consulta
        fun s(id: Int) = texts.getString(id)
        return listOf(
            HealthItem(
                "exact", s(R.string.health_exact), ok.getValue("exact"),
                s(R.string.health_exact_problem),
                if (Build.VERSION.SDK_INT >= 31) Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM, pkg) else null,
            ),
            HealthItem(
                "notifications", s(R.string.health_notifications), ok.getValue("notifications"),
                s(R.string.health_notifications_problem),
                if (Build.VERSION.SDK_INT >= 26) {
                    Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
                } else {
                    Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, pkg)
                },
            ),
            HealthItem(
                "fullscreen", s(R.string.health_fullscreen), ok.getValue("fullscreen"),
                s(R.string.health_fullscreen_problem),
                if (Build.VERSION.SDK_INT >= 34) Intent(Settings.ACTION_MANAGE_APP_USE_FULL_SCREEN_INTENT, pkg) else null,
            ),
            HealthItem(
                "overlay", s(R.string.health_overlay), ok.getValue("overlay"),
                s(R.string.health_overlay_problem), Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, pkg),
            ),
            HealthItem(
                "battery", s(R.string.health_battery), ok.getValue("battery"),
                s(R.string.health_battery_problem), batteryIntent(),
            ),
            HealthItem(
                "volume", s(R.string.health_volume), ok.getValue("volume"),
                s(R.string.health_volume_problem), Intent(Settings.ACTION_SOUND_SETTINGS),
            ),
        )
    }

    // shortcut: solo la pantalla general de batería; la tabla de pantallas por fabricante llega en la fase 5.
    private fun batteryIntent(): Intent {
        @Suppress("BatteryLife") // decisión del autor: app de alarmas (ver "Permisos y plataforma")
        val request = Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS, pkg)
        return if (request.resolveActivity(context.packageManager) != null) request
        else Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS)
    }

    /** Permiso de notificaciones que se pide en pantalla (Android 13+), o null si no hace falta pedirlo. */
    val notificationPermission: String? = if (Build.VERSION.SDK_INT >= 33) Manifest.permission.POST_NOTIFICATIONS else null

    /** La próxima alarma según Android, solo si es de AlarmSets; los vigilantes no tienen showIntent y se ignoran. */
    fun nextSystemAlarmIsOurs(): Long? {
        val next = context.getSystemService(AlarmManager::class.java).nextAlarmClock ?: return null
        return next.triggerTime.takeIf { next.showIntent?.creatorPackage == context.packageName }
    }

    override fun describe() = checks().entries.joinToString(" ") { (key, ok) -> "$key=${if (ok) "ok" else "NO"}" }
}

/** Mostrar una actividad sobre la pantalla de bloqueo y encender la pantalla. */
fun Activity.showOverLockScreen() {
    if (Build.VERSION.SDK_INT >= 27) {
        setShowWhenLocked(true)
        setTurnScreenOn(true)
    } else {
        @Suppress("DEPRECATION")
        window.addFlags(WindowManager.LayoutParams.FLAG_SHOW_WHEN_LOCKED or WindowManager.LayoutParams.FLAG_TURN_SCREEN_ON)
    }
    window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
}

/**
 * Abre la pantalla de ajustes [fix]. Algunos teléfonos no la tienen y startActivity cerraría la app:
 * entonces, si [orAppDetails], abre los ajustes de la app; si tampoco existen no hace nada. Devuelve si abrió algo.
 */
fun Context.openSettings(fix: Intent, orAppDetails: Boolean = true): Boolean {
    val appDetails = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.fromParts("package", packageName, null))
    for (intent in if (orAppDetails) listOf(fix, appDetails) else listOf(fix)) {
        try {
            startActivity(intent)
            return true
        } catch (_: ActivityNotFoundException) {
        }
    }
    return false
}
