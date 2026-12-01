package com.app.alarmsets.engine

import com.app.alarmsets.engine.model.Days
import com.app.alarmsets.engine.model.Group
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.ZoneId
import java.time.ZonedDateTime

class ConflictCheckerTest {
    private val monday5am = ZonedDateTime.of(2026, 11, 30, 5, 0, 0, 0, ZoneId.of("America/Mexico_City"))
    private val groups = mapOf(1L to Group(1, "Escuela", true, 0), 2L to Group(2, "Trabajo", true, 0), 3L to Group(3, "Off", false, 0))
    private fun ids(c: List<com.app.alarmsets.engine.model.Alarm>) = c.map { it.id }

    @Test fun otherGroupSameTimeSharedDay() {
        val existing = listOf(alarm(1, 6, 0, Days.WEEKDAYS, groupId = 1))
        assertEquals(listOf(1L), ids(conflicts(alarm(9, 6, 0, 0b0000001, groupId = 2), existing, groups, monday5am)))
    }

    @Test fun noSharedDayNoConflict() {
        val existing = listOf(alarm(1, 6, 0, 0b0000001, groupId = 1)) // lunes
        assertTrue(conflicts(alarm(9, 6, 0, 0b1000000, groupId = 2), existing, groups, monday5am).isEmpty())
    }

    @Test fun sameGroupNeverConflicts() {
        val existing = listOf(alarm(1, 6, 0, Days.WEEKDAYS, groupId = 1))
        assertTrue(conflicts(alarm(9, 6, 0, Days.WEEKDAYS, groupId = 1), existing, groups, monday5am).isEmpty())
    }

    @Test fun twoUngroupedConflict() {
        val existing = listOf(alarm(1, 6, 0, Days.WEEKDAYS))
        assertEquals(1, conflicts(alarm(9, 6, 0, Days.WEEKDAYS), existing, groups, monday5am).size)
    }

    @Test fun ignoresAlarmsThatWillNotRing() {
        val existing = listOf(alarm(1, 6, 0, Days.WEEKDAYS, groupId = 3), alarm(2, 6, 0, Days.WEEKDAYS, enabled = false))
        assertTrue(conflicts(alarm(9, 6, 0, Days.WEEKDAYS), existing, groups, monday5am).isEmpty())
    }

    @Test fun oneShotCountsOnlyItsDay() {
        // De una sola vez a las 6:00, ahora lunes 5:00 → suena el lunes.
        val existing = listOf(alarm(1, 6, 0, 0b0000001, groupId = 1), alarm(2, 6, 0, 0b0000010, groupId = 2))
        assertEquals(listOf(1L), ids(conflicts(alarm(9, 6, 0, 0), existing, groups, monday5am)))
    }

    @Test fun ignoresItself() {
        val a = alarm(1, 6, 0, Days.WEEKDAYS)
        assertTrue(conflicts(a, listOf(a), groups, monday5am).isEmpty())
    }

    @Test fun rangeTimesInclusiveAndAcrossMidnight() {
        assertEquals(listOf(360, 365, 370, 375, 380, 385, 390), rangeTimes(360, 390, 5))
        assertEquals(listOf(360), rangeTimes(360, 360, 5))
        assertEquals(listOf(1410, 1425, 0, 15, 30), rangeTimes(1410, 30, 15))
    }

    @Test fun defaultTimeRoundsUpToNextFive() {
        assertEquals(5 * 60 + 5, defaultNewAlarmMinute(monday5am))
        assertEquals(5 * 60 + 10, defaultNewAlarmMinute(monday5am.withMinute(7)))
        assertEquals(0, defaultNewAlarmMinute(monday5am.withHour(23).withMinute(57)))
    }
}
