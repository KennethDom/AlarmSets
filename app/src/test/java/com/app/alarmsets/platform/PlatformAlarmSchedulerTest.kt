package com.app.alarmsets.platform

import android.app.AlarmManager
import android.app.Application
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.shadows.ShadowAlarmManager

/** Lo que de verdad le llega a Android al programar alarmas y vigilantes. */
@RunWith(RobolectricTestRunner::class)
@Config(application = Application::class) // sin Hilt ni base de datos: solo platform/
class PlatformAlarmSchedulerTest {
    private val context = RuntimeEnvironment.getApplication()
    private val alarmManager = context.getSystemService(AlarmManager::class.java)
    private val shadow = shadowOf(alarmManager)
    private val scheduler = PlatformAlarmScheduler(context)
    private val health = HealthCheck(context)

    private fun scheduled() = shadow.scheduledAlarms.map { alarm ->
        Triple(shadowOf(alarm.operation).savedIntent, alarm.triggerAtMs, alarm.alarmClockInfo)
    }

    @Test fun alarmIsAnAlarmClockThatOpensTheApp() {
        assertTrue(scheduler.schedule(7, 1_000_000))
        val (intent, at, info) = scheduled().single()
        assertEquals(Actions.FIRE, intent.action)
        assertEquals(7L, intent.getLongExtra(Actions.EXTRA_ALARM_ID, -1))
        assertEquals(1_000_000L, at)
        val clock = requireNotNull(info) { "setAlarmClock, no una alarma normal" }
        assertEquals(context.packageName, clock.showIntent?.creatorPackage)
        assertEquals(1_000_000L, health.nextSystemAlarmIsOurs())
    }

    @Test fun watchdogIsSeparateAndHiddenFromStatus() {
        scheduler.schedule(7, 2_000_000)
        scheduler.scheduleWatchdog(7, 1_000_000)
        assertEquals(2, shadow.scheduledAlarms.size)
        val watchdog = scheduled().single { it.first.action == Actions.WATCHDOG }
        assertNull("sin showIntent", watchdog.third?.showIntent)
        assertNull("Estado no muestra la hora del vigilante", health.nextSystemAlarmIsOurs())

        scheduler.cancel(7)
        assertEquals("cancelar la alarma no toca el vigilante", listOf(Actions.WATCHDOG), scheduled().map { it.first.action })
        scheduler.cancelWatchdog(7)
        assertTrue(shadow.scheduledAlarms.isEmpty())
    }

    @Test fun reschedulingReplacesInsteadOfAdding() {
        scheduler.schedule(7, 1_000_000)
        scheduler.schedule(7, 3_000_000)
        scheduler.schedule(8, 2_000_000)
        val byId = scheduled().associate { it.first.getLongExtra(Actions.EXTRA_ALARM_ID, -1) to it.second }
        assertEquals(mapOf(7L to 3_000_000L, 8L to 2_000_000L), byId)
    }

    // shortcut: el falso de Robolectric no lanza SecurityException, así que schedule() → false no se prueba aquí
    @Test fun revokedExactAlarmPermissionShowsInStatus() {
        ShadowAlarmManager.setCanScheduleExactAlarms(false)
        assertFalse(health.items().single { it.key == "exact" }.ok)
    }
}
