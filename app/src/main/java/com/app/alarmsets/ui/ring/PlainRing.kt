package com.app.alarmsets.ui.ring

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.app.alarmsets.R
import com.app.alarmsets.engine.model.Alarm
import com.app.alarmsets.engine.model.RingSession
import com.app.alarmsets.ui.common.LineIcons
import com.app.alarmsets.ui.common.is24Hour
import com.app.alarmsets.ui.common.timeParts
import com.app.alarmsets.ui.theme.LocalPalette
import com.app.alarmsets.ui.theme.pressScale
import kotlinx.coroutines.delay
import java.time.LocalTime

/**
 * Pantalla que suena del diseño Liso: sobre el fondo, el nombre con una campana y la hora muy grande;
 * abajo una píldora ancha para posponer y debajo el juego para apagar.
 */
@Composable
internal fun PlainRinging(session: RingSession, alarm: Alarm, title: String, vm: RingViewModel) {
    val p = LocalPalette.current
    Column(Modifier.fillMaxSize().systemBarsPadding().padding(16.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Spacer(Modifier.weight(1f))
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Icon(LineIcons.Bell, null, Modifier.size(24.dp), tint = p.sub)
            if (title.isNotEmpty()) Text(title, color = p.sub, fontSize = 22.sp)
        }
        // La hora actual, no la de la alarma: al posponer o tras esperar en cola ya no son la misma.
        val clock by produceState(LocalTime.now()) {
            while (true) {
                delay(60_000 - System.currentTimeMillis() % 60_000)
                value = LocalTime.now()
            }
        }
        val (time, amPm) = timeParts(clock.hour, clock.minute, is24Hour())
        Text(
            buildAnnotatedString {
                append(time)
                if (amPm != null) withStyle(SpanStyle(fontSize = 28.sp)) { append(" $amPm") }
            },
            fontSize = 104.sp, lineHeight = 110.sp, fontWeight = FontWeight.Medium, letterSpacing = (-2).sp,
        )
        Spacer(Modifier.weight(1.3f))
        if (session.snoozeCount < alarm.snoozeMax) SnoozePill(alarm, vm)
        Column(Modifier.fillMaxWidth().padding(top = 14.dp, bottom = 8.dp)) { DismissGame(session, alarm, vm) }
    }
}

/** Píldora ancha en salvia; al tocarla pospone los minutos de la alarma. */
@Composable
private fun SnoozePill(alarm: Alarm, vm: RingViewModel) {
    val p = LocalPalette.current
    // Con clave: si al posponer entra otra alarma de la cola, su botón empieza limpio y no pegado.
    var snoozing by remember(alarm.id) { mutableStateOf(false) }
    LaunchedEffect(snoozing) {
        if (snoozing) {
            delay(SNOOZE_FLASH_MS)
            vm.snooze(alarm.id)
        }
    }
    Text(
        stringResource(R.string.snooze_pick, alarm.snoozeMinutes),
        Modifier
            .fillMaxWidth()
            .pressScale()
            .clip(CircleShape)
            .background(p.accent)
            .clickable(role = Role.Button, enabled = !snoozing) { snoozing = true }
            .heightIn(min = 72.dp)
            .padding(vertical = 22.dp),
        color = p.onAccent, fontSize = 22.sp, fontWeight = FontWeight.Medium, textAlign = TextAlign.Center,
    )
}
