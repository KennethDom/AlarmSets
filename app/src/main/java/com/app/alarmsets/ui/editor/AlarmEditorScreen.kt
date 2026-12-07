package com.app.alarmsets.ui.editor

import androidx.compose.runtime.setValue
import com.app.alarmsets.ui.theme.pressScale
import androidx.compose.runtime.getValue
import com.app.alarmsets.ui.common.NameInput
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.foundation.background
import androidx.compose.material3.HorizontalDivider
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.text.style.TextAlign
import com.app.alarmsets.ui.common.LineIcons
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
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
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
import com.app.alarmsets.ui.common.showNextRing
import androidx.compose.ui.platform.LocalContext
import com.app.alarmsets.ui.common.formatTime
import com.app.alarmsets.ui.common.gameName
import com.app.alarmsets.ui.common.is24Hour
import com.app.alarmsets.ui.common.rememberTonePicker
import com.app.alarmsets.ui.common.timeParts
import com.app.alarmsets.ui.common.toneName
import com.app.alarmsets.ui.theme.LocalPalette
import com.app.alarmsets.ui.theme.LocalDesign
import com.app.alarmsets.designs.Design
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Job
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
    private var alarmId: Long = saved["alarmId"] ?: -1L
    private val groupId: Long? = (saved.get<Long>("groupId") ?: -1L).takeIf { it >= 0 }
    val isNew get() = alarmId < 0
    val gameChoices = games.choices
    val draft = MutableStateFlow<Alarm?>(null)
    val groups = MutableStateFlow<List<Group>>(emptyList())
    private var loading: Job = viewModelScope.launch { reset() }

    /** La hoja de Inicio abre una alarma ya guardada; siempre la vuelve a leer, así se descartan cambios sin guardar. */
    fun open(id: Long) {
        alarmId = id
        loading.cancel()
        loading = viewModelScope.launch { reset() }
    }

    /** Vuelve a los valores por defecto (después de guardar desde la pestaña Agregar). */
    suspend fun reset() {
        groups.value = repository.groups()
        draft.value = if (isNew) repository.newAlarm(groupId) else repository.alarm(alarmId)
    }

    fun edit(change: (Alarm) -> Alarm) = draft.update { it?.let(change) }

    suspend fun conflicts(): List<Alarm> = draft.value?.let { repository.conflictsFor(listOf(it)) }.orEmpty()

    /** La alarma tal como quedó guardada; null si se llegó al tope de alarmas. */
    suspend fun save(alarm: Alarm): Alarm? = repository.saveAlarm(alarm)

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
    var dialog by remember { mutableStateOf<String?>(null) }
    val pickTone = rememberTonePicker { uri -> vm.edit { it.copy(ringtone = uri) } }
    val trySave = rememberSave(vm, groups) {
        if (vm.isNew) vm.reset()
        onDone()
    }
    if (LocalDesign.current == Design.PLAIN) {
        PlainAlarmEditor(
            vm, alarm, groups, stringResource(if (vm.isNew) R.string.new_alarm else R.string.edit_alarm), save = trySave,
            onCancel = { scope.launch { if (vm.isNew) vm.reset(); onDone() } },
            onDelete = if (vm.isNew) null else ({ scope.launch { vm.delete(); onDone() } }),
        )
        return
    }
    if (LocalDesign.current == Design.WIDE) {
        WideAlarmEditor(
            vm, alarm, groups, trySave,
            onCancel = { scope.launch { if (vm.isNew) vm.reset(); onDone() } },
            onDelete = if (vm.isNew) null else ({ scope.launch { vm.delete(); onDone() } }),
        )
        return
    }

    val (time, amPm) = timeParts(alarm.hour, alarm.minute, is24)
    Text(
        buildAnnotatedString {
            append(time)
            if (amPm != null) withStyle(SpanStyle(fontSize = 18.sp, color = p.sub)) { append(" $amPm") }
        },
        Modifier
            .fillMaxWidth()
            .pressScale()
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
    Column {
        val nameFocus = remember { FocusRequester() }
        Row(
            Modifier.fillMaxWidth().heightIn(min = 48.dp).clickable { nameFocus.requestFocus() }.padding(vertical = 11.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(stringResource(R.string.alarm_name), Modifier.weight(1f), style = MaterialTheme.typography.bodyMedium)
            NameInput(
                alarm.label, { v -> vm.edit { it.copy(label = v) } }, stringResource(R.string.no_name), ALARM_NAME_MAX,
                Modifier.padding(start = 12.dp).width(170.dp), inline = true, focusRequester = nameFocus,
            )
        }
        HorizontalDivider(color = p.divider)
    }
    OptionRow(stringResource(R.string.dismiss_with), gameSummary(alarm.dismissGameId, alarm.difficulty), { dialog = "game" })
    OptionRow(stringResource(R.string.snooze_minutes), pluralStringResource(R.plurals.snooze_summary, alarm.snoozeMax, alarm.snoozeMinutes, alarm.snoozeMax), { dialog = "snooze" })
    OptionRow(stringResource(R.string.tone_label), toneName(alarm.ringtone), { pickTone(alarm.ringtone) })
    SwitchRow(stringResource(R.string.vibrate), alarm.vibrate) { v -> vm.edit { it.copy(vibrate = v) } }
    if (LocalDesign.current == Design.WIDE) {
        OptionRow(stringResource(R.string.ring_background), backgroundName(alarm.background), { dialog = "background" })
    }

    Spacer(Modifier.height(18.dp))
    PrimaryButton(stringResource(R.string.save), trySave)
    if (!vm.isNew) {
        TextButton(onClick = { scope.launch { vm.delete(); onDone() } }, Modifier.fillMaxWidth().padding(top = 8.dp)) {
            Text(stringResource(R.string.delete_alarm), color = MaterialTheme.colorScheme.error)
        }
    }

    AlarmDialogs(vm, alarm, groups, dialog) { dialog = null }
}

/** Los diálogos de la hora, el grupo, el juego y posponer, comunes al formulario y a la hoja de Inicio. */
@Composable
internal fun AlarmDialogs(vm: AlarmEditorViewModel, alarm: Alarm, groups: List<Group>, dialog: String?, close: () -> Unit) {
    when (dialog) {
        "time" -> TimePickerDialog(alarm.hour * 60 + alarm.minute, { m -> vm.edit { it.copy(hour = m / 60, minute = m % 60) }; close() }, close)
        "group" -> ChoiceDialog(
            stringResource(R.string.group), listOf(stringResource(R.string.no_group)) + groups.map { it.name },
            selected = groups.indexOfFirst { it.id == alarm.groupId } + 1,
            onPick = { i -> vm.edit { it.copy(groupId = groups.getOrNull(i - 1)?.id) }; close() },
            onDismiss = close,
        )
        "game" -> GameDialog(vm.gameChoices, alarm.dismissGameId, alarm.difficulty, { g, d -> vm.edit { it.copy(dismissGameId = g, difficulty = d) } }, close)
        "background" -> BackgroundDialog(alarm.background, { id -> vm.edit { it.copy(background = id) } }, close)
        "snooze" -> SnoozeDialog(alarm.snoozeMinutes, alarm.snoozeMax, { m, n -> vm.edit { it.copy(snoozeMinutes = m, snoozeMax = n) } }, close)
    }
}

/** Guardar: avisa si choca con otras alarmas o si se llegó al tope, y muestra esos diálogos. Devuelve la acción de guardar. */
@Composable
internal fun rememberSave(vm: AlarmEditorViewModel, groups: List<Group>, onSaved: suspend () -> Unit): () -> Unit {
    val scope = rememberCoroutineScope()
    val is24 = is24Hour()
    var conflicts by remember { mutableStateOf<List<Alarm>?>(null) }
    var capReached by remember { mutableStateOf(false) }
    val context = LocalContext.current
    // Mientras se guarda, otro toque no hace nada: con dos toques rápidos se creaban dos alarmas iguales.
    var saving by remember { mutableStateOf(false) }
    fun guarded(block: suspend () -> Unit) {
        if (saving) return
        saving = true
        scope.launch { try { block() } finally { saving = false } }
    }
    suspend fun finish() {
        val draft = vm.draft.value ?: return
        // El aviso usa la alarma guardada: si se conservó "Descartar", la hora que avisa ya lo tiene en cuenta.
        val alarm = vm.save(draft) ?: run {
            capReached = true
            return
        }
        if (alarm.enabled && groups.firstOrNull { it.id == alarm.groupId }?.enabled != false) context.showNextRing(alarm)
        onSaved()
    }

    conflicts?.let { list ->
        val names = groups.associate { it.id to it.name }
        val noGroup = stringResource(R.string.no_group)
        ConflictsDialog(list.map { "${formatTime(it.hour, it.minute, is24)} · ${it.groupId?.let(names::get) ?: noGroup}" }, { conflicts = null; guarded { finish() } }, { conflicts = null })
    }
    if (capReached) {
        AlertDialog(
            onDismissRequest = { capReached = false },
            text = { Text(stringResource(R.string.cap_reached)) },
            confirmButton = { TextButton(onClick = { capReached = false }) { Text(stringResource(R.string.ok)) } },
        )
    }
    return {
        guarded {
            val found = vm.conflicts()
            if (found.isEmpty()) finish() else conflicts = found
        }
    }
}

@Composable
fun gameSummary(gameId: String, difficulty: Difficulty): String =
    if (GameIds.isGesture(gameId)) gameName(gameId) else "${gameName(gameId)} · ${difficultyName(difficulty)}"

const val ALARM_NAME_MAX = 40

/** Juego para apagar, en tarjetas de 2 en 2 con un dibujo de cada uno, y su dificultad si la tiene. */
@Composable
fun GameDialog(choices: List<String>, gameId: String, difficulty: Difficulty, onChange: (String, Difficulty) -> Unit, onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.dismiss_with), style = MaterialTheme.typography.titleMedium) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                choices.chunked(2).forEach { row ->
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        row.forEach { id -> GameCard(id, id == gameId, Modifier.weight(1f)) { onChange(id, difficulty) } }
                        if (row.size == 1) Spacer(Modifier.weight(1f))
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

@Composable
private fun GameCard(id: String, selected: Boolean, modifier: Modifier, onClick: () -> Unit) {
    val p = LocalPalette.current
    val shape = RoundedCornerShape(16.dp)
    Column(
        modifier
            .pressScale()
            .clip(shape)
            .border(if (selected) 2.dp else 1.dp, if (selected) p.accent else p.divider, shape)
            .background(if (selected) p.raised else p.card)
            .selectable(selected, role = Role.RadioButton, onClick = onClick)
            .padding(12.dp),
    ) {
        Text(gameName(id), style = MaterialTheme.typography.titleSmall, maxLines = 1)
        // El dibujo es solo decoración: TalkBack lee el nombre y la frase
        Box(Modifier.fillMaxWidth().height(84.dp).clearAndSetSemantics { }, contentAlignment = Alignment.Center) { GamePreview(id) }
        Text(stringResource(gameHint(id)), Modifier.fillMaxWidth(), color = p.sub, fontSize = 11.sp, textAlign = TextAlign.Center, lineHeight = 14.sp)
    }
}

private fun gameHint(id: String) = when (id) {
    GameIds.MATH -> R.string.game_math_hint
    GameIds.TICTACTOE -> R.string.game_tictactoe_hint
    GameIds.HOLD -> R.string.game_hold_hint
    else -> R.string.game_slide_hint
}

@Composable
private fun GamePreview(id: String) {
    val p = LocalPalette.current
    when (id) {
        GameIds.MATH -> Text(
            buildAnnotatedString {
                append("27 + 18 = ")
                withStyle(SpanStyle(color = p.accent)) { append("?") }
            },
            fontSize = 18.sp,
        )
        GameIds.TICTACTOE -> Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
            listOf("XO ", " X ", "O X").forEach { row ->
                Row(horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                    row.forEach { c ->
                        Box(Modifier.size(22.dp).background(if (c == 'X') p.accent else p.bg, RoundedCornerShape(5.dp)), contentAlignment = Alignment.Center) {
                            if (c != ' ') Text("$c", fontSize = 12.sp, color = if (c == 'X') p.onAccent else p.text)
                        }
                    }
                }
            }
        }
        GameIds.HOLD -> Box(contentAlignment = Alignment.Center) {
            Canvas(Modifier.size(64.dp)) {
                val stroke = Stroke(5.dp.toPx(), cap = StrokeCap.Round)
                drawArc(p.bg, 0f, 360f, false, style = stroke)
                drawArc(p.accent, -90f, 250f, false, style = stroke)
            }
            Text("5 s", fontSize = 14.sp)
        }
        else -> Box(Modifier.fillMaxWidth().height(36.dp).background(p.bg, RoundedCornerShape(18.dp)).padding(4.dp)) {
            Box(Modifier.size(28.dp).background(p.accent, CircleShape), contentAlignment = Alignment.Center) {
                Icon(LineIcons.Chevron, null, Modifier.size(16.dp), tint = p.onAccent)
            }
        }
    }
}

internal val snoozeMinutes = listOf(5, 10, 15, 30)
internal val snoozeTimes = listOf(3, 5)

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
