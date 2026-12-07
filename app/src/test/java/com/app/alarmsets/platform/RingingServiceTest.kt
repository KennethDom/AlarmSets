package com.app.alarmsets.platform

import android.app.AlarmManager
import android.app.Notification
import android.content.Context
import android.os.Looper
import androidx.test.core.app.ApplicationProvider
import com.app.alarmsets.engine.FakeStore
import com.app.alarmsets.engine.MutableClock
import com.app.alarmsets.engine.Timeouts
import com.app.alarmsets.engine.alarm
import com.app.alarmsets.engine.model.Difficulty
import com.app.alarmsets.engine.model.GameIds
import com.app.alarmsets.engine.model.RingSession
import com.app.alarmsets.engine.model.RingState
import dagger.hilt.android.testing.HiltAndroidRule
import dagger.hilt.android.testing.HiltAndroidTest
import dagger.hilt.android.testing.HiltTestApplication
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.fail
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.android.controller.ServiceController
import org.robolectric.annotation.Config
import java.time.Duration
import javax.inject.Inject

/** El servicio que suena: primer plano, temporizador del juego y que suelte la alarma al cerrarse. */
@HiltAndroidTest
@RunWith(RobolectricTestRunner::class)
@Config(application = HiltTestApplication::class)
class RingingServiceTest {
    @get:Rule val hilt = HiltAndroidRule(this)
    @Inject lateinit var store: FakeStore
    @Inject lateinit var clock: MutableClock

    private val services = mutableListOf<ServiceController<RingingService>>()

    @Before fun setUp() = hilt.inject()

    @After fun tearDown() = services.forEach { it.destroy() }

    private fun start() = Robolectric.buildService(RingingService::class.java).create().startCommand(0, 1).also { services += it }

    /** El tono se prepara en Dispatchers.IO: hay que esperar a que vuelva al hilo principal. */
    private fun idleUntil(what: String, done: () -> Boolean) {
        repeat(500) {
            shadowOf(Looper.getMainLooper()).idle()
            if (done()) return
            Thread.sleep(10)
        }
        fail("no pasó: $what")
    }

    private fun ringing(id: Long) {
        store.alarms[id] = alarm(id, game = GameIds.HOLD, difficulty = Difficulty.EASY)
        store.sessions[id] = RingSession(id, RingState.RINGING, currentDifficulty = Difficulty.EASY, startedAt = clock.millis())
    }

    @Test fun withNothingRingingItStopsItself() {
        val service = start().get()
        idleUntil("se detiene solo") { shadowOf(service).isStoppedBySelf }
        assertNull(RingingService.activeAlarmId)
    }

    @Test fun ringingAlarmGoesForegroundAndStartsTheGameTimer() {
        ringing(1)
        val controller = start()
        idleUntil("arma el temporizador") { store.sessions[1]?.timerEndsAt != null }

        assertEquals(1L, RingingService.activeAlarmId)
        val notification = requireNotNull(shadowOf(controller.get()).lastForegroundNotification)
        assertEquals(Notification.CATEGORY_ALARM, notification.category)
        assertNotNull("abre la pantalla que suena sobre el bloqueo", notification.fullScreenIntent)

        controller.destroy()
        services.clear()
        assertNull("al cerrarse suelta la alarma: el vigilante la recupera", RingingService.activeAlarmId)
    }

    @Test fun ringingTenMinutesSnoozesItself() {
        ringing(1)
        start()
        idleUntil("arma el temporizador") { store.sessions[1]?.timerEndsAt != null }
        shadowOf(Looper.getMainLooper()).idleFor(Duration.ofMillis(Timeouts.RING_LIMIT_MS + 2_000))
        idleUntil("se pospone sola") { store.sessions[1]?.state == RingState.SNOOZED }
        assertEquals(1, store.sessions[1]?.timeoutCount)
        val alarms = shadowOf(ApplicationProvider.getApplicationContext<Context>().getSystemService(AlarmManager::class.java))
        idleUntil("programa cuándo vuelve a sonar") { alarms.scheduledAlarms.isNotEmpty() }
    }
}
