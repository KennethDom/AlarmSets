package com.app.alarmsets.ui.common

import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import android.icu.text.DateFormatSymbols
import com.app.alarmsets.ui.theme.pressScale
import android.text.format.DateFormat
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.TimePickerDefaults
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.app.alarmsets.R
import com.app.alarmsets.engine.model.Days
import com.app.alarmsets.engine.model.Difficulty
import com.app.alarmsets.engine.model.GameIds
import com.app.alarmsets.ui.theme.LocalPalette
import java.util.Locale

@Composable
fun is24Hour() = DateFormat.is24HourFormat(LocalContext.current)

/** "6:30" y "a. m." por separado (null en formato de 24 h), en el idioma de la app. */
fun timeParts(hour: Int, minute: Int, is24: Boolean): Pair<String, String?> =
    if (is24) "%02d:%02d".format(hour, minute) to null
    else "%d:%02d".format(if (hour % 12 == 0) 12 else hour % 12, minute) to
        DateFormatSymbols.getInstance(Locale.getDefault()).amPmStrings[if (hour < 12) 0 else 1]

fun formatTime(hour: Int, minute: Int, is24: Boolean): String =
    timeParts(hour, minute, is24).let { (t, ap) -> if (ap == null) t else "$t $ap" }

internal val dayLetters = listOf(R.string.day_mon, R.string.day_tue, R.string.day_wed, R.string.day_thu, R.string.day_fri, R.string.day_sat, R.string.day_sun)
internal val dayNames = listOf(R.string.day_mon_long, R.string.day_tue_long, R.string.day_wed_long, R.string.day_thu_long, R.string.day_fri_long, R.string.day_sat_long, R.string.day_sun_long)

@Composable
fun daysSummary(days: Int): String = when (days) {
    0 -> stringResource(R.string.days_once)
    0b1111111 -> stringResource(R.string.days_every)
    Days.WEEKDAYS -> stringResource(R.string.days_weekdays)
    0b1100000 -> stringResource(R.string.days_weekend)
    else -> dayRun(days)?.let { run ->
        val locale = LocalConfiguration.current.locales[0]
        val last = stringResource(dayNames[run.last])
        // Como "Lun - vie": el segundo día va en minúscula, salvo en inglés y alemán, que lo escriben con mayúscula.
        "${stringResource(dayNames[run.first])} - ${if (locale.language in CAPITALIZED_DAYS) last else last.lowercase(locale)}"
    } ?: (0..6).filter { days and (1 shl it) != 0 }.map { stringResource(dayNames[it]) }.joinToString(", ")
}

private val CAPITALIZED_DAYS = setOf("en", "de")

/** Días seguidos de lunes a domingo (3 o más, sin huecos) como rango de índices; si no, null. */
internal fun dayRun(days: Int): IntRange? {
    val on = (0..6).filter { days and (1 shl it) != 0 }
    return if (on.size >= 3 && on.last() - on.first() == on.size - 1) on.first()..on.last() else null
}

/** Siete círculos (L M M J V S D). Ninguno marcado = suena una sola vez. */
@Composable
fun DayCircles(days: Int, onChange: (Int) -> Unit) {
    val p = LocalPalette.current
    Row(Modifier.fillMaxWidth()) {
        for (i in 0..6) {
            val on = days and (1 shl i) != 0
            val name = stringResource(dayNames[i])
            Box(
                Modifier
                    .weight(1f)
                    .heightIn(min = 48.dp)
                    .pressScale()
                    .clip(CircleShape)
                    .toggleable(on, role = Role.Checkbox) { onChange(days xor (1 shl i)) }
                    .semantics { contentDescription = name },
                contentAlignment = Alignment.Center,
            ) {
                Box(
                    Modifier
                        .size(36.dp)
                        .clip(CircleShape)
                        .background(if (on) p.accent else p.bg)
                        .border(1.dp, if (on) p.accent else p.divider, CircleShape),
                    contentAlignment = Alignment.Center,
                ) { Text(stringResource(dayLetters[i]), color = if (on) p.onAccent else p.text, fontSize = 13.sp) }
            }
        }
    }
}

