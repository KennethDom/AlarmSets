package com.app.alarmsets.ui.groupwizard

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import com.app.alarmsets.R
import com.app.alarmsets.data.AlarmRepository
import com.app.alarmsets.engine.MAX_RANGE_ALARMS
import com.app.alarmsets.engine.model.Alarm
import com.app.alarmsets.engine.model.Days
import com.app.alarmsets.engine.model.Difficulty
import com.app.alarmsets.engine.model.GameIds
import com.app.alarmsets.engine.rangeTimes
import com.app.alarmsets.games.GameRegistry
import com.app.alarmsets.ui.common.DayChips
import com.app.alarmsets.ui.common.TimeField
import com.app.alarmsets.ui.common.formatTime
import com.app.alarmsets.ui.common.gameName
import com.app.alarmsets.ui.common.is24Hour
import com.app.alarmsets.ui.editor.Section
import com.app.alarmsets.ui.editor.difficultyName
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class GroupWizardViewModel @Inject constructor(
    private val repository: AlarmRepository,
    games: GameRegistry,
) : ViewModel() {
    val gameChoices = games.choices

    suspend fun conflicts(alarms: List<Alarm>) = repository.conflictsFor(alarms)

    /** False si se pasaría del tope de alarmas. */
    suspend fun create(name: String, alarms: List<Alarm>) = repository.createGroup(name, alarms)
}

private val intervals = listOf(1, 2, 5, 10, 15, 30)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GroupWizardScreen(onDone: () -> Unit, vm: GroupWizardViewModel = hiltViewModel()) {
    var name by rememberSaveable { mutableStateOf("") }
    var useRange by rememberSaveable { mutableStateOf(true) }
    var start by rememberSaveable { mutableStateOf(6 * 60) }
    var end by rememberSaveable { mutableStateOf(6 * 60 + 30) }
    var interval by rememberSaveable { mutableStateOf(5) }
    var days by rememberSaveable { mutableStateOf(Days.WEEKDAYS) }
    var game by rememberSaveable { mutableStateOf(GameIds.DESIGN_DEFAULT) }
    var difficulty by rememberSaveable { mutableStateOf(Difficulty.NORMAL) }
    var conflicts by remember { mutableStateOf<List<Alarm>?>(null) }
    var capReached by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    val is24 = is24Hour()

    val times = if (useRange) rangeTimes(start, end, interval) else emptyList()
    val tooMany = times.size > MAX_RANGE_ALARMS
    val alarms = times.map {
        Alarm(0, null, it / 60, it % 60, days, true, "", game, difficulty, 5, 3, null, true)
    }

    fun finish() = scope.launch { if (vm.create(name.trim(), alarms)) onDone() else capReached = true }
    fun tryCreate() = scope.launch {
        val found = vm.conflicts(alarms)
        if (found.isEmpty()) finish() else conflicts = found
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.new_group)) },
                navigationIcon = { IconButton(onClick = onDone) { Icon(Icons.AutoMirrored.Filled.ArrowBack, stringResource(R.string.back)) } },
            )
        },
    ) { padding ->
        Column(
            Modifier.fillMaxSize().padding(padding).verticalScroll(rememberScrollState()).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            OutlinedTextField(
                value = name, onValueChange = { name = it.take(30) },
                label = { Text(stringResource(R.string.group_name)) }, singleLine = true, modifier = Modifier.fillMaxWidth(),
            )
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(stringResource(R.string.create_range), Modifier.weight(1f), style = MaterialTheme.typography.titleMedium)
                Switch(checked = useRange, onCheckedChange = { useRange = it })
            }
            if (useRange) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    TimeField(stringResource(R.string.from), start, { start = it }, Modifier.weight(1f))
                    TimeField(stringResource(R.string.to), end, { end = it }, Modifier.weight(1f))
                }
                Section(stringResource(R.string.every)) {
                    intervals.forEach { m -> FilterChip(selected = interval == m, onClick = { interval = m }, label = { Text("$m min") }) }
                }
                DayChips(days) { days = it }
                Section(stringResource(R.string.game)) {
                    vm.gameChoices.forEach { id -> FilterChip(selected = game == id, onClick = { game = id }, label = { Text(gameName(id)) }) }
                }
                if (!GameIds.isGesture(game)) {
                    Section(stringResource(R.string.difficulty)) {
                        Difficulty.entries.forEach { d ->
                            FilterChip(selected = difficulty == d, onClick = { difficulty = d }, label = { Text(difficultyName(d)) })
                        }
                    }
                }
                Text(
                    if (tooMany) stringResource(R.string.range_too_many, MAX_RANGE_ALARMS)
                    else pluralStringResource(R.plurals.range_will_create, times.size, times.size),
                    color = if (tooMany) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurface,
                    style = MaterialTheme.typography.titleMedium,
                )
                if (!tooMany && times.isNotEmpty()) {
                    Text(times.joinToString(", ") { formatTime(it / 60, it % 60, is24) }, style = MaterialTheme.typography.bodySmall)
                }
            }
            Button(onClick = { tryCreate() }, enabled = name.isNotBlank() && !tooMany, modifier = Modifier.fillMaxWidth()) {
                Text(stringResource(R.string.create))
            }
        }
    }

    conflicts?.let { list ->
        AlertDialog(
            onDismissRequest = { conflicts = null },
            title = { Text(stringResource(R.string.conflicts_title)) },
            text = { Text(stringResource(R.string.conflicts_text) + "\n\n" + list.joinToString("\n") { formatTime(it.hour, it.minute, is24) }) },
            confirmButton = { TextButton(onClick = { conflicts = null; finish() }) { Text(stringResource(R.string.continue_anyway)) } },
            dismissButton = { TextButton(onClick = { conflicts = null }) { Text(stringResource(R.string.cancel)) } },
        )
    }
    if (capReached) {
        AlertDialog(
            onDismissRequest = { capReached = false },
            text = { Text(stringResource(R.string.cap_reached)) },
            confirmButton = { TextButton(onClick = { capReached = false }) { Text(stringResource(R.string.ok)) } },
        )
    }
}
