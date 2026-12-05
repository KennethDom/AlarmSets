package com.app.alarmsets.ui

import android.app.Application
import com.app.alarmsets.ui.common.ringsIn
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import java.time.Duration

@RunWith(RobolectricTestRunner::class)
@Config(application = Application::class, qualifiers = "es")
class RingsInTest {
    private val res = RuntimeEnvironment.getApplication().resources

    @Test fun minutesRoundUpAndJoinWithY() {
        assertEquals("La alarma sonará en 1 minuto", ringsIn(res, Duration.ofSeconds(20)))
        assertEquals("La alarma sonará en 27 minutos", ringsIn(res, Duration.ofSeconds(26 * 60 + 5)))
        assertEquals("La alarma sonará en 23 horas y 50 minutos", ringsIn(res, Duration.ofMinutes(23 * 60 + 50)))
        assertEquals("La alarma sonará en 2 días, 1 hora y 5 minutos", ringsIn(res, Duration.ofMinutes(2 * 1440 + 65)))
        assertEquals("La alarma sonará en 1 hora", ringsIn(res, Duration.ofMinutes(60)))
    }
}
