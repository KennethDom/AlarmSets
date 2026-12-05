package com.app.alarmsets.ui

import com.app.alarmsets.ui.common.dayRun
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class DayRunTest {
    // Bit 0 = lunes … bit 6 = domingo.
    @Test fun `tres o más días seguidos son un rango`() {
        assertEquals(0..2, dayRun(0b0000111)) // lun - mié
        assertEquals(2..6, dayRun(0b1111100)) // mié - dom
    }

    @Test fun `con huecos o menos de tres días no hay rango`() {
        assertNull(dayRun(0b0000011)) // lun, mar
        assertNull(dayRun(0b0001011)) // lun, mar, jue
        assertNull(dayRun(0b1000001)) // dom y lun no cuentan como seguidos
    }
}
