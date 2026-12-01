package com.app.alarmsets.platform

import android.app.Notification
import android.app.PendingIntent
import android.app.Service
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.media.AudioAttributes
import android.media.AudioManager
import android.media.MediaPlayer
import android.media.RingtoneManager
import android.net.Uri
import android.os.Build
import android.os.IBinder
import android.os.PowerManager
import android.os.SystemClock
import android.os.VibrationEffect
import android.os.Vibrator
import androidx.core.app.NotificationCompat
import androidx.core.app.ServiceCompat
import androidx.core.content.ContextCompat
import com.app.alarmsets.R
import com.app.alarmsets.engine.EngineLock
import com.app.alarmsets.engine.RingSessionController
import com.app.alarmsets.engine.Timeouts
import com.app.alarmsets.engine.model.Alarm
import com.app.alarmsets.engine.model.RingState
import com.app.alarmsets.engine.ports.AlarmStore
import com.app.alarmsets.engine.ports.EventType
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import javax.inject.Inject

/**
 * Suena con la app cerrada. No guarda estado propio: en cada orden vuelve a leer la sesión activa.
 * Es el dueño del temporizador del juego.
 */
@AndroidEntryPoint
class RingingService : Service() {
    @Inject lateinit var store: AlarmStore
    @Inject lateinit var controller: RingSessionController
    @Inject lateinit var engineLock: EngineLock

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main)
    private val syncLock = Mutex()
    private var player: MediaPlayer? = null
    private var playingId: Long? = null
    private var timerKey: Any? = null
    private var timerAlarm: Long? = null
    private var timerEndsAt = 0L
    private lateinit var wakeLock: PowerManager.WakeLock
    private val vibrator by lazy { ContextCompat.getSystemService(this, Vibrator::class.java) }
    private val audio by lazy { getSystemService(AudioManager::class.java) }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun attachBaseContext(base: Context) = super.attachBaseContext(AppLanguage.wrap(base))

    override fun onCreate() {
        super.onCreate()
        wakeLock = getSystemService(PowerManager::class.java)
            .newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "AlarmSets:ringing")
            .apply { acquire(60 * 60_000L) }
        scope.launch { tick() }
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        ServiceCompat.startForeground(
            this, NOTIFICATION_ID, notification(),
            if (Build.VERSION.SDK_INT >= 34) ServiceInfo.FOREGROUND_SERVICE_TYPE_SYSTEM_EXEMPTED else 0,
        )
        scope.launch { sync() }
        return START_NOT_STICKY // si Android lo mata, el vigilante lo recupera
    }

    private suspend fun sync() = syncLock.withLock {
        // El controlador nos avisa dentro de su transacción: el lock espera a que se guarde, si no leemos la sesión vieja.
        val (session, alarm) = engineLock.mutex.withLock {
            val s = store.sessions().firstOrNull { it.isActive }
            s to s?.let { store.alarm(it.alarmId) }
        }
        if (session == null || alarm == null) {
            stopSelf()
            return@withLock
        }
        activeAlarmId = alarm.id
        if (playingId != alarm.id) {
            stopSound()
            startSound(alarm)
            playingId = alarm.id
        }
        val volume = Timeouts.volume(session)
        player?.setVolume(volume, volume)

        val key = Triple(alarm.id, session.state, session.timeoutCount)
        if (key != timerKey) {
            timerKey = key
            timerAlarm = null
            if (session.state == RingState.RINGING) {
                timerEndsAt = SystemClock.elapsedRealtime() + Timeouts.gameMillis(alarm.dismissGameId, session.currentDifficulty)
                store.setTimer(alarm.id, timerEndsAt)
                timerAlarm = alarm.id
            }
        }
    }

    /** Cada segundo: llamadas (solo vibra y el tiempo no corre) y fin del tiempo del juego. */
    private suspend fun tick() {
        while (scope.isActive) {
            delay(1_000)
            val inCall = audio.mode == AudioManager.MODE_IN_CALL || audio.mode == AudioManager.MODE_IN_COMMUNICATION
            player?.let { if (inCall && it.isPlaying) it.pause() else if (!inCall && !it.isPlaying) it.start() }
            val id = timerAlarm ?: continue
            if (inCall) {
                timerEndsAt += 1_000
                store.setTimer(id, timerEndsAt)
            } else if (SystemClock.elapsedRealtime() >= timerEndsAt) {
                timerAlarm = null
                controller.onTimeout(id)
            }
        }
    }

    /** D4: tono elegido → tono por defecto → tono de respaldo incluido en la app. */
    private suspend fun startSound(alarm: Alarm) {
        val sources = listOfNotNull(
            alarm.ringtone?.let(Uri::parse),
            RingtoneManager.getActualDefaultRingtoneUri(this, RingtoneManager.TYPE_ALARM)
                ?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM),
        )
        player = sources.firstNotNullOfOrNull { uri -> newPlayer { setDataSource(this@RingingService, uri) } }
            ?: newPlayer {
                resources.openRawResourceFd(R.raw.fallback_alarm).use { setDataSource(it.fileDescriptor, it.startOffset, it.length) }
            }.also { store.log(EventType.FAILED, alarm.id, "el tono no estaba disponible; sonó el de respaldo") }
        if (alarm.vibrate) vibrate()
    }

    private fun newPlayer(source: MediaPlayer.() -> Unit): MediaPlayer? {
        val p = MediaPlayer()
        return try {
            p.setAudioAttributes(ALARM_AUDIO)
            p.source()
            p.isLooping = true
            p.prepare()
            p.start()
            p
        } catch (e: Exception) {
            p.release()
            null
        }
    }

    private fun vibrate() {
        val pattern = longArrayOf(0, 800, 600)
        if (Build.VERSION.SDK_INT >= 26) {
            vibrator?.vibrate(VibrationEffect.createWaveform(pattern, 0), ALARM_AUDIO)
        } else {
            @Suppress("DEPRECATION")
            vibrator?.vibrate(pattern, 0, ALARM_AUDIO)
        }
    }

    private fun stopSound() {
        player?.release()
        player = null
        vibrator?.cancel()
    }

    private fun notification(): Notification {
        val ring = PendingIntent.getActivity(
            this, 0,
            Intent().setComponent(ComponentName(packageName, Actions.RING_ACTIVITY))
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_NO_USER_ACTION),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )
        return NotificationCompat.Builder(this, Notifications.CHANNEL_RINGING)
            .setSmallIcon(R.drawable.ic_stat_alarm)
            .setContentTitle(getString(R.string.ringing_title))
            .setContentText(getString(R.string.ringing_text))
            .setCategory(NotificationCompat.CATEGORY_ALARM)
            .setPriority(NotificationCompat.PRIORITY_MAX)
            .setOngoing(true)
            .setContentIntent(ring)
            .setFullScreenIntent(ring, true)
            // Android 12+ retrasa 10 s la notificación de un servicio en primer plano; la pantalla de alarma no puede esperar.
            .setForegroundServiceBehavior(NotificationCompat.FOREGROUND_SERVICE_IMMEDIATE)
            .build()
    }

    override fun onDestroy() {
        activeAlarmId = null
        stopSound()
        scope.cancel()
        if (wakeLock.isHeld) wakeLock.release()
        super.onDestroy()
    }

    companion object {
        private const val NOTIFICATION_ID = 1
        private val ALARM_AUDIO = AudioAttributes.Builder()
            .setUsage(AudioAttributes.USAGE_ALARM)
            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
            .build()

        /** Alarma que suena en este proceso. Si la app se cerró por un fallo, vuelve a ser null. */
        @Volatile var activeAlarmId: Long? = null
            private set

        fun start(context: Context) =
            ContextCompat.startForegroundService(context, Intent(context, RingingService::class.java))
    }
}
