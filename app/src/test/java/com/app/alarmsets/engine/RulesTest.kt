package com.app.alarmsets.engine

import com.app.alarmsets.engine.model.Days
import com.app.alarmsets.engine.model.Group
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDateTime
import java.time.ZoneId
import java.time.ZonedDateTime

class ShouldRingTest {
    private val on = Group(1, "Escuela", true, 0)
    private val off = on.copy(enabled = false)

    @Test fun combinations() {
        assertTrue(shouldRing(alarm(1), null))
        assertFalse(shouldRing(alarm(1, enabled = false), null))
        assertTrue(shouldRing(alarm(1, groupId = 1), on))
        assertFalse(shouldRing(alarm(1, groupId = 1), off))
        assertFalse(shouldRing(alarm(1, groupId = 1, enabled = false), on))
        assertFalse("grupo borrado", shouldRing(alarm(1, groupId = 1), null))
    }
}

class NextTriggerTest {
    private val mx = ZoneId.of("America/Mexico_City")
    private val ny = ZoneId.of("America/New_York")
    private fun at(zone: ZoneId, y: Int, mo: Int, d: Int, h: Int, mi: Int) = ZonedDateTime.of(y, mo, d, h, mi, 0, 0, zone)
    private fun local(zone: ZoneId, a: com.app.alarmsets.engine.model.Alarm, now: ZonedDateTime) =
        nextTrigger(a, now)?.atZone(zone)?.toLocalDateTime()

    @Test fun oneShotTodayOrTomorrow() {
        val now = at(mx, 2026, 11, 30, 5, 0) // lunes
        assertEquals(LocalDateTime.of(2026, 11, 30, 6, 0), local(mx, alarm(1, 6, 0), now))
        assertEquals(LocalDateTime.of(2026, 12, 1, 4, 0), local(mx, alarm(1, 4, 0), now))
        assertEquals("a la misma hora exacta ya pasó", LocalDateTime.of(2026, 12, 1, 5, 0), local(mx, alarm(1, 5, 0), now))
    }

    @Test fun repeatingSkipsDays() {
        val friday = at(mx, 2026, 12, 4, 7, 0)
        assertEquals("de viernes a lunes", LocalDateTime.of(2026, 12, 7, 6, 0), local(mx, alarm(1, 6, 0, Days.WEEKDAYS), friday))
    }

    @Test fun springForwardRingsAtFirstValidMinute() {
        // 2026-03-08 en Nueva York: de 2:00 se salta a 3:00.
        val now = at(ny, 2026, 3, 8, 1, 0)
        assertEquals(LocalDateTime.of(2026, 3, 8, 3, 0), local(ny, alarm(1, 2, 30), now))
    }

    @Test fun fallBackRingsOnlyFirstTime() {
        // 2026-11-01 en Nueva York: 1:30 ocurre dos veces; suena la primera (offset -4).
        val now = at(ny, 2026, 11, 1, 0, 0)
        val trigger = nextTrigger(alarm(1, 1, 30), now)!!
        assertEquals(ZonedDateTime.of(LocalDateTime.of(2026, 11, 1, 1, 30), ny).withEarlierOffsetAtOverlap().toInstant(), trigger)
        // Después de la primera, la siguiente es al día siguiente, no la repetición.
        val afterFirst = trigger.atZone(ny).plusMinutes(1)
        assertEquals(LocalDateTime.of(2026, 11, 2, 1, 30), local(ny, alarm(1, 1, 30), afterFirst))
    }

    @Test fun timezoneChangeUsesNewZone() {
        val instant = at(mx, 2026, 11, 30, 5, 0).toInstant()
        // 5:00 en México = 6:00 en Nueva York: una alarma de las 6:00 ya pasó allá, la de las 7:00 no.
        assertEquals(LocalDateTime.of(2026, 12, 1, 6, 0), local(ny, alarm(1, 6, 0), instant.atZone(ny)))
        assertEquals(LocalDateTime.of(2026, 11, 30, 7, 0), local(ny, alarm(1, 7, 0), instant.atZone(ny)))
    }

    @Test fun skippedOccurrenceJumpsToTheNextDay() {
        val now = at(mx, 2026, 11, 30, 20, 0) // lunes 8 p. m.
        val daily = alarm(1, 23, 0, days = 0b1111111)
        val tonight = nextTrigger(daily, now)!!
        assertEquals(LocalDateTime.of(2026, 12, 1, 23, 0), local(mx, daily.copy(skipUntil = tonight.toEpochMilli()), now))
    }

    @Test fun skippingTheOnlyWeekdayWaitsAWeek() {
        val now = at(mx, 2026, 11, 30, 20, 0) // lunes; ya pasó el de las 6
        val mondays = alarm(1, 6, 0, days = 0b0000001)
        val next = nextTrigger(mondays, now)!! // el lunes que viene
        assertEquals(LocalDateTime.of(2026, 12, 14, 6, 0), local(mx, mondays.copy(skipUntil = next.toEpochMilli()), now))
    }

    @Test fun anOldSkipChangesNothing() {
        val now = at(mx, 2026, 11, 30, 20, 0)
        val daily = alarm(1, 23, 0, days = 0b1111111)
        assertEquals(LocalDateTime.of(2026, 11, 30, 23, 0), local(mx, daily.copy(skipUntil = now.minusDays(1).toInstant().toEpochMilli()), now))
    }

    @Test fun noDaysMatchNeverHappensButIsSafe() {
        assertNull(nextTrigger(alarm(1, days = 0b1000_0000), at(mx, 2026, 11, 30, 5, 0)))
    }
}
