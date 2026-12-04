package com.app.alarmsets

import android.app.Application
import com.app.alarmsets.data.AlarmRepository
import com.app.alarmsets.data.SettingsRepository
import com.app.alarmsets.engine.Timeouts
import com.app.alarmsets.engine.ports.AlarmScheduler
import com.app.alarmsets.platform.Notifications
import com.app.alarmsets.platform.RingingService
import dagger.hilt.android.HiltAndroidApp
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import java.io.File
import javax.inject.Inject

/**
 * También arranca cuando un receptor despierta la app (incluso antes del primer desbloqueo),
 * así que aquí no se usa almacenamiento normal ni se llama al reconciliador salvo tras restaurar.
 */
@HiltAndroidApp
class AlarmSetsApp : Application() {
    @Inject lateinit var scheduler: AlarmScheduler
    @Inject lateinit var repository: AlarmRepository
    @Inject lateinit var settings: SettingsRepository
    @Inject lateinit var appScope: CoroutineScope

    override fun onCreate() {
        super.onCreate()
        Notifications.createChannels(this)
        installCrashHandler()
        checkRestore()
    }

    /** Justo antes de cerrarse por un fallo, programa el vigilante: la alarma vuelve a sonar en ~2 s. */
    private fun installCrashHandler() {
        val previous = Thread.getDefaultUncaughtExceptionHandler()
        Thread.setDefaultUncaughtExceptionHandler { thread, error ->
            RingingService.activeAlarmId?.let {
                runCatching { scheduler.scheduleWatchdog(it, System.currentTimeMillis() + Timeouts.WATCHDOG_AFTER_CRASH_MS) }
            }
            previous?.uncaughtException(thread, error)
        }
    }

    /** La marca de instalación no se copia en la nube: si falta y hay alarmas, se restauró una copia. */
    private fun checkRestore() {
        val marker = File(createDeviceProtectedStorageContext().noBackupFilesDir, "installed")
        if (marker.exists()) return
        // Sin esperar: MainActivity decide una sola vez si abre el primer uso. Solo pasa en el primer arranque
        runBlocking { settings.repeatPermissionsAfterRestore() }
        appScope.launch {
            if (repository.hasAlarms()) repository.clearAfterRestore()
            marker.createNewFile()
        }
    }
}
