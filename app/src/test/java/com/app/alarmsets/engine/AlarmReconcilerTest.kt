package com.app.alarmsets.engine

import com.app.alarmsets.engine.model.Group
import com.app.alarmsets.engine.model.Reason
import com.app.alarmsets.engine.model.RingState
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class AlarmReconcilerTest {
    private val w = World()
    private suspend fun reconcile(reason: Reason = Reason.DATA_CHANGED) = w.reconciler.reconcile(reason)

    @Test fun idempotent() = runTest {
        w.add(alarm(1), alarm(2, hour = 7))
        reconcile()
        val first = w.scheduler.alarms.toMap()
        reconcile()
        assertEquals(first, w.scheduler.alarms)
        assertEquals(2, w.store.scheduled.size)
    }

    @Test fun refusedAlarmIsNotStoredAsScheduled() = runTest {
        w.add(alarm(1), alarm(2, hour = 7))
        w.scheduler.refused += 2L
        reconcile()
        // Inicio muestra la siguiente según esta lista: una que Android no aceptó no debe salir como si fuera a sonar.
        assertEquals(listOf(1L), w.store.scheduled.map { it.alarmId })
    }

    @Test fun cancelsAlarmsThatShouldNotRing() = runTest {
        w.add(alarm(1, groupId = 9))
        w.store.groups[9] = Group(9, "Escuela", true, 0)
        reconcile()
        assertTrue(1L in w.scheduler.alarms)
        w.store.groups[9] = Group(9, "Escuela", false, 0)
        reconcile()
        assertTrue(w.scheduler.alarms.isEmpty())
    }

    @Test fun deletingAlarmOrGroupLeavesNoOrphans() = runTest {
        w.add(alarm(1), alarm(2, groupId = 9))
        w.store.groups[9] = Group(9, "Escuela", true, 0)
        reconcile()
        w.store.alarms.remove(1L)
        w.store.groups.remove(9L)
        w.store.alarms.remove(2L) // en cascada
        reconcile()
        assertTrue(w.scheduler.alarms.isEmpty())
        assertTrue(w.store.scheduled.isEmpty())
    }

    @Test fun disablingGroupCancelsRingingSession() = runTest {
        w.add(alarm(1, groupId = 9), alarm(2))
        w.store.groups[9] = Group(9, "Escuela", true, 0)
        w.controller.onFire(1)
        w.controller.onFire(2)
        w.store.groups[9] = Group(9, "Escuela", false, 0)
        reconcile()
        assertNull(w.store.sessions[1])
        assertEquals("la de la fila pasa a sonar", RingState.RINGING, w.store.sessions[2]?.state)
    }

    @Test fun snoozedIsScheduledAtEarliest() = runTest {
        w.add(alarm(1, hour = 5, minute = 3)) // ahora son las 5:00
        w.controller.onFire(1)
        w.controller.onSnooze(1) // 5:05
        reconcile()
        val normal = w.clock.millis() + 3 * 60_000
        assertEquals("el disparo normal de las 5:03 es antes", normal, w.scheduler.alarms[1])

        w.add(alarm(2, hour = 6))
        w.controller.onFire(2)
        w.controller.onSnooze(2)
        reconcile()
        assertEquals(w.clock.millis() + 5 * 60_000, w.scheduler.alarms[2])
    }

    @Test fun detectsMissedOnceAndIgnoresManualTimeChangeAndBoot() = runTest {
        w.add(alarm(1, hour = 5, minute = 10))
        reconcile()
        w.clock.advance(20 * 60_000) // 5:20, nunca llegó el disparo
        reconcile(Reason.TIME_CHANGED)
        assertTrue("cambio manual de hora: no cuenta", w.output.missed.isEmpty())

        w.add(alarm(2, hour = 5, minute = 30))
        reconcile()
        w.clock.advance(20 * 60_000) // 5:40
        w.scheduler.bootTime = w.clock.millis() - 60_000 // el teléfono arrancó a las 5:39
        reconcile(Reason.BOOT)
        assertTrue("estaba apagado: no cuenta", w.output.missed.isEmpty())

        w.add(alarm(3, hour = 5, minute = 50))
        reconcile()
        w.clock.advance(20 * 60_000) // 6:00
        reconcile(Reason.APP_OPEN)
        assertEquals(listOf(3L), w.output.missed.map { it.first })
        reconcile(Reason.APP_OPEN)
        assertEquals("una sola vez", 1, w.output.missed.size)
    }

    @Test fun missedOneShotIsTurnedOffButRepeatingStaysOn() = runTest {
        w.add(alarm(1, hour = 5, minute = 10), alarm(2, hour = 5, minute = 10, days = 0b1111111))
        reconcile()
        w.clock.advance(20 * 60_000) // 5:20, ninguna sonó
        reconcile(Reason.APP_OPEN)
        assertEquals(false, w.store.alarms[1]?.enabled)
        assertTrue("no se programa para mañana", 1L !in w.scheduler.alarms)
        assertEquals(true, w.store.alarms[2]?.enabled)
        assertTrue(2L in w.scheduler.alarms)
    }

    @Test fun firedOrEditedIsNotMissed() = runTest {
        w.add(alarm(1, hour = 5, minute = 10), alarm(2, hour = 5, minute = 10))
        reconcile() // 5:00
        w.clock.advance(5 * 60_000)
        w.add(alarm(2, hour = 7)) // 5:05: el usuario la cambia a las 7:00
        reconcile()
        w.clock.advance(5 * 60_000)
        w.controller.onFire(1) // 5:10: la 1 sí sonó
        w.controller.onSolved(1)
        reconcile()
        w.clock.advance(20 * 60_000)
        reconcile(Reason.APP_OPEN)
        assertTrue(w.output.missed.isEmpty())
    }

    @Test fun doesNotTouchWatchdogs() = runTest {
        w.add(alarm(1))
        w.controller.onFire(1)
        reconcile()
        assertTrue(1L in w.scheduler.watchdogs)
    }
}
