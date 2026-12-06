package com.app.alarmsets.ui.common

import android.content.Context
import android.content.res.Resources
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.app.alarmsets.ui.theme.LocalPalette
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import com.app.alarmsets.R
import com.app.alarmsets.engine.model.Alarm
import com.app.alarmsets.engine.nextTrigger
import java.time.Duration
import java.time.Instant
import java.time.ZonedDateTime

/** El aviso de abajo. Propio y no un Toast: el de Android sale claro aunque la app esté en oscuro y con el ícono de la app. */
object Notice {
    val text = MutableStateFlow<String?>(null)
}

/** Al guardar o encender una alarma, como el reloj del teléfono: "La alarma sonará en 23 horas y 50 minutos". */
fun Context.showNextRing(alarm: Alarm) {
    val at = nextTrigger(alarm.copy(enabled = true), ZonedDateTime.now()) ?: return
    Notice.text.value = ringsIn(resources, Duration.between(Instant.now(), at))
}

@Composable
fun NoticeHost(modifier: Modifier = Modifier) {
    val text by Notice.text.collectAsState()
    val p = LocalPalette.current
    LaunchedEffect(text) {
        if (text == null) return@LaunchedEffect
        delay(NOTICE_MS)
        Notice.text.value = null
    }
    AnimatedVisibility(text != null, modifier, enter = fadeIn(), exit = fadeOut()) {
        Text(
            text.orEmpty(),
            Modifier
                .padding(horizontal = 16.dp, vertical = 12.dp)
                .fillMaxWidth()
                .background(p.accent, RoundedCornerShape(14.dp))
                .padding(horizontal = 18.dp, vertical = 14.dp)
                .semantics { liveRegion = LiveRegionMode.Polite },
            color = p.onAccent, fontSize = 14.sp,
        )
    }
}

private const val NOTICE_MS = 3_000L

/** "La alarma sonará en …": días, horas y minutos que faltan; los minutos se redondean hacia arriba (30 s → 1 minuto). */
internal fun ringsIn(res: Resources, left: Duration): String = res.getString(R.string.rings_in, durationText(res, left))

/**
 * Título grande del diseño Amplio. Desde 24 horas solo cuenta días de calendario ("Alarma en 3 días"),
 * como el reloj del teléfono; antes, horas y minutos.
 */
internal fun heroIn(res: Resources, left: Duration, calendarDays: Long): String {
    val text = if (left >= Duration.ofDays(1)) res.getQuantityString(R.plurals.days_count, calendarDays.toInt(), calendarDays.toInt())
    else durationText(res, left)
    return res.getString(R.string.hero_in, text)
}

private fun durationText(res: Resources, left: Duration): String {
    val total = ((left.seconds + 59) / 60).coerceAtLeast(1)
    val parts = listOf(
        R.plurals.days_count to total / 1440,
        R.plurals.hours_count to total % 1440 / 60,
        R.plurals.minutes_count to total % 60,
    ).filter { it.second > 0 }.map { (id, n) -> res.getQuantityString(id, n.toInt(), n.toInt()) }
    return if (parts.size == 1) parts[0] else res.getString(R.string.and_join, parts.dropLast(1).joinToString(", "), parts.last())
}
