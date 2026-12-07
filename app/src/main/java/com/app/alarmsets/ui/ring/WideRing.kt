package com.app.alarmsets.ui.ring

import com.app.alarmsets.ui.theme.RingOnButton
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.material3.MaterialTheme
import android.text.format.DateFormat
import com.app.alarmsets.ui.theme.pressScale
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.app.alarmsets.R
import com.app.alarmsets.engine.MAX_SNOOZE_MINUTES
import com.app.alarmsets.engine.model.Alarm
import com.app.alarmsets.engine.model.RingSession
import com.app.alarmsets.ui.common.is24Hour
import com.app.alarmsets.ui.common.timeParts
import com.app.alarmsets.ui.theme.LocalPalette
import com.app.alarmsets.ui.theme.RingBackdrop
import com.app.alarmsets.ui.theme.RingText
import com.app.alarmsets.ui.theme.ringBackdrop
import kotlinx.coroutines.delay
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter

private const val SNOOZE_STEP = 5

/**
 * Pantalla que suena del diseño Amplio: el fondo elegido para la alarma a pantalla completa, arriba un recuadro con la hora,
 * la fecha y el nombre; abajo el juego sobre un velo y "− Posponer 5 min +".
 * Los botones y el juego toman el color del fondo en lugar del salvia.
 */
@Composable
internal fun WideRinging(session: RingSession, alarm: Alarm, title: String, vm: RingViewModel) {
    val backdrop = ringBackdrop(alarm.background)
    MaterialTheme(colorScheme = MaterialTheme.colorScheme.copy(primary = backdrop.button, onPrimary = RingOnButton)) {
        CompositionLocalProvider(LocalPalette provides LocalPalette.current.copy(accent = backdrop.button, onAccent = RingOnButton)) {
            WideRingingContent(session, alarm, title, vm, backdrop)
        }
    }
}

@Composable
private fun WideRingingContent(session: RingSession, alarm: Alarm, title: String, vm: RingViewModel, backdrop: RingBackdrop) {
    Box(Modifier.fillMaxSize()) {
        Backdrop(backdrop, Modifier.fillMaxSize())
        Column(Modifier.fillMaxSize().systemBarsPadding().padding(20.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            ClockBox(title, Modifier.padding(top = 36.dp))
            Spacer(Modifier.weight(1f).heightIn(min = 16.dp))
            Column(
                Modifier.fillMaxWidth().clip(RoundedCornerShape(28.dp)).background(Color.Black.copy(alpha = 0.32f)).padding(16.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) { DismissGame(session, alarm, vm) }
            if (session.snoozeCount < alarm.snoozeMax) SnoozePicker(alarm, vm, Modifier.padding(top = 20.dp))
        }
    }
}

/** La hora actual, la fecha y el nombre de la alarma en un recuadro de borde fino. */
@Composable
private fun ClockBox(title: String, modifier: Modifier) {
    val clock by produceState(LocalDateTime.now()) {
        while (true) {
            delay(60_000 - System.currentTimeMillis() % 60_000) // justo al cambiar el minuto
            value = LocalDateTime.now()
        }
    }
    val locale = LocalConfiguration.current.locales[0]
    val (time, amPm) = timeParts(clock.hour, clock.minute, is24Hour())
    val shape = RoundedCornerShape(18.dp)
    Column(
        modifier.border(1.dp, RingText.copy(alpha = 0.55f), shape).background(Color.Black.copy(alpha = 0.15f), shape).padding(horizontal = 28.dp, vertical = 14.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(
            buildAnnotatedString {
                append(time)
                if (amPm != null) withStyle(SpanStyle(fontSize = 20.sp)) { append(" $amPm") }
            },
            color = RingText, fontSize = 64.sp, lineHeight = 68.sp,
        )
        val date = DateTimeFormatter.ofPattern(DateFormat.getBestDateTimePattern(locale, "EEEdMMMM"), locale).format(clock)
        Text(date, color = RingText.copy(alpha = 0.85f), fontSize = 14.sp)
        if (title.isNotEmpty()) Text(title, Modifier.padding(top = 6.dp), color = RingText, fontSize = 14.sp)
    }
}

/** "− Posponer 5 min +": − y + cambian los minutos de 5 en 5 (5 a 60) y la píldora pospone. */
@Composable
private fun SnoozePicker(alarm: Alarm, vm: RingViewModel, modifier: Modifier) {
    var minutes by remember(alarm.id) { mutableIntStateOf(alarm.snoozeMinutes) }
    // Al tocarla se pone en salvia un momento, para que se vea que sí se pospuso, y luego se pospone.
    // Con clave: si al posponer entra otra alarma de la cola, su botón empieza limpio y no pegado.
    var snoozing by remember(alarm.id) { mutableStateOf(false) }
    LaunchedEffect(snoozing) {
        if (snoozing) {
            delay(SNOOZE_FLASH_MS)
            vm.snooze(alarm.id, minutes)
        }
    }
    val p = LocalPalette.current
    // Vidrio oscuro, como la tarjeta del deslizador: el blanco translúcido no se leía sobre fondos claros.
    val glass = Color.Black.copy(alpha = 0.32f)
    Row(modifier, horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
        RoundButton("−", stringResource(R.string.snooze_less), glass, enabled = minutes > SNOOZE_STEP) {
            minutes = (minutes - SNOOZE_STEP).coerceAtLeast(SNOOZE_STEP)
        }
        Text(
            stringResource(R.string.snooze_pick, minutes),
            Modifier
                .pressScale()
                .clip(CircleShape)
                .background(if (snoozing) p.accent else glass)
                .clickable(role = Role.Button, enabled = !snoozing) { snoozing = true }
                .heightIn(min = 48.dp)
                .padding(horizontal = 22.dp, vertical = 14.dp),
            color = if (snoozing) p.onAccent else RingText, fontSize = 15.sp,
        )
        RoundButton("+", stringResource(R.string.snooze_more), glass, enabled = minutes < MAX_SNOOZE_MINUTES) {
            minutes = (minutes + SNOOZE_STEP).coerceAtMost(MAX_SNOOZE_MINUTES)
        }
    }
}

@Composable
private fun RoundButton(symbol: String, label: String, background: Color, enabled: Boolean, onClick: () -> Unit) {
    Box(
        Modifier
            .size(48.dp)
            .pressScale()
            .clip(CircleShape)
            .background(background)
            .clickable(role = Role.Button, enabled = enabled, onClick = onClick)
            .semantics { contentDescription = label },
        contentAlignment = Alignment.Center,
    ) { Text(symbol, color = RingText.copy(alpha = if (enabled) 1f else 0.4f), fontSize = 22.sp) }
}

/** Arriba oscuro y dos manchas de color difuminadas abajo, como luz detrás de un vidrio. */
@Composable
fun Backdrop(b: RingBackdrop, modifier: Modifier) {
    Canvas(modifier) {
        drawRect(b.top)
        val reach = size.maxDimension * 0.75f
        drawRect(Brush.radialGradient(listOf(b.left, b.left.copy(alpha = 0f)), Offset(size.width * 0.05f, size.height * 0.92f), reach))
        drawRect(Brush.radialGradient(listOf(b.right, b.right.copy(alpha = 0f)), Offset(size.width * 0.95f, size.height * 0.78f), reach * 0.85f))
        // Velo arriba para que la hora se lea sobre cualquier fondo.
        drawRect(Brush.verticalGradient(0f to b.top, 0.3f to b.top.copy(alpha = 0.7f), 0.6f to b.top.copy(alpha = 0f)))
    }
}
