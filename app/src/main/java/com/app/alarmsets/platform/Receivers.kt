package com.app.alarmsets.platform

import android.app.AlarmManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.app.alarmsets.engine.AlarmReconciler
import com.app.alarmsets.engine.RingSessionController
import com.app.alarmsets.engine.model.Reason
import dagger.hilt.EntryPoint
import dagger.hilt.InstallIn
import dagger.hilt.android.EntryPointAccessors
import dagger.hilt.components.SingletonComponent
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch

// Los receptores usan un EntryPoint en vez de @AndroidEntryPoint: Kotlin no deja llamar a super.onReceive abstracto.
@EntryPoint
@InstallIn(SingletonComponent::class)
interface EngineEntryPoint {
    fun controller(): RingSessionController
    fun reconciler(): AlarmReconciler
    fun appScope(): CoroutineScope
}

private fun Context.engine() = EntryPointAccessors.fromApplication(applicationContext, EngineEntryPoint::class.java)

/** Corre [block] fuera del hilo principal y mantiene vivo el receptor hasta que termina. */
private fun BroadcastReceiver.runAsync(context: Context, block: suspend EngineEntryPoint.() -> Unit) {
    val pending = goAsync()
    val engine = context.engine()
    engine.appScope().launch {
        try {
            engine.block()
        } finally {
            pending.finish()
        }
    }
}

class AlarmReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val id = intent.getLongExtra(Actions.EXTRA_ALARM_ID, -1)
        if (id < 0) return
        when (intent.action) {
            Actions.FIRE -> runAsync(context) {
                controller().onFire(id)
                reconciler().reconcile(Reason.DATA_CHANGED) // programa la siguiente vez
            }
            Actions.WATCHDOG -> runAsync(context) { controller().onWatchdog(id) }
        }
    }
}

class SystemEventsReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val reason = when (intent.action) {
            Intent.ACTION_BOOT_COMPLETED, Intent.ACTION_LOCKED_BOOT_COMPLETED -> Reason.BOOT
            Intent.ACTION_MY_PACKAGE_REPLACED -> Reason.APP_UPDATED
            Intent.ACTION_TIME_CHANGED, Intent.ACTION_TIMEZONE_CHANGED -> Reason.TIME_CHANGED
            AlarmManager.ACTION_SCHEDULE_EXACT_ALARM_PERMISSION_STATE_CHANGED -> Reason.PERMISSION_CHANGED
            else -> return
        }
        runAsync(context) {
            if (reason == Reason.BOOT) controller().onBoot()
            reconciler().reconcile(reason)
        }
    }
}
