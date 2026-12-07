package com.app.alarmsets.ui.editor

import android.text.format.DateFormat
import com.app.alarmsets.ui.theme.pressScale
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.app.alarmsets.R
import com.app.alarmsets.engine.model.Alarm
import com.app.alarmsets.engine.model.Group
import com.app.alarmsets.engine.nextTrigger
import com.app.alarmsets.ui.common.NameInput
import com.app.alarmsets.ui.common.WheelTimePicker
import com.app.alarmsets.ui.common.dayLetters
import com.app.alarmsets.ui.common.dayNames
import com.app.alarmsets.ui.common.is24Hour
import com.app.alarmsets.ui.common.rememberTonePicker
import com.app.alarmsets.ui.common.toneName
import com.app.alarmsets.ui.theme.LocalPalette
import java.time.ZoneId
import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter

/**
 * Editor de una alarma en el diseño Amplio (pestaña Agregar y hoja de Inicio): rueda grande de la hora arriba,
 * abajo una tarjeta con la fecha, los días, el nombre y las opciones con su valor en salvia, y "Cancelar | Guardar".
 */
@Composable
internal fun WideAlarmEditor(
    vm: AlarmEditorViewModel, alarm: Alarm, groups: List<Group>, save: () -> Unit, onCancel: () -> Unit, onDelete: (() -> Unit)?,
) {
    val p = LocalPalette.current
    var dialog by remember { mutableStateOf<String?>(null) }
    val pickTone = rememberTonePicker { uri -> vm.edit { it.copy(ringtone = uri) } }

    WheelTimePicker(alarm.hour, alarm.minute, is24Hour(), { h, m -> vm.edit { it.copy(hour = h, minute = m) } }, Modifier.padding(vertical = 8.dp))
    Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(28.dp)).background(p.card).padding(horizontal = 20.dp, vertical = 18.dp)) {
        nextDate(alarm)?.let { Text(it, color = p.sub, fontSize = 14.sp) }
        DayToggles(alarm.days) { days -> vm.edit { it.copy(days = days) } }
        NameInput(
            alarm.label, { v -> vm.edit { it.copy(label = v) } }, stringResource(R.string.alarm_name), ALARM_NAME_MAX,
            Modifier.padding(top = 8.dp, bottom = 8.dp), underlined = true,
        )
        Option(stringResource(R.string.tone_label), toneName(alarm.ringtone)) { pickTone(alarm.ringtone) }
        Row(
            Modifier.fillMaxWidth().pressScale().clip(RoundedCornerShape(14.dp)).toggleable(alarm.vibrate, role = Role.Switch) { v -> vm.edit { it.copy(vibrate = v) } }.heightIn(min = 64.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(stringResource(R.string.vibrate), Modifier.weight(1f), fontSize = 17.sp)
            Switch(checked = alarm.vibrate, onCheckedChange = null)
        }
        HorizontalDivider(color = p.divider)
        Option(stringResource(R.string.dismiss_with), gameSummary(alarm.dismissGameId, alarm.difficulty)) { dialog = "game" }
        Option(stringResource(R.string.snooze_minutes), pluralStringResource(R.plurals.snooze_summary, alarm.snoozeMax, alarm.snoozeMinutes, alarm.snoozeMax)) { dialog = "snooze" }
        // El grupo solo se muestra si la alarma ya está en uno; el fondo va siempre hasta abajo.
        groups.firstOrNull { it.id == alarm.groupId }?.let { group -> Option(stringResource(R.string.group), group.name) { dialog = "group" } }
        Option(stringResource(R.string.ring_background), backgroundName(alarm.background), last = true) { dialog = "background" }
    }
    if (onDelete != null) {
        TextButton(onClick = onDelete, Modifier.fillMaxWidth().padding(top = 8.dp)) {
            Text(stringResource(R.string.delete_alarm), color = MaterialTheme.colorScheme.error)
        }
    }
    ActionPill(onCancel, save)
    AlarmDialogs(vm, alarm, groups, dialog) { dialog = null }
}

/** "lun, 7 dic": el día en que sonará la próxima vez. */
@Composable
private fun nextDate(alarm: Alarm): String? {
    val at = nextTrigger(alarm.copy(enabled = true, skipUntil = 0L), ZonedDateTime.now()) ?: return null
    val locale = LocalConfiguration.current.locales[0]
    return DateTimeFormatter.ofPattern(DateFormat.getBestDateTimePattern(locale, "EEEdMMM"), locale).format(at.atZone(ZoneId.systemDefault()))
}

/** Los días como letras; los elegidos en salvia dentro de un círculo. */
@Composable
private fun DayToggles(days: Int, onChange: (Int) -> Unit) {
    val p = LocalPalette.current
    Row(Modifier.fillMaxWidth().padding(top = 10.dp)) {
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
                    Modifier.size(34.dp).border(1.5.dp, if (on) p.accent else p.card, CircleShape),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        stringResource(dayLetters[i]), color = if (on) p.accent else p.sub, fontSize = 15.sp,
                        fontWeight = if (on) FontWeight.SemiBold else FontWeight.Normal,
                    )
                }
            }
        }
    }
}

/** Una opción: nombre arriba y su valor abajo en salvia. */
@Composable
private fun Option(label: String, value: String, last: Boolean = false, onClick: () -> Unit) {
    val p = LocalPalette.current
    Column(Modifier.fillMaxWidth().pressScale().clip(RoundedCornerShape(14.dp)).clickable(onClick = onClick)) {
        Column(Modifier.heightIn(min = 64.dp).padding(vertical = 10.dp), verticalArrangement = Arrangement.Center) {
            Text(label, fontSize = 17.sp)
            Text(value, Modifier.padding(top = 2.dp), color = p.accent, fontSize = 14.sp, maxLines = 1)
        }
    }
    // Fuera del recorte redondo: dentro, las esquinas le cortaban las puntas a la línea.
    if (!last) HorizontalDivider(color = p.divider)
}

/** "Cancelar | Guardar" en una píldora, como la barra de abajo. */
@Composable
private fun ActionPill(onCancel: () -> Unit, onSave: () -> Unit) {
    val p = LocalPalette.current
    Box(Modifier.fillMaxWidth().padding(top = 16.dp), contentAlignment = Alignment.Center) {
        Row(Modifier.clip(CircleShape).background(p.raised).padding(horizontal = 6.dp), verticalAlignment = Alignment.CenterVertically) {
            PillButton(stringResource(R.string.cancel), onCancel)
            Spacer(Modifier.width(1.dp).height(22.dp).background(p.outline))
            PillButton(stringResource(R.string.save), onSave)
        }
    }
}

@Composable
private fun PillButton(text: String, onClick: () -> Unit) {
    Text(
        text,
        Modifier.pressScale().clip(CircleShape).clickable(role = Role.Button, onClick = onClick).heightIn(min = 52.dp).padding(horizontal = 26.dp, vertical = 15.dp),
        fontSize = 17.sp, fontWeight = FontWeight.SemiBold,
    )
}
