package com.app.alarmsets.ui.groupwizard

import androidx.compose.runtime.setValue
import com.app.alarmsets.ui.theme.pressScale
import androidx.compose.runtime.getValue
import com.app.alarmsets.ui.common.NameInput
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.ui.focus.FocusRequester
import com.app.alarmsets.ui.editor.PlainBlock
import com.app.alarmsets.ui.editor.PlainDaysBlock
import com.app.alarmsets.ui.editor.PlainLine
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import com.app.alarmsets.R
import com.app.alarmsets.data.AlarmRepository
import com.app.alarmsets.engine.MAX_RANGE_ALARMS
import com.app.alarmsets.engine.model.Alarm
import com.app.alarmsets.engine.model.Days
import com.app.alarmsets.engine.model.Difficulty
import com.app.alarmsets.engine.model.GameIds
import com.app.alarmsets.engine.rangeTimes
import com.app.alarmsets.games.GameRegistry
import com.app.alarmsets.ui.common.ChoiceDialog
import com.app.alarmsets.ui.common.DayCircles
import com.app.alarmsets.ui.common.FieldBox
import com.app.alarmsets.ui.common.LineIcons
import com.app.alarmsets.ui.common.OptionRow
import com.app.alarmsets.designs.Design
import com.app.alarmsets.engine.model.DEFAULT_BACKGROUND
import com.app.alarmsets.ui.editor.BackgroundDialog
import com.app.alarmsets.ui.editor.backgroundName
import com.app.alarmsets.ui.theme.LocalDesign
import com.app.alarmsets.ui.common.PrimaryButton
import com.app.alarmsets.ui.common.SectionLabel
import com.app.alarmsets.ui.common.TimePickerDialog
import com.app.alarmsets.ui.common.formatTime
import com.app.alarmsets.ui.common.is24Hour
import com.app.alarmsets.ui.editor.ConflictsDialog
import com.app.alarmsets.ui.editor.GameDialog
import com.app.alarmsets.ui.editor.SnoozeDialog
import com.app.alarmsets.ui.editor.gameSummary
import com.app.alarmsets.ui.theme.LocalPalette
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class GroupWizardViewModel @Inject constructor(
    private val repository: AlarmRepository,
    games: GameRegistry,
) : ViewModel() {
    val gameChoices = games.choices
    /** Alarma nueva por defecto: de aquí salen el tono y la vibración de Ajustes. */
    val template = MutableStateFlow<Alarm?>(null)

    init {
        viewModelScope.launch { template.value = repository.newAlarm(null) }
    }

    suspend fun conflicts(alarms: List<Alarm>) = repository.conflictsFor(alarms)

    /** False si se pasaría del tope de alarmas. */
    suspend fun create(name: String, icon: String, alarms: List<Alarm>) = repository.createGroup(name, icon, alarms)
}

private val intervals = listOf(1, 2, 5, 10, 15, 30)

