package com.app.alarmsets.platform

import android.app.AlarmManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.app.alarmsets.engine.AlarmReconciler
import com.app.alarmsets.engine.RingSessionController
import com.app.alarmsets.engine.model.Reason
import com.app.alarmsets.engine.ports.AlarmStore
import com.app.alarmsets.engine.ports.EventType
import dagger.hilt.EntryPoint
import dagger.hilt.InstallIn
import dagger.hilt.android.EntryPointAccessors
import dagger.hilt.components.SingletonComponent
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch

// Los receptores usan un EntryPoint en vez de @AndroidEntryPoint: Kotlin no deja llamar a super.onReceive abstracto.
@EntryPoint
@InstallIn(SingletonComponent::class)
interface EngineEntryPoint {
    fun controller(): RingSessionController
    fun reconciler(): AlarmReconciler
    fun store(): AlarmStore
    fun appScope(): CoroutineScope
}

private fun Context.engine() = EntryPointAccessors.fromApplication(applicationContext, EngineEntryPoint::class.java)

/**
 * Corre cada paso aunque falle el anterior: un error al sonar no debe impedir reprogramar.
 * El error va a [onError] en vez de cerrar la app.
 */
internal suspend fun runSteps(steps: List<suspend () -> Unit>, onError: suspend (Exception) -> Unit) {
    for (step in steps) {
        try {
            step()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            try {
                onError(e)
            } catch (logError: CancellationException) {
                throw logError
            } catch (_: Exception) {
                // si ni el registro funciona, se sigue con el siguiente paso
            }
        }
    }
}

/** Corre [steps] fuera del hilo principal y mantiene vivo el receptor hasta que terminan. */
private fun BroadcastReceiver.runAsync(context: Context, alarmId: Long?, vararg steps: suspend EngineEntryPoint.() -> Unit) {
    val pending = goAsync()
    val engine = context.engine()
    engine.appScope().launch {
        try {
            runSteps(steps.map { step -> suspend { engine.step() } }) { e ->
                engine.store().log(EventType.FAILED, alarmId, "error: $e")
            }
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
            Actions.FIRE -> runAsync(
                context, id,
                { controller().onFire(id) },
                { reconciler().reconcile(Reason.DATA_CHANGED) }, // programa la siguiente vez
            )
            Actions.WATCHDOG -> runAsync(context, id, { controller().onWatchdog(id) })
        }
    }
}

/** Las acciones del filtro de [SystemEventsReceiver] en el manifiesto; cualquier otra se ignora. */
internal fun reasonFor(action: String?): Reason? = when (action) {
    Intent.ACTION_BOOT_COMPLETED, Intent.ACTION_LOCKED_BOOT_COMPLETED -> Reason.BOOT
    Intent.ACTION_MY_PACKAGE_REPLACED -> Reason.APP_UPDATED
    Intent.ACTION_TIME_CHANGED, Intent.ACTION_TIMEZONE_CHANGED -> Reason.TIME_CHANGED
    AlarmManager.ACTION_SCHEDULE_EXACT_ALARM_PERMISSION_STATE_CHANGED -> Reason.PERMISSION_CHANGED
    else -> null
}

class SystemEventsReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val reason = reasonFor(intent.action) ?: return
        runAsync(
            context, null,
            { if (reason == Reason.BOOT) controller().onBoot() },
            { reconciler().reconcile(reason) },
        )
    }
}