@Composable
fun gameName(id: String): String = stringResource(
    when (id) {
        GameIds.HOLD -> R.string.game_hold
        GameIds.MATH -> R.string.game_math
        GameIds.TICTACTOE -> R.string.game_tictactoe
        GameIds.BALLOONS -> R.string.game_balloons
        else -> R.string.game_slide // design_default y los gestos
    }
)

@Composable
fun difficultyName(d: Difficulty) = stringResource(
    when (d) {
        Difficulty.EASY -> R.string.difficulty_easy
        Difficulty.NORMAL -> R.string.difficulty_normal
        Difficulty.HARD -> R.string.difficulty_hard
    }
)

@Composable
fun ScreenTitle(text: String, onBack: (() -> Unit)? = null) {
    Row(Modifier.fillMaxWidth().padding(top = 4.dp, bottom = 14.dp), verticalAlignment = Alignment.CenterVertically) {
        if (onBack != null) {
            IconButton(onClick = onBack, Modifier.padding(end = 4.dp)) { Icon(LineIcons.Back, stringResource(R.string.back)) }
        }
        Text(text, style = MaterialTheme.typography.titleLarge)
    }
}

@Composable
fun SectionLabel(text: String, top: Boolean = false) {
    Text(
        text, Modifier.padding(top = if (top) 0.dp else 14.dp, bottom = 6.dp),
        color = LocalPalette.current.sub, style = MaterialTheme.typography.bodySmall,
    )
}

