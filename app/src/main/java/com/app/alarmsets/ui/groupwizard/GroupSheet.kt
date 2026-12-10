package com.app.alarmsets.ui.groupwizard

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import com.app.alarmsets.R
import com.app.alarmsets.data.AlarmRepository
import com.app.alarmsets.data.applyGroupEdit
import com.app.alarmsets.designs.Design
import com.app.alarmsets.engine.model.Alarm
import com.app.alarmsets.engine.model.Group
import com.app.alarmsets.games.GameRegistry
import com.app.alarmsets.ui.common.DayCircles
import com.app.alarmsets.ui.common.NameInput
import com.app.alarmsets.ui.common.OptionRow
import com.app.alarmsets.ui.common.PrimaryButton
import com.app.alarmsets.ui.common.SectionLabel
import com.app.alarmsets.ui.common.SwitchRow
import com.app.alarmsets.ui.common.formatTime
import com.app.alarmsets.ui.common.is24Hour
import com.app.alarmsets.ui.common.rememberTonePicker
import com.app.alarmsets.ui.common.toneName
import com.app.alarmsets.ui.editor.BackgroundDialog
import com.app.alarmsets.ui.editor.ConflictsDialog
import com.app.alarmsets.ui.editor.GameDialog
import com.app.alarmsets.ui.editor.SnoozeDialog
import com.app.alarmsets.ui.editor.backgroundName
import com.app.alarmsets.ui.editor.gameSummary
import com.app.alarmsets.ui.theme.LocalDesign
import com.app.alarmsets.ui.theme.LocalPalette
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

/** Lo que se edita en las opciones de un grupo; [from] son las opciones de su primera alarma al abrir, [to] cómo van quedando. */
data class GroupDraft(val group: Group, val alarms: List<Alarm>, val name: String, val icon: String, val from: Alarm, val to: Alarm)

@HiltViewModel
class GroupSheetViewModel @Inject constructor(
    private val repository: AlarmRepository,
    games: GameRegistry,
) : ViewModel() {
    val gameChoices = games.choices
    val draft = MutableStateFlow<GroupDraft?>(null)

    fun open(id: Long) = viewModelScope.launch {
        val group = repository.group(id) ?: return@launch
        val alarms = repository.groupAlarms(id)
        val first = alarms.firstOrNull() ?: repository.newAlarm(id)
        draft.value = GroupDraft(group, alarms, group.name, group.icon, first, first)
    }

    fun edit(change: (GroupDraft) -> GroupDraft) = draft.update { it?.let(change) }
    fun editAlarms(change: (Alarm) -> Alarm) = edit { it.copy(to = change(it.to)) }

    suspend fun conflicts(d: GroupDraft) = repository.conflictsFor(d.alarms.map { applyGroupEdit(it, d.from, d.to) })

    suspend fun save(d: GroupDraft) = repository.updateGroup(d.group.id, d.name.trim(), d.icon, d.from, d.to)
}

/**
 * Opciones de un grupo, al dejarlo presionado en Inicio: nombre, ícono, y días, tono, vibración, desafío
 * y posponer para todas sus alarmas. Solo se cambia en cada alarma lo que se toque aquí.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GroupSheet(groupId: Long, onClose: () -> Unit, vm: GroupSheetViewModel = hiltViewModel(key = "group$groupId")) {
    LaunchedEffect(groupId) { vm.open(groupId) }
    val draft by vm.draft.collectAsStateWithLifecycle()
    val p = LocalPalette.current
    val wide = LocalDesign.current == Design.WIDE
    val plain = LocalDesign.current == Design.PLAIN
    var dialog by remember { mutableStateOf<String?>(null) }
    var conflicts by remember { mutableStateOf<List<Alarm>?>(null) }
    var saving by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    val pickTone = rememberTonePicker { uri -> vm.editAlarms { it.copy(ringtone = uri) } }
    val is24 = is24Hour()

    // Un toque mientras guarda no hace nada: si no, se guardaba dos veces.
    fun guarded(block: suspend () -> Unit) {
        if (saving) return
        saving = true
        scope.launch { try { block() } finally { saving = false } }
    }
    fun trySave(d: GroupDraft) = guarded {
        val found = vm.conflicts(d)
        if (found.isEmpty()) { vm.save(d); onClose() } else conflicts = found
    }

    ModalBottomSheet(onDismissRequest = onClose, sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true), containerColor = if (wide || plain) p.bg else p.card) {
        // Mientras carga, o si aún tiene el grupo anterior, no se muestra nada: el nombre toma su valor al aparecer.
        val d = draft?.takeIf { it.group.id == groupId } ?: return@ModalBottomSheet
        val a = d.to
        Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(horizontal = 16.dp).padding(bottom = 16.dp)) {
            Text(stringResource(R.string.edit_group), style = MaterialTheme.typography.titleLarge)
            SectionLabel(stringResource(R.string.group_name))
            NameInput(d.name, { v -> vm.edit { it.copy(name = v) } }, stringResource(R.string.group_name_hint), maxLength = 30, Modifier.fillMaxWidth())
            SectionLabel(stringResource(R.string.icon))
            IconPicker(d.icon, { v -> vm.edit { it.copy(icon = v) } })
            SectionLabel(stringResource(R.string.days))
            DayCircles(a.days) { days -> vm.editAlarms { it.copy(days = days) } }

            SectionLabel(stringResource(R.string.options_for_all))
            OptionRow(stringResource(R.string.tone_label), toneName(a.ringtone), { pickTone(a.ringtone) })
            SwitchRow(stringResource(R.string.vibrate), a.vibrate) { v -> vm.editAlarms { it.copy(vibrate = v) } }
            OptionRow(stringResource(R.string.dismiss_with), gameSummary(a.dismissGameId, a.difficulty), { dialog = "game" })
            OptionRow(stringResource(R.string.snooze_minutes), pluralStringResource(R.plurals.snooze_summary, a.snoozeMax, a.snoozeMinutes, a.snoozeMax), { dialog = "snooze" })
            if (wide) OptionRow(stringResource(R.string.ring_background), backgroundName(a.background), { dialog = "background" })

            Spacer(Modifier.height(18.dp))
            PrimaryButton(stringResource(R.string.save), { trySave(d) }, enabled = d.name.isNotBlank() && !saving)
        }

        when (dialog) {
            "game" -> GameDialog(vm.gameChoices, a.dismissGameId, a.difficulty, { g, diff -> vm.editAlarms { it.copy(dismissGameId = g, difficulty = diff) } }, { dialog = null })
            "snooze" -> SnoozeDialog(a.snoozeMinutes, a.snoozeMax, { m, n -> vm.editAlarms { it.copy(snoozeMinutes = m, snoozeMax = n) } }, { dialog = null })
            "background" -> BackgroundDialog(a.background, { b -> vm.editAlarms { it.copy(background = b) } }, { dialog = null })
        }
        conflicts?.let { list ->
            ConflictsDialog(list.map { formatTime(it.hour, it.minute, is24) }, { conflicts = null; guarded { vm.save(d); onClose() } }, { conflicts = null })
        }
    }
}
