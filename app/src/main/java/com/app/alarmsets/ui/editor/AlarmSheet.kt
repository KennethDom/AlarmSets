package com.app.alarmsets.ui.editor

import androidx.compose.runtime.setValue
import com.app.alarmsets.ui.theme.pressScale
import androidx.compose.runtime.getValue
import com.app.alarmsets.ui.common.NameInput
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.app.alarmsets.R
import com.app.alarmsets.ui.common.DayCircles
import com.app.alarmsets.ui.common.LineIcons
import com.app.alarmsets.ui.common.is24Hour
import com.app.alarmsets.ui.common.rememberTonePicker
import com.app.alarmsets.ui.common.timeParts
import com.app.alarmsets.ui.common.toneName
import com.app.alarmsets.ui.theme.LocalPalette
import com.app.alarmsets.ui.theme.LocalDesign
import com.app.alarmsets.designs.Design
import kotlinx.coroutines.launch

/**
 * Hoja de una alarma sin grupo, como en el reloj del teléfono: se abre con un toque desde Inicio.
 * Hora con Editar, días, las opciones juntas en un bloque, y Borrar o Guardar.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AlarmSheet(alarmId: Long, onClose: () -> Unit, vm: AlarmEditorViewModel = hiltViewModel(key = "sheet$alarmId")) {
    LaunchedEffect(alarmId) { vm.open(alarmId) }
    val draft by vm.draft.collectAsStateWithLifecycle()
    val groups by vm.groups.collectAsStateWithLifecycle()
    val p = LocalPalette.current
    val scope = rememberCoroutineScope()
    var dialog by remember { mutableStateOf<String?>(null) }
    val pickTone = rememberTonePicker { uri -> vm.edit { it.copy(ringtone = uri) } }
    val save = rememberSave(vm, groups) { onClose() }
    val wide = LocalDesign.current == Design.WIDE
    val plain = LocalDesign.current == Design.PLAIN

    ModalBottomSheet(onDismissRequest = onClose, sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true), containerColor = if (wide || plain) p.bg else p.card) {
        // Mientras carga, o si aún tiene la alarma anterior, no se muestra nada
        val alarm = draft?.takeIf { it.id == alarmId } ?: return@ModalBottomSheet
        if (plain) {
            Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(horizontal = 16.dp).padding(bottom = 16.dp)) {
                PlainAlarmEditor(
                    vm, alarm, groups, stringResource(R.string.edit_alarm), save, onCancel = onClose,
                    onDelete = { scope.launch { vm.delete(); onClose() } },
                )
            }
            return@ModalBottomSheet
        }
        if (wide) {
            Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(horizontal = 16.dp).padding(bottom = 16.dp)) {
                WideAlarmEditor(vm, alarm, groups, save, onCancel = onClose, onDelete = { scope.launch { vm.delete(); onClose() } })
            }
            return@ModalBottomSheet
        }
        Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(horizontal = 16.dp).padding(bottom = 16.dp)) {
            val (time, amPm) = timeParts(alarm.hour, alarm.minute, is24Hour())
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    buildAnnotatedString {
                        append(time)
                        if (amPm != null) withStyle(SpanStyle(fontSize = 18.sp, color = p.sub)) { append(" $amPm") }
                    },
                    Modifier.weight(1f).pressScale().clip(RoundedCornerShape(12.dp)).clickable(role = Role.Button) { dialog = "time" },
                    style = MaterialTheme.typography.displayMedium.copy(fontSize = 52.sp),
                )
                Pill(stringResource(R.string.edit), p.raised, p.text) { dialog = "time" }
            }
            Spacer(Modifier.height(10.dp))
            DayCircles(alarm.days) { days -> vm.edit { it.copy(days = days) } }
            Spacer(Modifier.height(14.dp))

            Column(Modifier.clip(RoundedCornerShape(16.dp)).background(p.raised)) {
                val nameFocus = remember { FocusRequester() }
                RowShell(LineIcons.Tag, stringResource(R.string.alarm_name), last = false, Modifier.clickable { nameFocus.requestFocus() }) {
                    NameInput(
                        alarm.label, { v -> vm.edit { it.copy(label = v) } }, stringResource(R.string.no_name), ALARM_NAME_MAX,
                        Modifier.padding(start = 12.dp).width(170.dp), inline = true, focusRequester = nameFocus,
                    )
                }
                SheetRow(LineIcons.Bell, stringResource(R.string.tone_label), toneName(alarm.ringtone)) { pickTone(alarm.ringtone) }
                SheetSwitchRow(LineIcons.Vibrate, stringResource(R.string.vibrate), alarm.vibrate) { v -> vm.edit { it.copy(vibrate = v) } }
                SheetRow(LineIcons.Gamepad, stringResource(R.string.dismiss_with), gameSummary(alarm.dismissGameId, alarm.difficulty)) { dialog = "game" }
                SheetRow(LineIcons.Moon, stringResource(R.string.snooze_minutes), pluralStringResource(R.plurals.snooze_summary, alarm.snoozeMax, alarm.snoozeMinutes, alarm.snoozeMax)) { dialog = "snooze" }
                SheetRow(LineIcons.Folder, stringResource(R.string.group), groups.firstOrNull { it.id == alarm.groupId }?.name ?: stringResource(R.string.no_group), last = true) { dialog = "group" }
            }

            Spacer(Modifier.height(18.dp))
            Row {
                Pill(stringResource(R.string.delete), p.raised, MaterialTheme.colorScheme.error) {
                    scope.launch {
                        vm.delete()
                        onClose()
                    }
                }
                Spacer(Modifier.weight(1f))
                Pill(stringResource(R.string.save), p.accent, p.onAccent, onClick = save)
            }
        }
        AlarmDialogs(vm, alarm, groups, dialog) { dialog = null }
    }
}

@Composable
private fun Pill(text: String, background: Color, color: Color, onClick: () -> Unit) {
    Text(
        text,
        Modifier
            .pressScale()
            .clip(RoundedCornerShape(50))
            .background(background)
            .clickable(role = Role.Button, onClick = onClick)
            .heightIn(min = 48.dp)
            .padding(horizontal = 22.dp, vertical = 13.dp),
        color = color, style = MaterialTheme.typography.titleMedium, fontSize = 15.sp,
    )
}

/** Una fila del bloque de opciones: ícono, nombre y valor a la derecha. Las filas van pegadas, con una línea entre ellas. */
@Composable
private fun SheetRow(icon: ImageVector, label: String, value: String, last: Boolean = false, onClick: () -> Unit) {
    RowShell(icon, label, last, Modifier.pressScale().clip(RoundedCornerShape(14.dp)).clickable(onClick = onClick)) {
        Text(value, Modifier.padding(start = 12.dp), color = LocalPalette.current.sub, fontSize = 13.sp, maxLines = 1)
    }
}

@Composable
private fun SheetSwitchRow(icon: ImageVector, label: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    RowShell(icon, label, false, Modifier.pressScale().clip(RoundedCornerShape(14.dp)).toggleable(checked, role = Role.Switch, onValueChange = onChange)) {
        Switch(checked = checked, onCheckedChange = null)
    }
}

@Composable
private fun RowShell(icon: ImageVector, label: String, last: Boolean, modifier: Modifier, end: @Composable () -> Unit) {
    val p = LocalPalette.current
    Column {
        Row(
            modifier.fillMaxWidth().heightIn(min = 56.dp).padding(horizontal = 14.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(icon, null, Modifier.size(20.dp), tint = p.sub)
            Spacer(Modifier.width(14.dp))
            Text(label, Modifier.weight(1f), style = MaterialTheme.typography.bodyMedium)
            end()
        }
        if (!last) HorizontalDivider(Modifier.padding(start = 48.dp), color = p.divider)
    }
}