/** Fila de "Opciones": nombre, valor a la derecha y flecha. */
@Composable
fun OptionRow(label: String, value: String, onClick: () -> Unit, leading: (@Composable () -> Unit)? = null) {
    val p = LocalPalette.current
    Column {
        Row(
            Modifier.fillMaxWidth().heightIn(min = 48.dp).pressScale().clip(RoundedCornerShape(12.dp)).clickable(onClick = onClick).padding(vertical = 11.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (leading != null) {
                leading()
                Spacer(Modifier.width(10.dp))
            }
            Text(label, style = MaterialTheme.typography.bodyMedium)
            Spacer(Modifier.weight(1f))
            Text(value, Modifier.padding(start = 12.dp), color = p.sub, fontSize = 13.sp, textAlign = TextAlign.End)
            Icon(LineIcons.Chevron, null, Modifier.size(16.dp), tint = p.muted)
        }
        HorizontalDivider(color = p.divider)
    }
}

@Composable
fun SwitchRow(label: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Column {
        Row(
            Modifier.fillMaxWidth().heightIn(min = 48.dp).pressScale().clip(RoundedCornerShape(12.dp)).toggleable(checked, role = Role.Switch, onValueChange = onChange),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(label, Modifier.weight(1f), style = MaterialTheme.typography.bodyMedium)
            Switch(checked = checked, onCheckedChange = null)
        }
        HorizontalDivider(color = LocalPalette.current.divider)
    }
}

/** Selector de varias opciones en una barra (Una alarma | Grupo, Sistema | Claro | Oscuro…). */
@Composable
fun Segmented(options: List<String>, selected: Int, onSelect: (Int) -> Unit, modifier: Modifier = Modifier) {
    val p = LocalPalette.current
    Row(modifier.fillMaxWidth().background(p.raised, RoundedCornerShape(12.dp)).padding(3.dp)) {
        options.forEachIndexed { i, text ->
            val on = i == selected
            Box(
                Modifier
                    .weight(1f)
                    .heightIn(min = 40.dp)
                    .pressScale()
                    .clip(RoundedCornerShape(9.dp))
                    .background(if (on) p.accent else p.raised)
                    .selectable(on, role = Role.Tab) { onSelect(i) },
                contentAlignment = Alignment.Center,
            ) { Text(text, color = if (on) p.onAccent else p.sub, fontSize = 13.sp, textAlign = TextAlign.Center) }
        }
    }
}

/** Caja gris con un texto pequeño arriba (Desde, Hasta, Cada…). */
@Composable
fun FieldBox(caption: String?, value: String, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val p = LocalPalette.current
    Column(
        modifier
            .pressScale()
            .clip(RoundedCornerShape(12.dp))
            .background(p.raised)
            .clickable(onClick = onClick)
            .heightIn(min = 48.dp)
            .padding(8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        if (caption != null) Text(caption, color = p.muted, fontSize = 11.sp)
        Text(value, fontSize = 14.sp, textAlign = TextAlign.Center)
    }
}

@Composable
fun PrimaryButton(text: String, onClick: () -> Unit, modifier: Modifier = Modifier, enabled: Boolean = true) {
    val p = LocalPalette.current
    Box(
        modifier
            .fillMaxWidth()
            .pressScale()
            .clip(RoundedCornerShape(14.dp))
            .background(if (enabled) p.accent else p.raised)
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick)
            .heightIn(min = 48.dp)
            .padding(13.dp),
        contentAlignment = Alignment.Center,
    ) { Text(text, color = if (enabled) p.onAccent else p.muted, style = MaterialTheme.typography.titleMedium, fontSize = 15.sp) }
}

/**
 * Botón chico con fondo (Descartar, Agregar alarma, Borrar grupo): se ve sobre cualquier tarjeta
 * y, al tocarlo, se encoge y se tiñe, porque en la app no hay ondas de Material.
 */
@Composable
fun SmallPill(text: String, color: Color, onClick: () -> Unit, modifier: Modifier = Modifier, container: Color = LocalPalette.current.raised) {
    Text(
        text,
        modifier
            .pressScale()
            .clip(RoundedCornerShape(50))
            .background(container)
            .clickable(role = Role.Button, onClick = onClick)
            .heightIn(min = 36.dp)
            .padding(horizontal = 14.dp, vertical = 8.dp),
        color = color, fontSize = 14.sp,
    )
}

/** Lista de opciones con círculos de selección; elegir una cierra el diálogo. */
@Composable
fun ChoiceDialog(title: String, options: List<String>, selected: Int, onPick: (Int) -> Unit, onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title, style = MaterialTheme.typography.titleMedium) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState())) {
                options.forEachIndexed { i, text ->
                    Row(
                        Modifier.fillMaxWidth().heightIn(min = 48.dp).pressScale().clip(RoundedCornerShape(12.dp)).selectable(i == selected, role = Role.RadioButton) { onPick(i) },
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        RadioButton(selected = i == selected, onClick = null)
                        Spacer(Modifier.width(12.dp))
                        Text(text, style = MaterialTheme.typography.bodyLarge)
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) } },
    )
}

/** Reloj de Material 3 en un diálogo. [minuteOfDay] = hora × 60 + minuto. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TimePickerDialog(minuteOfDay: Int, onPick: (Int) -> Unit, onDismiss: () -> Unit) {
    val state = rememberTimePickerState(minuteOfDay / 60, minuteOfDay % 60, is24Hour())
    val p = LocalPalette.current
    // a. m./p. m. elegido en salvia: con el color de relieve del tema no se distinguía del otro
    val colors = TimePickerDefaults.colors(
        periodSelectorSelectedContainerColor = p.accent,
        periodSelectorSelectedContentColor = p.onAccent,
        periodSelectorUnselectedContentColor = p.sub,
        periodSelectorBorderColor = p.outline,
        // La hora o los minutos que se están eligiendo, también en salvia
        timeSelectorSelectedContainerColor = p.accent,
        timeSelectorSelectedContentColor = p.onAccent,
        timeSelectorUnselectedContainerColor = p.raised,
        timeSelectorUnselectedContentColor = p.text,
    )
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.pick_time), style = MaterialTheme.typography.bodySmall) },
        text = { TimePicker(state, colors = colors) },
        confirmButton = { TextButton(onClick = { onPick(state.hour * 60 + state.minute) }) { Text(stringResource(R.string.ok)) } },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) } },
    )
}
