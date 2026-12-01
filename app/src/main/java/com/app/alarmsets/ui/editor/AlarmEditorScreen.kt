package com.app.alarmsets.ui.editor

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import com.app.alarmsets.R
import com.app.alarmsets.data.AlarmRepository
import com.app.alarmsets.engine.model.Alarm
import com.app.alarmsets.engine.model.Difficulty
import com.app.alarmsets.engine.model.GameIds
import com.app.alarmsets.engine.model.Group
import com.app.alarmsets.games.GameRegistry
import com.app.alarmsets.ui.common.ChoiceDialog
import com.app.alarmsets.ui.common.DayCircles
import com.app.alarmsets.ui.common.OptionRow
import com.app.alarmsets.ui.common.PrimaryButton
import com.app.alarmsets.ui.common.SectionLabel
import com.app.alarmsets.ui.common.Segmented
import com.app.alarmsets.ui.common.SwitchRow
import com.app.alarmsets.ui.common.TimePickerDialog
import com.app.alarmsets.ui.common.difficultyName
import com.app.alarmsets.ui.common.formatTime
import com.app.alarmsets.ui.common.gameName
import com.app.alarmsets.ui.common.is24Hour
import com.app.alarmsets.ui.common.rememberTonePicker
import com.app.alarmsets.ui.common.timeParts
import com.app.alarmsets.ui.common.toneName
import com.app.alarmsets.ui.theme.LocalPalette
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class AlarmEditorViewModel @Inject constructor(
    private val repository: AlarmRepository,
    games: GameRegistry,
    saved: SavedStateHandle,
) : ViewModel() {
    private val alarmId: Long = saved["alarmId"] ?: -1L
    private val groupId: Long? = (saved.get<Long>("groupId") ?: -1L).takeIf { it >= 0 }
    val isNew = alarmId < 0
    val gameChoices = games.choices
    val draft = MutableStateFlow<Alarm?>(null)
    val groups = MutableStateFlow<List<Group>>(emptyList())

    init {
        viewModelScope.launch { reset() }
    }

    /** Vuelve a los valores por defecto (después de guardar desde la pestaña Agregar). */
    suspend fun reset() {
        groups.value = repository.groups()
        draft.value = if (isNew) repository.newAlarm(groupId) else repository.alarm(alarmId)
    }

    fun edit(change: (Alarm) -> Alarm) = draft.update { it?.let(change) }

    suspend fun conflicts(): List<Alarm> = draft.value?.let { repository.conflictsFor(listOf(it)) }.orEmpty()

    /** False si se llegó al tope de alarmas. */
    suspend fun save(): Boolean = draft.value?.let { repository.saveAlarm(it) } ?: true

    suspend fun delete() {
        if (!isNew) repository.deleteAlarm(alarmId)
    }
}

/** Formulario de una alarma: hora grande, días, opciones, etiqueta y Guardar (como la maqueta). */
@Composable
fun AlarmForm(onDone: () -> Unit, vm: AlarmEditorViewModel = hiltViewModel()) {
    val draft by vm.draft.collectAsStateWithLifecycle()
    val alarm = draft ?: return
    val groups by vm.groups.collectAsStateWithLifecycle()
    val scope = rememberCoroutineScope()
    val p = LocalPalette.current
    val is24 = is24Hour()
    var conflicts by remember { mutableStateOf<List<Alarm>?>(null) }
    var capReached by remember { mutableStateOf(false) }
    var dialog by remember { mutableStateOf<String?>(null) }
    val pickTone = rememberTonePicker { uri -> vm.edit { it.copy(ringtone = uri) } }

    fun finishSave() = scope.launch {
        if (!vm.save()) capReached = true
        else {
            if (vm.isNew) vm.reset()
            onDone()
        }
    }
    fun trySave() = scope.launch {
        val found = vm.conflicts()
        if (found.isEmpty()) finishSave() else conflicts = found
    }

    val (time, amPm) = timeParts(alarm.hour, alarm.minute, is24)
    Text(
        buildAnnotatedString {
            append(time)
            if (amPm != null) withStyle(SpanStyle(fontSize = 18.sp, color = p.sub)) { append(" $amPm") }
        },
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(p.card)
            .clickable(role = Role.Button) { dialog = "time" }
            .padding(16.dp),
        style = MaterialTheme.typography.displayMedium.copy(fontSize = 52.sp, textAlign = androidx.compose.ui.text.style.TextAlign.Center),
    )

    SectionLabel(stringResource(R.string.days))
    DayCircles(alarm.days) { days -> vm.edit { it.copy(days = days) } }

    SectionLabel(stringResource(R.string.options))
    val noGroup = stringResource(R.string.no_group)
    OptionRow(stringResource(R.string.group), groups.firstOrNull { it.id == alarm.groupId }?.name ?: noGroup, { dialog = "group" })
    OptionRow(stringResource(R.string.dismiss_with), gameSummary(alarm.dismissGameId, alarm.difficulty), { dialog = "game" })
    OptionRow(stringResource(R.string.snooze_minutes), stringResource(R.string.snooze_summary, alarm.snoozeMinutes, alarm.snoozeMax), { dialog = "snooze" })
    OptionRow(stringResource(R.string.tone_label), toneName(alarm.ringtone), { pickTone(alarm.ringtone) })
    SwitchRow(stringResource(R.string.vibrate), alarm.vibrate) { v -> vm.edit { it.copy(vibrate = v) } }

    SectionLabel(stringResource(R.string.label))
    LabelField(alarm.label) { v -> vm.edit { it.copy(label = v.take(40)) } }

    Spacer(Modifier.height(18.dp))
    PrimaryButton(stringResource(R.string.save), { trySave() })
    if (!vm.isNew) {
        TextButton(onClick = { scope.launch { vm.delete(); onDone() } }, Modifier.fillMaxWidth().padding(top = 8.dp)) {
            Text(stringResource(R.string.delete_alarm), color = MaterialTheme.colorScheme.error)
        }
    }

    when (dialog) {
        "time" -> TimePickerDialog(alarm.hour * 60 + alarm.minute, { m -> vm.edit { it.copy(hour = m / 60, minute = m % 60) }; dialog = null }, { dialog = null })
        "group" -> ChoiceDialog(
            stringResource(R.string.group), listOf(noGroup) + groups.map { it.name },
            selected = groups.indexOfFirst { it.id == alarm.groupId } + 1,
            onPick = { i -> vm.edit { it.copy(groupId = groups.getOrNull(i - 1)?.id) }; dialog = null },
            onDismiss = { dialog = null },
        )
        "game" -> GameDialog(vm.gameChoices, alarm.dismissGameId, alarm.difficulty, { g, d -> vm.edit { it.copy(dismissGameId = g, difficulty = d) } }, { dialog = null })
        "snooze" -> SnoozeDialog(alarm.snoozeMinutes, alarm.snoozeMax, { m, n -> vm.edit { it.copy(snoozeMinutes = m, snoozeMax = n) } }, { dialog = null })
    }

    conflicts?.let { list ->
        val names = groups.associate { it.id to it.name }
        ConflictsDialog(list.map { "${formatTime(it.hour, it.minute, is24)} · ${it.groupId?.let(names::get) ?: noGroup}" }, { conflicts = null; finishSave() }, { conflicts = null })
    }
    if (capReached) {
        AlertDialog(
            onDismissRequest = { capReached = false },
            text = { Text(stringResource(R.string.cap_reached)) },
            confirmButton = { TextButton(onClick = { capReached = false }) { Text(stringResource(R.string.ok)) } },
        )
    }
}

