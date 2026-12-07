package com.app.alarmsets.platform

import android.app.KeyguardManager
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
import android.provider.Settings
import android.os.IBinder
import android.os.PowerManager
import android.os.SystemClock
import android.os.VibrationEffect
import android.os.Vibrator
import androidx.core.app.NotificationCompat
import androidx.core.app.ServiceCompat
import androidx.core.content.ContextCompat
import com.app.alarmsets.R
import com.app.alarmsets.engine.AlarmReconciler
import com.app.alarmsets.engine.EngineLock
import com.app.alarmsets.engine.model.Reason
import com.app.alarmsets.engine.RingSessionController
import com.app.alarmsets.engine.Timeouts
import com.app.alarmsets.engine.model.Alarm
import com.app.alarmsets.engine.ports.AlarmStore
import com.app.alarmsets.engine.ports.EventType
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import javax.inject.Inject

/**
 * Suena con la app cerrada. No guarda estado propio: en cada orden vuelve a leer la sesión activa.
 * Es el dueño del temporizador de 10 minutos y de la subida gradual del volumen.
 */
@AndroidEntryPoint
class RingingService : Service() {
    @Inject lateinit var store: AlarmStore
    @Inject lateinit var controller: RingSessionController
    @Inject lateinit var engineLock: EngineLock
    @Inject lateinit var reconciler: AlarmReconciler

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main)
    private val syncLock = Mutex()
    private var player: MediaPlayer? = null
    private var playingId: Long? = null
    private var volume = 1f
    private var rampStart = 0L
    private var rampMs = 0L
    /** Tiempo que la alarma lleva en pausa por una llamada; tiene tope para que nunca quede callada. */
    private var callPausedMs = 0L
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
        scope.launch { ramp() }
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        ServiceCompat.startForeground(
            this, NOTIFICATION_ID, notification(),
            if (Build.VERSION.SDK_INT >= 34) ServiceInfo.FOREGROUND_SERVICE_TYPE_SYSTEM_EXEMPTED else 0,
        )
        scope.launch { sync(startId) }
        return START_NOT_STICKY // si Android lo mata, el vigilante lo recupera
    }

    private suspend fun sync(startId: Int) = syncLock.withLock {
        // El controlador nos avisa dentro de su transacción: el lock espera a que se guarde, si no leemos la sesión vieja.
        val (session, alarm) = engineLock.mutex.withLock {
            val s = store.sessions().firstOrNull { it.isActive }
            s to s?.let { store.alarm(it.alarmId) }
        }
        if (session == null || alarm == null) {
            // Con startId: si otra alarma empezó mientras leíamos, llegó una orden nueva y el servicio sigue vivo.
            stopSelf(startId)
            return@withLock
        }
        activeAlarmId = alarm.id
        if (playingId != alarm.id) {
            stopSound()
            callPausedMs = 0
            playingId = alarm.id
            rampMs = RingSettings(this).gradualSeconds * 1_000L
            rampStart = SystemClock.elapsedRealtime()
            volume = rampVolume()
            startSound(alarm)
            // Con el permiso de abrir sobre otras apps, la pantalla sale directo aunque el teléfono esté en uso (sin él, aviso arriba)
            if (opensDirectly()) startActivity(ringIntent())
        }
        player?.setVolume(volume, volume)

        // Cada vez que empieza a sonar (startedAt cambia) corren 10 minutos nuevos, también en la pantalla de emergencia.
        val key = alarm.id to session.startedAt
        if (key != timerKey) {
            timerKey = key
            timerEndsAt = SystemClock.elapsedRealtime() + Timeouts.RING_LIMIT_MS
            store.setTimer(alarm.id, timerEndsAt)
            timerAlarm = alarm.id
        }
    }

    /** Fracción del volumen de alarma del teléfono: de 0 a 1 en los segundos elegidos en Ajustes; sin subida, 1 desde el inicio. */
    private fun rampVolume(): Float =
        if (rampMs <= 0) 1f else ((SystemClock.elapsedRealtime() - rampStart).toFloat() / rampMs).coerceIn(0f, 1f)

    private suspend fun ramp() {
        while (scope.isActive) {
            delay(RAMP_STEP_MS)
            val v = rampVolume()
            if (v != volume) {
                volume = v
                player?.setVolume(v, v)
            }
        }
    }

    /** Cada segundo: llamadas (solo vibra y el tiempo no corre) y fin de los 10 minutos. */
    private suspend fun tick() {
        while (scope.isActive) {
            delay(1_000)
            // Un fallo en un segundo (reproductor roto, base de datos) no cierra la app mientras suena: se reintenta.
            runSteps(listOf { tickOnce() }) { e -> store.log(EventType.FAILED, playingId, "servicio: $e") }
        }
    }

    private suspend fun tickOnce() {
        // Solo una llamada telefónica real, y con tope: una app que deje el audio en "comunicación" no puede callarla.
        val inCall = audio.mode == AudioManager.MODE_IN_CALL && callPausedMs < MAX_CALL_PAUSE_MS
        if (inCall) callPausedMs += 1_000
        player?.let { if (inCall && it.isPlaying) it.pause() else if (!inCall && !it.isPlaying) it.start() }
        val id = timerAlarm ?: return
        if (inCall) {
            timerEndsAt += 1_000
            store.setTimer(id, timerEndsAt)
        } else if (SystemClock.elapsedRealtime() >= timerEndsAt) {
            // Se borra antes: mientras onTimeout espera, sync puede armar el temporizador del juego siguiente.
            timerAlarm = null
            try {
                // Sin cancelar: onTimeout puede dejar sin alarmas sonando, el servicio se detiene y cancela su scope;
                // si eso pasara antes del reconcile, la alarma pospuesta quedaría sin programar.
                withContext(NonCancellable) {
                    controller.onTimeout(id)
                    reconciler.reconcile(Reason.DATA_CHANGED) // programa cuándo vuelve a sonar si se pospuso sola
                }
            } catch (e: Exception) {
                if (timerAlarm == null) timerAlarm = id // falló: el siguiente segundo lo reintenta
                throw e
            }
        }
    }

    /** D4: tono elegido → tono por defecto → tono de respaldo incluido en la app. Se prepara fuera del hilo principal. */
    private suspend fun startSound(alarm: Alarm) {
        val sources = listOfNotNull(
            alarm.ringtone?.let(Uri::parse),
            RingtoneManager.getActualDefaultRingtoneUri(this, RingtoneManager.TYPE_ALARM)
                ?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM),
        )
        player = prepareOffMain {
            sources.firstNotNullOfOrNull { uri -> newPlayer { setDataSource(this@RingingService, uri) } }
        } ?: fallbackPlayer(alarm.id, "el tono no estaba disponible; sonó el de respaldo")
        if (alarm.vibrate) vibrate()
    }

    private suspend fun fallbackPlayer(alarmId: Long, reason: String): MediaPlayer? {
        store.log(EventType.FAILED, alarmId, reason)
        return prepareOffMain {
            newPlayer {
                resources.openRawResourceFd(R.raw.fallback_alarm).use { setDataSource(it.fileDescriptor, it.startOffset, it.length) }
            }
        }
    }

    /** Si el servicio se cerró mientras se preparaba, suelta el reproductor: si no, quedaría sonando sin dueño. */
    private suspend fun prepareOffMain(make: () -> MediaPlayer?): MediaPlayer? {
        var made: MediaPlayer? = null
        try {
            withContext(Dispatchers.IO) { made = make() }
        } catch (e: CancellationException) {
            made?.release()
            throw e
        }
        return made
    }

    /** El reproductor se rompió a mitad (por ejemplo, se reinició el audio del sistema): sigue con el tono de respaldo. */
    private suspend fun onPlayerError(broken: MediaPlayer, what: Int) = syncLock.withLock {
        if (broken !== player) return@withLock
        val id = playingId ?: return@withLock
        broken.release()
        player = null
        delay(ERROR_RETRY_MS) // si el respaldo también falla, no se reintenta en un bucle sin pausa
        if (playingId != id) return@withLock
        player = fallbackPlayer(id, "el reproductor falló ($what); sonó el de respaldo")
        player?.setVolume(volume, volume)
    }

    /** Se llama en un hilo de fondo: `prepare()` puede tardar con un tono lento de leer. */
    private fun newPlayer(source: MediaPlayer.() -> Unit): MediaPlayer? {
        val p = MediaPlayer()
        return try {
            p.setAudioAttributes(ALARM_AUDIO)
            p.source()
            p.isLooping = true
            p.setOnErrorListener { broken, what, _ ->
                scope.launch { onPlayerError(broken, what) }
                true
            }
            p.prepare()
            p.setVolume(volume, volume)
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
        val ring = PendingIntent.getActivity(this, 0, ringIntent(), PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)
        // Si la pantalla se abre directo, la notificación va en un canal sin aviso arriba (si no, salen las dos)
        val direct = opensDirectly()
        return NotificationCompat.Builder(this, if (direct) Notifications.CHANNEL_RINGING_OPEN else Notifications.CHANNEL_RINGING)
            .setSmallIcon(R.drawable.ic_stat_alarm)
            .setContentTitle(getString(R.string.ringing_title))
            .setContentText(getString(R.string.ringing_text))
            .setCategory(NotificationCompat.CATEGORY_ALARM)
            .setPriority(NotificationCompat.PRIORITY_MAX)
            .setOngoing(true)
            .setContentIntent(ring)
            .apply { if (!direct) setFullScreenIntent(ring, true) }
            // Android 12+ retrasa 10 s la notificación de un servicio en primer plano; la pantalla de alarma no puede esperar.
            .setForegroundServiceBehavior(NotificationCompat.FOREGROUND_SERVICE_IMMEDIATE)
            .build()
    }

    /** Teléfono en uso y con permiso de abrir sobre otras apps: la pantalla se abre sin pasar por la notificación. */
    private fun opensDirectly() = Settings.canDrawOverlays(this) &&
        getSystemService(PowerManager::class.java).isInteractive &&
        !getSystemService(KeyguardManager::class.java).isKeyguardLocked

    private fun ringIntent() = Intent().setComponent(ComponentName(packageName, Actions.RING_ACTIVITY))
        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_NO_USER_ACTION)

    override fun onDestroy() {
        activeAlarmId = null
        stopSound()
        scope.cancel()
        if (wakeLock.isHeld) wakeLock.release()
        super.onDestroy()
    }

    companion object {
        private const val NOTIFICATION_ID = 1
        private const val MAX_CALL_PAUSE_MS = 15 * 60_000L
        private const val ERROR_RETRY_MS = 1_000L
        private const val RAMP_STEP_MS = 100L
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
