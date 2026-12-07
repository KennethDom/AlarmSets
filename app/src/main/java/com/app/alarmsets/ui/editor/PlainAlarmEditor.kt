package com.app.alarmsets.ui.editor

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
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
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.app.alarmsets.R
import com.app.alarmsets.engine.model.Alarm
import com.app.alarmsets.engine.model.Group
import com.app.alarmsets.ui.common.LineIcons
import com.app.alarmsets.ui.common.NameInput
import com.app.alarmsets.ui.common.OptionWheels
import com.app.alarmsets.ui.common.WheelTimePicker
import com.app.alarmsets.ui.common.dayLetters
import com.app.alarmsets.ui.common.dayNames
import com.app.alarmsets.ui.common.daysSummary
import com.app.alarmsets.ui.common.is24Hour
import com.app.alarmsets.ui.common.rememberTonePicker
import com.app.alarmsets.ui.common.toneName
import com.app.alarmsets.ui.home.paletteSwitch
import com.app.alarmsets.ui.theme.LocalPalette
import com.app.alarmsets.ui.theme.pressScale

private val BLOCK = RoundedCornerShape(14.dp)

/**
 * Editor de una alarma en el diseño Liso: arriba cerrar y guardar en círculos ([title] en medio, solo en la hoja),
 * la rueda compacta, los días en círculos y las opciones en un bloque con líneas finas.
 */
