package com.app.alarmsets.ui.common

import android.text.format.DateFormat
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import com.app.alarmsets.R
import com.app.alarmsets.engine.model.Days
import com.app.alarmsets.engine.model.GameIds

@Composable
fun is24Hour() = DateFormat.is24HourFormat(LocalContext.current)

fun formatTime(hour: Int, minute: Int, is24: Boolean): String =
    if (is24) "%02d:%02d".format(hour, minute)
    else "%d:%02d %s".format(if (hour % 12 == 0) 12 else hour % 12, minute, if (hour < 12) "a. m." else "p. m.")

private val dayLetters = listOf(R.string.day_mon, R.string.day_tue, R.string.day_wed, R.string.day_thu, R.string.day_fri, R.string.day_sat, R.string.day_sun)
private val dayNames = listOf(R.string.day_mon_long, R.string.day_tue_long, R.string.day_wed_long, R.string.day_thu_long, R.string.day_fri_long, R.string.day_sat_long, R.string.day_sun_long)

@Composable
fun daysSummary(days: Int): String = when (days) {
    0 -> stringResource(R.string.days_once)
    0b1111111 -> stringResource(R.string.days_every)
    Days.WEEKDAYS -> stringResource(R.string.days_weekdays)
    0b1100000 -> stringResource(R.string.days_weekend)
    else -> (0..6).filter { days and (1 shl it) != 0 }.map { stringResource(dayNames[it]) }.joinToString(", ")
}

/** Siete chips (L M X J V S D). Ninguno marcado = suena una sola vez. */
@Composable
fun DayChips(days: Int, onChange: (Int) -> Unit) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        for (i in 0..6) {
            val name = stringResource(dayNames[i])
            FilterChip(
                selected = days and (1 shl i) != 0,
                onClick = { onChange(days xor (1 shl i)) },
                label = { Text(stringResource(dayLetters[i])) },
                modifier = Modifier.semantics { contentDescription = name },
            )
        }
    }
}

@Composable
fun gameName(id: String): String = when (id) {
    GameIds.DESIGN_DEFAULT -> stringResource(R.string.game_design)
    GameIds.HOLD -> stringResource(R.string.game_hold)
    else -> id
}

/** Botón con la hora que abre el selector de hora de Material 3. [minuteOfDay] = hora × 60 + minuto. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TimeField(label: String, minuteOfDay: Int, onChange: (Int) -> Unit, modifier: Modifier = Modifier) {
    var open by remember { mutableStateOf(false) }
    val is24 = is24Hour()
    OutlinedButton(onClick = { open = true }, modifier) {
        Text("$label: ${formatTime(minuteOfDay / 60, minuteOfDay % 60, is24)}")
    }
    if (open) {
        val state = rememberTimePickerState(minuteOfDay / 60, minuteOfDay % 60, is24)
        AlertDialog(
            onDismissRequest = { open = false },
            confirmButton = {
                TextButton(onClick = { onChange(state.hour * 60 + state.minute); open = false }) { Text(stringResource(R.string.ok)) }
            },
            dismissButton = { TextButton(onClick = { open = false }) { Text(stringResource(R.string.cancel)) } },
            text = { TimePicker(state) },
        )
    }
}
