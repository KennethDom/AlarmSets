package com.app.alarmsets.data

import com.app.alarmsets.engine.alarm
import com.app.alarmsets.engine.model.Difficulty
import com.app.alarmsets.engine.model.GameIds
import org.junit.Assert.assertEquals
import org.junit.Test

class GroupEditTest {
    private val from = alarm(1, days = 0b0011111)

    @Test fun `sin cambios cada alarma queda igual`() {
        val other = alarm(2, hour = 7, days = 0b1100000, game = GameIds.MATH).copy(skipUntil = 99)
        assertEquals(other, applyGroupEdit(other, from, from))
    }

    @Test fun `solo se aplica lo que cambió y la hora no se toca`() {
        val other = alarm(2, hour = 7, days = 0b1100000, game = GameIds.MATH).copy(skipUntil = 99)
        val to = from.copy(vibrate = false, snoozeMinutes = 10)
        val out = applyGroupEdit(other, from, to)
        assertEquals(other.copy(vibrate = false, snoozeMinutes = 10), out)
    }

    @Test fun `cambiar los días quita lo descartado`() {
        val other = alarm(2, days = 0b0011111).copy(skipUntil = 99)
        val out = applyGroupEdit(other, from, from.copy(days = 0b1111111))
        assertEquals(0b1111111, out.days)
        assertEquals(0L, out.skipUntil)
    }

    @Test fun `el desafío y su dificultad van juntos`() {
        val other = alarm(2, game = GameIds.MATH, difficulty = Difficulty.EASY)
        val out = applyGroupEdit(other, from, from.copy(difficulty = Difficulty.EASY))
        assertEquals(GameIds.HOLD, out.dismissGameId)
        assertEquals(Difficulty.EASY, out.difficulty)
    }
}
