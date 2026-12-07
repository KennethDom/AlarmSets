package com.app.alarmsets.engine

import com.app.alarmsets.engine.model.Difficulty
import com.app.alarmsets.engine.model.GameIds
import com.app.alarmsets.engine.model.Group
import com.app.alarmsets.engine.model.RingState
import com.app.alarmsets.engine.ports.EventType
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class RingSessionControllerTest {
    private val w = World()
    private val c = w.controller
    private fun state(id: Long) = w.store.sessions[id]?.state

    @Test fun unansweredSnoozesItselfOnceWithoutUsingUserSnoozesThenTurnsOff() = runTest {
        w.add(alarm(1, days = 0, snoozeMax = 1))
        c.onFire(1)
        c.onTimeout(1)
        val s = w.store.sessions[1]!!
        assertEquals(RingState.SNOOZED, s.state)
        assertEquals(w.clock.millis() + 5 * 60_000, s.nextFireAt)
        assertEquals("no gasta los del usuario", 0, s.snoozeCount)
        assertNull(w.output.ringing)

        c.onFire(1)
        assertEquals(1, w.store.sessions[1]!!.timeoutCount)
        c.onTimeout(1)
        assertNull("se apagó", state(1))
        assertNull(w.output.ringing)
        assertEquals(listOf(1L), w.output.unanswered)
        assertEquals("la de una sola vez queda apagada", false, w.store.alarms[1]?.enabled)
    }

    @Test fun refusedStartIsLoggedAndLeftToTheWatchdog() = runTest {
        w.add(alarm(1))
        w.output.refuseStart = true
        c.onFire(1)
        assertTrue("queda en el historial", EventType.FAILED to 1L in w.store.events)
        assertTrue("el vigilante lo reintenta", 1L in w.scheduler.watchdogs)
    }

    @Test fun userSnoozeResetsTheAutoSnooze() = runTest {
        w.add(alarm(1))
        c.onFire(1)
        c.onTimeout(1)
        c.onFire(1)
        c.onSnooze(1)
        c.onFire(1)
        c.onTimeout(1)
        assertEquals("tras posponer el usuario, vuelve a posponerse sola", RingState.SNOOZED, state(1))
    }

    @Test fun timeoutInEmergencyAlsoEnds() = runTest {
        w.add(alarm(1))
        c.onFire(1)
        c.onGameMissing(1)
        c.onTimeout(1)
        c.onFire(1)
        c.onTimeout(1)
        assertNull(state(1))
    }

    @Test fun snoozeUntilLimitAndResetOnRefire() = runTest {
        w.add(alarm(1, snoozeMax = 2))
        c.onFire(1)
        c.onSnooze(1)
        val s = w.store.sessions[1]!!
        assertEquals(RingState.SNOOZED, s.state)
        assertEquals(w.clock.millis() + 5 * 60_000, s.nextFireAt)
        assertEquals(0, s.timeoutCount)
        assertEquals(Difficulty.HARD, s.currentDifficulty)
        assertNull("se detuvo el sonido", w.output.ringing)
        assertTrue("sin vigilante al posponer", w.scheduler.watchdogs.isEmpty())

        c.onFire(1)
        assertEquals(1, w.store.sessions[1]!!.snoozeCount)
        c.onSnooze(1)
        c.onFire(1)
        c.onSnooze(1)
        assertEquals("tercera vez no se permite", RingState.RINGING, state(1))
    }

    @Test fun snoozeWithChosenMinutesIsClamped() = runTest {
        w.add(alarm(1))
        c.onFire(1)
        c.onSnooze(1, minutes = 12)
        assertEquals(w.clock.millis() + 12 * 60_000, w.store.sessions[1]!!.nextFireAt)

        c.onFire(1)
        c.onSnooze(1, minutes = 500)
        assertEquals("tope de 60 minutos", w.clock.millis() + 60 * 60_000, w.store.sessions[1]!!.nextFireAt)
    }

    @Test fun snoozeAllowedFromEmergency() = runTest {
        w.add(alarm(1))
        c.onFire(1)
        c.onGameMissing(1)
        c.onSnooze(1)
        assertEquals(RingState.SNOOZED, state(1))
    }

    @Test fun solvedOneShotDisablesAlarm() = runTest {
        w.add(alarm(1, days = 0))
        c.onFire(1)
        c.onSolved(1)
        assertNull(state(1))
        assertFalse(w.store.alarms[1]!!.enabled)
        assertNull(w.output.ringing)
    }

    @Test fun secondAlarmQueuesAndRingsOnAnyExit() = runTest {
        w.add(alarm(1), alarm(2), alarm(3))
        c.onFire(1)
        c.onFire(2)
        w.clock.advance(1)
        c.onFire(3)
        assertEquals(RingState.QUEUED, state(2))
        c.onSnooze(1)
        assertEquals("la más antigua de la fila", RingState.RINGING, state(2))
        assertEquals(2L, w.output.ringing)
        c.onSolved(2)
        assertEquals(RingState.RINGING, state(3))
    }

    @Test fun watchdogScheduledWhileActiveAndCancelledAfter() = runTest {
        w.add(alarm(1))
        c.onFire(1)
        assertEquals(w.clock.millis() + Timeouts.WATCHDOG_MS, w.scheduler.watchdogs[1])
        c.onSolved(1)
        assertTrue(w.scheduler.watchdogs.isEmpty())
    }

    @Test fun watchdogRecoversAfterCrash() = runTest {
        w.add(alarm(1))
        c.onFire(1)
        c.onWatchdog(1)
        assertEquals("servicio vivo: solo reprograma", RingState.RINGING, state(1))
        w.output.ringing = null // la app se cerró por un fallo
        w.clock.advance(10_000)
        c.onWatchdog(1)
        assertEquals(RingState.EMERGENCY_HOLD, state(1))
        assertEquals(1L, w.output.ringing)
        assertEquals(w.clock.millis() + Timeouts.WATCHDOG_MS, w.scheduler.watchdogs[1])
    }

    @Test fun gameMissingGoesToEmergency() = runTest {
        w.add(alarm(1))
        c.onFire(1)
        c.onGameMissing(1)
        assertEquals(RingState.EMERGENCY_HOLD, state(1))
    }

    @Test fun fireOfDisabledOrDeletedAlarmDoesNothing() = runTest {
        w.add(alarm(1, groupId = 9))
        w.store.groups[9] = Group(9, "Escuela", false, 0)
        c.onFire(1)
        c.onFire(42)
        assertTrue(w.store.sessions.isEmpty())
    }

    @Test fun bootRingsOneAndQueuesTheRestInOrder() = runTest {
        w.add(alarm(1), alarm(2), alarm(3), alarm(4))
        c.onFire(1)
        w.clock.advance(1)
        c.onFire(4) // queda en fila
        val now = w.clock.millis()
        w.store.sessions[2] = w.store.sessions[1]!!.copy(alarmId = 2, state = RingState.SNOOZED, nextFireAt = now - 2_000)
        w.store.sessions[3] = w.store.sessions[1]!!.copy(alarmId = 3, state = RingState.SNOOZED, nextFireAt = now - 1_000)
        w.output.ringing = null // el teléfono se apagó

        c.onBoot()
        assertEquals(RingState.RINGING, state(1))
        assertEquals(1L, w.output.ringing)
        val queue = w.store.sessions.values.filter { it.state == RingState.QUEUED }.sortedBy { it.queuedAt }.map { it.alarmId }
        assertEquals(listOf(2L, 3L, 4L), queue)
    }

    @Test fun bootDropsSessionsOlderThanTwoHours() = runTest {
        w.add(alarm(1))
        c.onFire(1)
        w.output.ringing = null
        w.clock.advance(Timeouts.STALE_SESSION_MS + 1)
        c.onBoot()
        assertNull(state(1))
        assertEquals(1, w.output.missed.size)
        assertEquals("la de una sola vez se apaga", false, w.store.alarms[1]?.enabled)
    }

    @Test fun bootKeepsFutureSnooze() = runTest {
        w.add(alarm(1))
        c.onFire(1)
        c.onSnooze(1)
        c.onBoot()
        assertEquals(RingState.SNOOZED, state(1))
    }
}