/** Formulario de un grupo con su rango de horas (pestaña Agregar → Grupo de alarmas). */
@Composable
fun GroupForm(onDone: () -> Unit, vm: GroupWizardViewModel = hiltViewModel()) {
    var name by rememberSaveable { mutableStateOf("") }
    var icon by rememberSaveable { mutableStateOf(LineIcons.groupIcons.keys.first()) }
    var start by rememberSaveable { mutableStateOf(7 * 60) }
    var end by rememberSaveable { mutableStateOf(7 * 60 + 30) }
    var interval by rememberSaveable { mutableStateOf(5) }
    var days by rememberSaveable { mutableStateOf(Days.WEEKDAYS) }
    var game by rememberSaveable { mutableStateOf(GameIds.DESIGN_DEFAULT) }
    var difficulty by rememberSaveable { mutableStateOf(Difficulty.NORMAL) }
    var snoozeMinutes by rememberSaveable { mutableStateOf(5) }
    var snoozeMax by rememberSaveable { mutableStateOf(3) }
    var background by rememberSaveable { mutableStateOf(DEFAULT_BACKGROUND) }
    var dialog by remember { mutableStateOf<String?>(null) }
    var conflicts by remember { mutableStateOf<List<Alarm>?>(null) }
    var capReached by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    val is24 = is24Hour()
    val p = LocalPalette.current
    val template by vm.template.collectAsStateWithLifecycle()
    // El juego por defecto es el elegido en el primer uso; se pone una sola vez para no pisar el que elija la persona.
    var gameFromTemplate by rememberSaveable { mutableStateOf(false) }
    LaunchedEffect(template == null) {
        val t = template ?: return@LaunchedEffect
        if (!gameFromTemplate) game = t.dismissGameId
        gameFromTemplate = true
    }

    val times = rangeTimes(start, end, interval)
    val tooMany = times.size > MAX_RANGE_ALARMS
    val alarms = template?.let { t ->
        times.map { t.copy(hour = it / 60, minute = it % 60, days = days, dismissGameId = game, difficulty = difficulty, snoozeMinutes = snoozeMinutes, snoozeMax = snoozeMax, background = background) }
    }.orEmpty()

    // Mientras se crea, otro toque no hace nada: con dos toques rápidos salían dos grupos iguales.
    var creating by remember { mutableStateOf(false) }
    fun guarded(block: suspend () -> Unit) {
        if (creating) return
        creating = true
        scope.launch { try { block() } finally { creating = false } }
    }
    suspend fun finish() {
        if (vm.create(name.trim(), icon, alarms)) {
            name = ""
            onDone()
        } else capReached = true
    }
    fun tryCreate() = guarded {
        val found = vm.conflicts(alarms)
        if (found.isEmpty()) finish() else conflicts = found
    }

    val fromText = formatTime(start / 60, start % 60, is24)
    val toText = formatTime(end / 60, end % 60, is24)
    val gameText = gameSummary(game, difficulty)
    val snoozeText = pluralStringResource(R.plurals.snooze_summary, snoozeMax, snoozeMinutes, snoozeMax)
    if (LocalDesign.current == Design.PLAIN) {
        // Liso: las mismas piezas que el editor de una alarma (bloques con líneas finas y días en círculos).
        PlainBlock {
            val nameFocus = remember { FocusRequester() }
            PlainLine(stringResource(R.string.group_name), onClick = { nameFocus.requestFocus() }) {
                NameInput(
                    name, { name = it }, stringResource(R.string.group_name_hint), maxLength = 30, Modifier.width(190.dp),
                    inline = true, focusRequester = nameFocus,
                )
            }
            IconPicker(icon, { icon = it }, Modifier.padding(vertical = 12.dp))
        }
        PlainBlock(Modifier.padding(top = 16.dp)) {
            PlainLine(stringResource(R.string.from), fromText, chevron = true, onClick = { dialog = "from" })
            PlainLine(stringResource(R.string.to), toText, chevron = true, onClick = { dialog = "to" })
            PlainLine(stringResource(R.string.every), "$interval min", chevron = true, last = true, onClick = { dialog = "every" })
        }
        RangePreview(times, tooMany, is24, Modifier.padding(top = 12.dp))
        PlainDaysBlock(days, { days = it }, Modifier.padding(top = 16.dp))
        PlainBlock(Modifier.padding(top = 16.dp)) {
            PlainLine(stringResource(R.string.dismiss_with), gameText, chevron = true, onClick = { dialog = "game" })
            PlainLine(stringResource(R.string.snooze_minutes), snoozeText, accent = true, last = true, onClick = { dialog = "snooze" })
        }
    } else {
        SectionLabel(stringResource(R.string.group_name), top = true)
        NameInput(name, { name = it }, stringResource(R.string.group_name_hint), maxLength = 30, Modifier.fillMaxWidth())

        SectionLabel(stringResource(R.string.icon))
        IconPicker(icon, { icon = it })

        SectionLabel(stringResource(R.string.times))
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            FieldBox(stringResource(R.string.from), fromText, { dialog = "from" }, Modifier.weight(1f))
            FieldBox(stringResource(R.string.to), toText, { dialog = "to" }, Modifier.weight(1f))
            FieldBox(stringResource(R.string.every), "$interval min", { dialog = "every" }, Modifier.weight(1f))
        }
        RangePreview(times, tooMany, is24, Modifier.padding(top = 12.dp))

        SectionLabel(stringResource(R.string.days))
        DayCircles(days) { days = it }

        SectionLabel(stringResource(R.string.options_for_all))
        OptionRow(stringResource(R.string.dismiss_with), gameText, { dialog = "game" })
        OptionRow(stringResource(R.string.snooze_minutes), snoozeText, { dialog = "snooze" })
        if (LocalDesign.current == Design.WIDE) OptionRow(stringResource(R.string.ring_background), backgroundName(background), { dialog = "background" })
    }

    Spacer(Modifier.height(18.dp))
    PrimaryButton(
        if (tooMany) stringResource(R.string.create_group) else pluralStringResource(R.plurals.create_group_with, times.size, times.size),
        { tryCreate() },
        enabled = name.isNotBlank() && !tooMany && template != null && !creating,
    )

    when (dialog) {
        "from" -> TimePickerDialog(start, { start = it; dialog = null }, { dialog = null })
        "to" -> TimePickerDialog(end, { end = it; dialog = null }, { dialog = null })
        "every" -> ChoiceDialog(stringResource(R.string.every), intervals.map { "$it min" }, intervals.indexOf(interval), { interval = intervals[it]; dialog = null }, { dialog = null })
        "game" -> GameDialog(vm.gameChoices, game, difficulty, { g, d -> game = g; difficulty = d }, { dialog = null })
        "snooze" -> SnoozeDialog(snoozeMinutes, snoozeMax, { m, n -> snoozeMinutes = m; snoozeMax = n }, { dialog = null })
        "background" -> BackgroundDialog(background, { background = it }, { dialog = null })
    }
    conflicts?.let { list ->
        ConflictsDialog(list.map { formatTime(it.hour, it.minute, is24) }, { conflicts = null; guarded { finish() } }, { conflicts = null })
    }
    if (capReached) {
        AlertDialog(
            onDismissRequest = { capReached = false },
            text = { Text(stringResource(R.string.cap_reached)) },
            confirmButton = { TextButton(onClick = { capReached = false }) { Text(stringResource(R.string.ok)) } },
        )
    }
}