@Composable
fun gameSummary(gameId: String, difficulty: Difficulty): String =
    if (GameIds.isGesture(gameId)) gameName(gameId) else "${gameName(gameId)} · ${difficultyName(difficulty)}"

@Composable
private fun LabelField(value: String, onChange: (String) -> Unit) {
    val p = LocalPalette.current
    BasicTextField(
        value, onChange, singleLine = true,
        textStyle = TextStyle(color = p.text, fontSize = 14.sp, fontFamily = MaterialTheme.typography.bodyMedium.fontFamily),
        cursorBrush = SolidColor(p.accent),
        modifier = Modifier.fillMaxWidth(),
        decorationBox = { inner ->
            Row(
                Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(p.raised).heightIn(min = 48.dp).padding(horizontal = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (value.isEmpty()) Text(stringResource(R.string.no_label), color = p.muted, fontSize = 14.sp)
                inner()
            }
        },
    )
}

/** Juego para apagar y, si el juego la tiene, su dificultad. */
@Composable
fun GameDialog(choices: List<String>, gameId: String, difficulty: Difficulty, onChange: (String, Difficulty) -> Unit, onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.dismiss_with), style = MaterialTheme.typography.titleMedium) },
        text = {
            Column {
                choices.forEach { id ->
                    Row(
                        Modifier.fillMaxWidth().heightIn(min = 48.dp).selectable(id == gameId, role = Role.RadioButton) { onChange(id, difficulty) },
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        RadioButton(selected = id == gameId, onClick = null)
                        Spacer(Modifier.width(12.dp))
                        Text(gameName(id), style = MaterialTheme.typography.bodyLarge)
                    }
                }
                if (!GameIds.isGesture(gameId)) {
                    SectionLabel(stringResource(R.string.difficulty))
                    Segmented(Difficulty.entries.map { difficultyName(it) }, difficulty.ordinal, { onChange(gameId, Difficulty.entries[it]) })
                }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.ok)) } },
    )
}

private val snoozeMinutes = listOf(5, 10, 15, 30)
private val snoozeTimes = listOf(3, 5)

@Composable
fun SnoozeDialog(minutes: Int, times: Int, onChange: (Int, Int) -> Unit, onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.snooze_minutes), style = MaterialTheme.typography.titleMedium) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                SectionLabel(stringResource(R.string.snooze_for), top = true)
                Segmented(snoozeMinutes.map { "$it min" }, snoozeMinutes.indexOf(minutes), { onChange(snoozeMinutes[it], times) })
                SectionLabel(stringResource(R.string.snooze_times))
                Segmented(snoozeTimes.map { "$it" }, snoozeTimes.indexOf(times), { onChange(minutes, snoozeTimes[it]) })
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.ok)) } },
    )
}

@Composable
fun ConflictsDialog(lines: List<String>, onContinue: () -> Unit, onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.conflicts_title)) },
        text = { Text(stringResource(R.string.conflicts_text) + "\n\n" + lines.joinToString("\n")) },
        confirmButton = { TextButton(onClick = onContinue) { Text(stringResource(R.string.continue_anyway)) } },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) } },
    )
}
