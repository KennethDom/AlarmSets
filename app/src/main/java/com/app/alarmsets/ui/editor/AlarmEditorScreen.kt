package com.app.alarmsets.ui.editor

import android.app.Activity
import android.content.Intent
import android.media.RingtoneManager
import android.net.Uri
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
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
import com.app.alarmsets.ui.common.DayChips
import com.app.alarmsets.ui.common.formatTime
import com.app.alarmsets.ui.common.gameName
import com.app.alarmsets.ui.common.is24Hour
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
        viewModelScope.launch {
            groups.value = repository.groups()
            draft.value = if (isNew) repository.newAlarm(groupId) else repository.alarm(alarmId)
        }
    }

    fun edit(change: (Alarm) -> Alarm) = draft.update { it?.let(change) }

    suspend fun conflicts(): List<Alarm> = draft.value?.let { repository.conflictsFor(listOf(it)) }.orEmpty()

    /** False si se llegó al tope de alarmas. */
    suspend fun save(): Boolean = draft.value?.let { repository.saveAlarm(it) } ?: true

    suspend fun delete() {
        if (!isNew) repository.deleteAlarm(alarmId)
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AlarmEditorScreen(onDone: () -> Unit, vm: AlarmEditorViewModel = hiltViewModel()) {
    val draft by vm.draft.collectAsStateWithLifecycle()
    val alarm = draft ?: return
    val groups by vm.groups.collectAsStateWithLifecycle()
    val scope = rememberCoroutineScope()
    var conflicts by remember { mutableStateOf<List<Alarm>?>(null) }
    var capReached by remember { mutableStateOf(false) }
    var moreOptions by rememberSaveable { mutableStateOf(false) }
    val is24 = is24Hour()
    val time = rememberTimePickerState(alarm.hour, alarm.minute, is24)
    LaunchedEffect(time.hour, time.minute) { vm.edit { it.copy(hour = time.hour, minute = time.minute) } }

    fun finishSave() = scope.launch {
        if (vm.save()) onDone() else capReached = true
    }
    fun trySave() = scope.launch {
        val found = vm.conflicts()
        if (found.isEmpty()) finishSave() else conflicts = found
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(if (vm.isNew) R.string.new_alarm else R.string.edit_alarm)) },
                navigationIcon = { IconButton(onClick = onDone) { Icon(Icons.AutoMirrored.Filled.ArrowBack, stringResource(R.string.back)) } },
                actions = { TextButton(onClick = { trySave() }) { Text(stringResource(R.string.save)) } },
            )
        },
    ) { padding ->
        Column(
            Modifier.fillMaxSize().padding(padding).verticalScroll(rememberScrollState()).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            TimePicker(time)
            DayChips(alarm.days) { days -> vm.edit { it.copy(days = days) } }
            Button(onClick = { trySave() }, Modifier.fillMaxWidth()) { Text(stringResource(R.string.save)) }

            TextButton(onClick = { moreOptions = !moreOptions }) {
                Text(stringResource(if (moreOptions) R.string.fewer_options else R.string.more_options))
            }
            if (moreOptions) MoreOptions(alarm, groups, vm)

            if (!vm.isNew) {
                HorizontalDivider()
                OutlinedButton(onClick = { scope.launch { vm.delete(); onDone() } }, Modifier.fillMaxWidth()) {
                    Text(stringResource(R.string.delete_alarm))
                }
            }
        }
    }

    conflicts?.let { list ->
        val names = groups.associate { it.id to it.name }
        val noGroup = stringResource(R.string.no_group)
        AlertDialog(
            onDismissRequest = { conflicts = null },
            title = { Text(stringResource(R.string.conflicts_title)) },
            text = {
                Text(
                    stringResource(R.string.conflicts_text) + "\n\n" +
                        list.joinToString("\n") { "${formatTime(it.hour, it.minute, is24)} · ${it.groupId?.let(names::get) ?: noGroup}" }
                )
            },
            confirmButton = { TextButton(onClick = { conflicts = null; finishSave() }) { Text(stringResource(R.string.continue_anyway)) } },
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

@Composable
private fun MoreOptions(alarm: Alarm, groups: List<Group>, vm: AlarmEditorViewModel) {
    val context = LocalContext.current
    val pickTone = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
        if (result.resultCode != Activity.RESULT_OK) return@rememberLauncherForActivityResult
        val uri: Uri? = if (Build.VERSION.SDK_INT >= 33) {
            result.data?.getParcelableExtra(RingtoneManager.EXTRA_RINGTONE_PICKED_URI, Uri::class.java)
        } else {
            @Suppress("DEPRECATION") result.data?.getParcelableExtra(RingtoneManager.EXTRA_RINGTONE_PICKED_URI)
        }
        // El tono por defecto se guarda como null: así sigue al tono que el usuario tenga en su teléfono.
        val default = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM)
        vm.edit { it.copy(ringtone = uri?.takeIf { u -> u != default }?.toString()) }
    }
    val toneName = remember(alarm.ringtone) {
        alarm.ringtone?.let { RingtoneManager.getRingtone(context, Uri.parse(it))?.getTitle(context) }
    } ?: stringResource(R.string.tone_default)

    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Section(stringResource(R.string.game)) {
            vm.gameChoices.forEach { id ->
                FilterChip(selected = alarm.dismissGameId == id, onClick = { vm.edit { it.copy(dismissGameId = id) } }, label = { Text(gameName(id)) })
            }
        }
        if (!GameIds.isGesture(alarm.dismissGameId)) {
            Section(stringResource(R.string.difficulty)) {
                Difficulty.entries.forEach { d ->
                    FilterChip(selected = alarm.difficulty == d, onClick = { vm.edit { it.copy(difficulty = d) } }, label = { Text(difficultyName(d)) })
                }
            }
        }
        Section(stringResource(R.string.snooze_minutes)) {
            listOf(5, 10, 15, 30).forEach { m ->
                FilterChip(selected = alarm.snoozeMinutes == m, onClick = { vm.edit { it.copy(snoozeMinutes = m) } }, label = { Text("$m min") })
            }
        }
        Section(stringResource(R.string.snooze_times)) {
            listOf(3, 5).forEach { n ->
                FilterChip(selected = alarm.snoozeMax == n, onClick = { vm.edit { it.copy(snoozeMax = n) } }, label = { Text("$n") })
            }
        }
        OutlinedButton(
            onClick = {
                pickTone.launch(
                    Intent(RingtoneManager.ACTION_RINGTONE_PICKER)
                        .putExtra(RingtoneManager.EXTRA_RINGTONE_TYPE, RingtoneManager.TYPE_ALARM)
                        .putExtra(RingtoneManager.EXTRA_RINGTONE_SHOW_SILENT, false)
                        .putExtra(RingtoneManager.EXTRA_RINGTONE_SHOW_DEFAULT, true)
                        .putExtra(RingtoneManager.EXTRA_RINGTONE_EXISTING_URI, alarm.ringtone?.let(Uri::parse)),
                )
            },
            Modifier.fillMaxWidth(),
        ) { Text(stringResource(R.string.tone, toneName)) }
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(stringResource(R.string.vibrate), Modifier.weight(1f))
            Switch(checked = alarm.vibrate, onCheckedChange = { v -> vm.edit { it.copy(vibrate = v) } })
        }
        OutlinedTextField(
            value = alarm.label, onValueChange = { v -> vm.edit { it.copy(label = v.take(40)) } },
            label = { Text(stringResource(R.string.label)) }, singleLine = true, modifier = Modifier.fillMaxWidth(),
        )
        Section(stringResource(R.string.group)) {
            FilterChip(selected = alarm.groupId == null, onClick = { vm.edit { it.copy(groupId = null) } }, label = { Text(stringResource(R.string.no_group)) })
            groups.forEach { g ->
                FilterChip(selected = alarm.groupId == g.id, onClick = { vm.edit { it.copy(groupId = g.id) } }, label = { Text(g.name) })
            }
        }
    }
}

@Composable
fun difficultyName(d: Difficulty) = stringResource(
    when (d) {
        Difficulty.EASY -> R.string.difficulty_easy
        Difficulty.NORMAL -> R.string.difficulty_normal
        Difficulty.HARD -> R.string.difficulty_hard
    }
)

@Composable
fun Section(title: String, content: @Composable () -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(title, style = MaterialTheme.typography.titleSmall)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) { content() }
    }
}