/** Los íconos del grupo en cuadros: el elegido en salvia. */
@Composable
internal fun IconPicker(icon: String, onPick: (String) -> Unit, modifier: Modifier = Modifier) {
    val p = LocalPalette.current
    Row(modifier, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        LineIcons.groupIcons.entries.forEachIndexed { i, (key, vector) ->
            val on = key == icon
            val label = stringResource(R.string.icon_n, i + 1)
            Box(
                Modifier
                    .size(48.dp)
                    .pressScale()
                    .clip(RoundedCornerShape(12.dp))
                    .background(if (on) p.accent else p.raised)
                    .selectable(on, role = Role.RadioButton) { onPick(key) }
                    .semantics { contentDescription = label },
                contentAlignment = Alignment.Center,
            ) { Icon(vector, null, tint = if (on) p.onAccent else p.text) }
        }
    }
}

/** Las horas que tendrá el grupo, o el aviso si son demasiadas. */
@Composable
private fun RangePreview(times: List<Int>, tooMany: Boolean, is24: Boolean, modifier: Modifier = Modifier) {
    val p = LocalPalette.current
    if (tooMany) {
        Text(stringResource(R.string.range_too_many, MAX_RANGE_ALARMS), modifier, color = MaterialTheme.colorScheme.error, fontSize = 12.sp)
        return
    }
    FlowRow(modifier, horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        times.forEach { m ->
            Text(
                formatTime(m / 60, m % 60, is24),
                Modifier.border(1.dp, p.divider, RoundedCornerShape(10.dp)).padding(horizontal = 8.dp, vertical = 5.dp),
                fontSize = 13.sp,
            )
        }
    }
}
