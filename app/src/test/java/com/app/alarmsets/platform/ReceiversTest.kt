package com.app.alarmsets.platform

import android.app.AlarmManager
import android.content.Intent
import android.os.Looper
import com.app.alarmsets.engine.FakeStore
import com.app.alarmsets.engine.MutableClock
import com.app.alarmsets.engine.Timeouts
import com.app.alarmsets.engine.alarm
import com.app.alarmsets.engine.model.RingState
import dagger.hilt.android.testing.HiltAndroidRule
import dagger.hilt.android.testing.HiltAndroidTest
import dagger.hilt.android.testing.HiltTestApplication
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import javax.inject.Inject

/** Los receptores con el motor y el AlarmManager reales, a través de difusiones de verdad (goAsync incluido). */
@HiltAndroidTest
@RunWith(RobolectricTestRunner::class)
@Config(application = HiltTestApplication::class)
class ReceiversTest {
    @get:Rule val hilt = HiltAndroidRule(this)
    @Inject lateinit var store: FakeStore
    @Inject lateinit var clock: MutableClock
    @Inject lateinit var scheduler: PlatformAlarmScheduler

    private val context = RuntimeEnvironment.getApplication()
    private val app = shadowOf(context)

    /** (acción, id, hora) de cada alarma registrada en Android. */
    private fun androidAlarms() = shadowOf(context.getSystemService(AlarmManager::class.java)).scheduledAlarms.map {
        val intent = shadowOf(it.operation).savedIntent
        Triple(intent.action, intent.getLongExtra(Actions.EXTRA_ALARM_ID, -1), it.triggerAtMs)
    }.toSet()

    private fun send(intent: Intent) {
        context.sendBroadcast(intent)
        shadowOf(Looper.getMainLooper()).idle()
    }

    private fun alarmIntent(action: String, id: Long?) = Intent(context, AlarmReceiver::class.java).setAction(action)
        .apply { id?.let { putExtra(Actions.EXTRA_ALARM_ID, it) } }

    private fun startedServices() = generateSequence { app.nextStartedService }.map { it.component?.className }.toList()

    @Before fun setUp() = hilt.inject()

    @Test fun fireRingsWatchesAndSchedulesTheNextDay() {
        store.alarms[1] = alarm(1, hour = 5, minute = 0, days = 0b1111111)
        clock.advance(60_000) // 5:01
        send(alarmIntent(Actions.FIRE, 1))

        assertEquals(RingState.RINGING, store.sessions[1]?.state)
        assertEquals(listOf(RingingService::class.java.name), startedServices())
        val now = clock.millis()
        assertEquals(
            setOf(
                Triple(Actions.WATCHDOG, 1L, now + Timeouts.WATCHDOG_MS),
                Triple(Actions.FIRE, 1L, now - 60_000 + DAY_MS), // mañana a las 5:00
            ),
            androidAlarms(),
        )
    }

    @Test fun watchdogBringsBackAnAlarmWhoseServiceDied() {
        store.alarms[1] = alarm(1)
        send(alarmIntent(Actions.FIRE, 1))
        startedServices() // el servicio no llegó a correr: RingingService.activeAlarmId sigue vacío
        clock.advance(Timeouts.WATCHDOG_MS)
        send(alarmIntent(Actions.WATCHDOG, 1))

        assertEquals(RingState.EMERGENCY_HOLD, store.sessions[1]?.state)
        assertEquals(listOf(RingingService::class.java.name), startedServices())
        assertTrue(Triple(Actions.WATCHDOG, 1L, clock.millis() + Timeouts.WATCHDOG_MS) in androidAlarms())
    }

    @Test fun watchdogOfAFinishedAlarmCancelsItself() {
        scheduler.scheduleWatchdog(1, clock.millis() + Timeouts.WATCHDOG_MS)
        send(alarmIntent(Actions.WATCHDOG, 1))
        assertTrue(androidAlarms().isEmpty())
        assertTrue(startedServices().isEmpty())
    }

    @Test fun fireWithoutIdIsIgnored() {
        store.alarms[1] = alarm(1)
        send(alarmIntent(Actions.FIRE, null))
        assertNull(store.sessions[1])
        assertTrue(store.events.isEmpty())
    }

    @Test fun bootSchedulesAgainWhatAndroidErased() {
        store.alarms[1] = alarm(1, hour = 7)
        send(Intent(Intent.ACTION_BOOT_COMPLETED).setClass(context, SystemEventsReceiver::class.java))
        assertEquals(setOf(Triple(Actions.FIRE, 1L, clock.millis() + 2 * HOUR_MS)), androidAlarms())
    }

    private companion object {
        const val HOUR_MS = 60 * 60_000L
        const val DAY_MS = 24 * HOUR_MS
    }
}