@Composable
internal fun PlainAlarmEditor(
    vm: AlarmEditorViewModel, alarm: Alarm, groups: List<Group>, title: String?, save: () -> Unit, onCancel: () -> Unit, onDelete: (() -> Unit)?,
) {
    val p = LocalPalette.current
    var dialog by remember { mutableStateOf<String?>(null) }
    val pickTone = rememberTonePicker { uri -> vm.edit { it.copy(ringtone = uri) } }

    Row(Modifier.fillMaxWidth().padding(vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
        CircleAction(stringResource(R.string.cancel), p.raised, p.text, onCancel) { cross(it) }
        Text(title.orEmpty(), Modifier.weight(1f), fontSize = 17.sp, fontWeight = FontWeight.Medium, textAlign = TextAlign.Center)
        CircleAction(stringResource(R.string.save), p.accent, p.onAccent, save) { check(it) }
    }
    WheelTimePicker(alarm.hour, alarm.minute, is24Hour(), { h, m -> vm.edit { it.copy(hour = h, minute = m) } }, Modifier.padding(vertical = 8.dp), compact = true)

    PlainDaysBlock(alarm.days, { days -> vm.edit { it.copy(days = days) } }, Modifier.padding(top = 8.dp))

    PlainBlock(Modifier.padding(top = 16.dp)) {
        val nameFocus = remember { FocusRequester() }
        PlainLine(stringResource(R.string.alarm_name), onClick = { nameFocus.requestFocus() }) {
            NameInput(
                alarm.label, { v -> vm.edit { it.copy(label = v) } }, stringResource(R.string.no_name), ALARM_NAME_MAX,
                Modifier.width(170.dp), inline = true, focusRequester = nameFocus,
            )
        }
        PlainLine(stringResource(R.string.tone_label), toneName(alarm.ringtone), chevron = true, onClick = { pickTone(alarm.ringtone) })
        Row(
            Modifier.fillMaxWidth().heightIn(min = 52.dp).pressScale().clip(RoundedCornerShape(10.dp))
                .toggleable(alarm.vibrate, role = Role.Switch) { v -> vm.edit { it.copy(vibrate = v) } },
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(stringResource(R.string.vibrate), Modifier.weight(1f), fontSize = 16.sp)
            Switch(checked = alarm.vibrate, onCheckedChange = null, colors = paletteSwitch())
        }
        HorizontalDivider(color = p.divider)
        PlainLine(stringResource(R.string.dismiss_with), gameSummary(alarm.dismissGameId, alarm.difficulty), chevron = true, onClick = { dialog = "game" })
        val inGroup = groups.firstOrNull { it.id == alarm.groupId }
        // Posponer se despliega aquí mismo en ruedas, sin ventana aparte.
        var snoozeOpen by remember { mutableStateOf(false) }
        PlainLine(
            stringResource(R.string.snooze_minutes), pluralStringResource(R.plurals.snooze_summary, alarm.snoozeMax, alarm.snoozeMinutes, alarm.snoozeMax),
            accent = true, last = inGroup == null && !snoozeOpen, onClick = { snoozeOpen = !snoozeOpen },
        )
        if (snoozeOpen) {
            val timesText = snoozeTimes.map { pluralStringResource(R.plurals.snooze_times_n, it, it) }
            OptionWheels(
                listOf(
                    stringResource(R.string.snooze_for) to snoozeMinutes.map { "$it min" },
                    stringResource(R.string.snooze_times) to timesText,
                ),
                listOf(snoozeMinutes.indexOf(alarm.snoozeMinutes), snoozeTimes.indexOf(alarm.snoozeMax)),
                { c, i -> vm.edit { if (c == 0) it.copy(snoozeMinutes = snoozeMinutes[i]) else it.copy(snoozeMax = snoozeTimes[i]) } },
                Modifier.padding(vertical = 8.dp),
            )
            if (inGroup != null) HorizontalDivider(color = p.divider)
        }
        // El grupo solo se muestra si la alarma ya está en uno, como en Amplio.
        inGroup?.let { PlainLine(stringResource(R.string.group), it.name, chevron = true, last = true, onClick = { dialog = "group" }) }
    }
    if (onDelete != null) {
        TextButton(onClick = onDelete, Modifier.pressScale().fillMaxWidth().padding(top = 8.dp)) {
            Text(stringResource(R.string.delete_alarm), color = MaterialTheme.colorScheme.error)
        }
    }
    AlarmDialogs(vm, alarm, groups, dialog) { dialog = null }
}

/** Bloque de opciones con esquinas redondeadas sobre el fondo. */
@Composable
internal fun PlainBlock(modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) {
    Column(modifier.fillMaxWidth().clip(BLOCK).background(LocalPalette.current.card).padding(horizontal = 16.dp), content = content)
}

/** Una opción: nombre a la izquierda y su valor a la derecha (en salvia si [accent]) o [trailing]. */
@Composable
internal fun PlainLine(
    label: String, value: String? = null, chevron: Boolean = false, accent: Boolean = false, last: Boolean = false,
    onClick: () -> Unit, trailing: (@Composable () -> Unit)? = null,
) {
    val p = LocalPalette.current
    Row(
        Modifier.fillMaxWidth().heightIn(min = 52.dp).pressScale().clip(RoundedCornerShape(10.dp)).clickable(onClick = onClick),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(label, Modifier.padding(end = 12.dp), fontSize = 16.sp)
        Spacer(Modifier.weight(1f))
        if (value != null) Text(value, color = if (accent) p.accent else p.sub, fontSize = 15.sp, maxLines = 1)
        trailing?.invoke()
        if (chevron) Icon(LineIcons.Chevron, null, Modifier.padding(start = 4.dp).size(16.dp), tint = p.sub)
    }
    if (!last) HorizontalDivider(color = p.divider)
}

/** Bloque de días: arriba el resumen y abajo los círculos. */
@Composable
internal fun PlainDaysBlock(days: Int, onChange: (Int) -> Unit, modifier: Modifier = Modifier) {
    val p = LocalPalette.current
    PlainBlock(modifier) {
        Row(Modifier.fillMaxWidth().heightIn(min = 48.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(stringResource(R.string.days), Modifier.weight(1f), fontSize = 16.sp)
            Text(daysSummary(days), color = p.sub, fontSize = 15.sp, maxLines = 1)
        }
        HorizontalDivider(color = p.divider)
        DayDots(days, onChange)
    }
}

/** Los días en círculos rellenos: los elegidos en salvia. */
@Composable
private fun DayDots(days: Int, onChange: (Int) -> Unit) {
    val p = LocalPalette.current
    Row(Modifier.fillMaxWidth().padding(vertical = 12.dp), horizontalArrangement = Arrangement.SpaceBetween) {
        for (i in 0..6) {
            val on = days and (1 shl i) != 0
            val name = stringResource(dayNames[i])
            Box(
                Modifier
                    .size(40.dp)
                    .pressScale()
                    .clip(CircleShape)
                    .background(if (on) p.accent else p.raised)
                    .toggleable(on, role = Role.Checkbox) { onChange(days xor (1 shl i)) }
                    .semantics { contentDescription = name },
                contentAlignment = Alignment.Center,
            ) {
                Text(stringResource(dayLetters[i]), color = if (on) p.onAccent else p.text, fontSize = 14.sp, fontWeight = FontWeight.Medium)
            }
        }
    }
}

/** Botón redondo con un ícono dibujado (cerrar o guardar). */
@Composable
private fun CircleAction(label: String, background: Color, tint: Color, onClick: () -> Unit, icon: DrawScope.(Color) -> Unit) {
    Box(
        Modifier
            .size(48.dp)
            .pressScale()
            .clip(CircleShape)
            .background(background)
            .clickable(role = Role.Button, onClick = onClick)
            .semantics { contentDescription = label },
        contentAlignment = Alignment.Center,
    ) { Canvas(Modifier.size(18.dp)) { icon(tint) } }
}

private fun DrawScope.cross(color: Color) {
    val w = 2.2.dp.toPx()
    drawLine(color, Offset.Zero, Offset(size.width, size.height), w, StrokeCap.Round)
    drawLine(color, Offset(size.width, 0f), Offset(0f, size.height), w, StrokeCap.Round)
}

private fun DrawScope.check(color: Color) {
    val w = 2.4.dp.toPx()
    drawLine(color, Offset(0f, size.height * 0.55f), Offset(size.width * 0.38f, size.height * 0.9f), w, StrokeCap.Round)
    drawLine(color, Offset(size.width * 0.38f, size.height * 0.9f), Offset(size.width, size.height * 0.1f), w, StrokeCap.Round)
}
