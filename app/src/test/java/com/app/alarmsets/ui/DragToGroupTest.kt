package com.app.alarmsets.ui

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import com.app.alarmsets.ui.home.DragToGroup
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class DragToGroupTest {
    private fun drag() = DragToGroup().apply {
        place("g1", Rect(0f, 0f, 100f, 100f))
        place("a2", Rect(0f, 110f, 100f, 210f))
        place("a3", Rect(0f, 220f, 100f, 320f))
    }

    @Test fun `soltar sobre un grupo devuelve la alarma y el grupo`() {
        val d = drag()
        d.start(3)
        d.move(Offset(0f, -220f))
        assertEquals(3L to "g1", d.end())
        assertNull(d.alarmId)
    }

    @Test fun `soltar sobre otra alarma la devuelve como destino`() {
        val d = drag()
        d.start(3)
        d.move(Offset(0f, -100f))
        assertEquals("a2", d.target())
        assertEquals(3L to "a2", d.end())
    }

    @Test fun `soltar en un lugar vacío o sobre sí misma no hace nada`() {
        val d = drag()
        d.start(3)
        d.move(Offset(0f, 5f))
        assertNull(d.end())
        d.start(3)
        d.move(Offset(0f, 500f))
        assertNull(d.end())
    }

    @Test fun `una tarjeta que salió de la pantalla ya no es destino`() {
        val d = drag()
        d.forget("g1")
        d.start(3)
        d.move(Offset(0f, -220f))
        assertNull(d.end())
    }
}
