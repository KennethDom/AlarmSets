package com.app.alarmsets.ui.home

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import com.app.alarmsets.R
import com.app.alarmsets.data.AlarmRepository
import com.app.alarmsets.data.SettingsRepository
import com.app.alarmsets.engine.model.Alarm
import com.app.alarmsets.engine.model.Group
import com.app.alarmsets.platform.HealthCheck
import com.app.alarmsets.platform.HealthItem
import com.app.alarmsets.ui.common.daysSummary
import com.app.alarmsets.ui.common.formatTime
import com.app.alarmsets.ui.common.is24Hour
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class HomeViewModel @Inject constructor(
    private val repository: AlarmRepository,
    private val settings: SettingsRepository,
    private val health: HealthCheck,
) : ViewModel() {
    val home = repository.home.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)
    val nextAlarmAt = repository.nextAlarmAt.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)
    val volumeDismissed = settings.lowVolumeWarningDismissed.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), true)
    val problems = MutableStateFlow<List<HealthItem>>(emptyList())

    fun refreshHealth() {
        problems.value = health.items().filter { !it.ok }
    }

    suspend fun setGroupEnabled(id: Long, enabled: Boolean) = repository.setGroupEnabled(id, enabled)
    fun setAlarmEnabled(id: Long, enabled: Boolean) = viewModelScope.launch { repository.setAlarmEnabled(id, enabled) }
    fun deleteGroup(id: Long) = viewModelScope.launch { repository.deleteGroup(id) }
    fun dismissVolumeWarning() = viewModelScope.launch { settings.dismissLowVolumeWarning() }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    onNewAlarm: (groupId: Long?) -> Unit,
    onEditAlarm: (Long) -> Unit,
    onNewGroup: () -> Unit,
    onStatus: () -> Unit,
    vm: HomeViewModel = hiltViewModel(),
) {
    val home by vm.home.collectAsStateWithLifecycle()
    val next by vm.nextAlarmAt.collectAsStateWithLifecycle()
    val problems by vm.problems.collectAsStateWithLifecycle()
    val volumeDismissed by vm.volumeDismissed.collectAsStateWithLifecycle()
    val snackbar = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    var conflictList by remember { mutableStateOf<List<Alarm>?>(null) }
    var deleting by remember { mutableStateOf<Pair<Group, Int>?>(null) }
    var fabMenu by remember { mutableStateOf(false) }
    val collapsed = remember { mutableStateMapOf<Long, Boolean>() }
    LifecycleResumeEffect(Unit) {
        vm.refreshHealth()
        onPauseOrDispose { }
    }

    val resources = androidx.compose.ui.platform.LocalContext.current.resources
    val see = stringResource(R.string.see)
    val onToggleGroup: (Group, Boolean) -> Unit = { group, enabled ->
        scope.launch {
            val found = vm.setGroupEnabled(group.id, enabled)
            if (found.isNotEmpty()) {
                val result = snackbar.showSnackbar(resources.getQuantityString(R.plurals.group_conflicts_snackbar, found.size, found.size, group.name), actionLabel = see, duration = SnackbarDuration.Long)
                if (result == SnackbarResult.ActionPerformed) conflictList = found
            }
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.app_name)) },
                actions = {
                    IconButton(onClick = onStatus) { Icon(Icons.Filled.Info, stringResource(R.string.status_title)) }
                },
            )
        },
        snackbarHost = { SnackbarHost(snackbar) },
        floatingActionButton = {
            Box {
                ExtendedFloatingActionButton(
                    onClick = { fabMenu = true },
                    icon = { Icon(Icons.Filled.Add, null) },
                    text = { Text(stringResource(R.string.new_item)) },
                )
                DropdownMenu(expanded = fabMenu, onDismissRequest = { fabMenu = false }) {
                    DropdownMenuItem(text = { Text(stringResource(R.string.new_group)) }, onClick = { fabMenu = false; onNewGroup() })
                    DropdownMenuItem(text = { Text(stringResource(R.string.new_ungrouped_alarm)) }, onClick = { fabMenu = false; onNewAlarm(null) })
                }
            }
        },
    ) { padding ->
        val data = home ?: return@Scaffold
        LazyColumn(
            Modifier.fillMaxSize().padding(padding),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 96.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            item { NextAlarmBanner(next) }
            val shown = problems.filter { it.key != "volume" || !volumeDismissed }
            if (shown.isNotEmpty()) item { ProblemsCard(shown, onStatus, vm::dismissVolumeWarning) }
            if (data.groups.isEmpty() && data.ungrouped.isEmpty()) item { EmptyHint() }

            for ((group, alarms) in data.groups) {
                val isCollapsed = collapsed[group.id] == true
                item(key = "g${group.id}") {
                    GroupHeader(
                        group, alarms.size, isCollapsed,
                        onToggleCollapse = { collapsed[group.id] = !isCollapsed },
                        onToggle = { onToggleGroup(group, it) },
                        onAdd = { onNewAlarm(group.id) },
                        onDelete = { deleting = group to alarms.size },
                    )
                }
                if (!isCollapsed) items(alarms, key = { "a${it.id}" }) { alarm ->
                    AlarmRow(alarm, groupOff = !group.enabled, onClick = { onEditAlarm(alarm.id) }, onToggle = { vm.setAlarmEnabled(alarm.id, it) })
                }
            }
            if (data.ungrouped.isNotEmpty()) {
                item(key = "ungrouped") {
                    Row(Modifier.fillMaxWidth().padding(top = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                        Text(stringResource(R.string.no_group), Modifier.weight(1f), style = MaterialTheme.typography.titleLarge)
                        IconButton(onClick = { onNewAlarm(null) }) { Icon(Icons.Filled.Add, stringResource(R.string.add_alarm)) }
                    }
                }
                items(data.ungrouped, key = { "a${it.id}" }) { alarm ->
                    AlarmRow(alarm, groupOff = false, onClick = { onEditAlarm(alarm.id) }, onToggle = { vm.setAlarmEnabled(alarm.id, it) })
                }
            }
        }
    }

    conflictList?.let { list ->
        val is24 = is24Hour()
        val groups = home?.groups?.associate { it.group.id to it.group.name }.orEmpty()
        val noGroup = stringResource(R.string.no_group)
        AlertDialog(
            onDismissRequest = { conflictList = null },
            confirmButton = { TextButton(onClick = { conflictList = null }) { Text(stringResource(R.string.ok)) } },
            title = { Text(stringResource(R.string.conflicts_title)) },
            text = { Text(list.joinToString("\n") { "${formatTime(it.hour, it.minute, is24)} · ${it.groupId?.let(groups::get) ?: noGroup}" }) },
        )
    }

    deleting?.let { (group, count) ->
        DeleteGroupDialog(group.name, count, onConfirm = { vm.deleteGroup(group.id); deleting = null }, onDismiss = { deleting = null })
    }
}

@Composable
private fun NextAlarmBanner(next: Long?) {
    var now by remember { mutableStateOf(System.currentTimeMillis()) }
    LaunchedEffect(Unit) {
        while (true) {
            delay(30_000)
            now = System.currentTimeMillis()
        }
    }
    Card(Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)) {
        val text = if (next == null) {
            stringResource(R.string.next_alarm_none)
        } else {
            val minutes = ((next - now + 59_999) / 60_000).coerceAtLeast(0)
            if (minutes < 60) stringResource(R.string.next_alarm_in_min, minutes)
            else stringResource(R.string.next_alarm_in, minutes / 60, minutes % 60)
        }
        Text(text, Modifier.padding(16.dp), style = MaterialTheme.typography.titleMedium)
    }
}

@Composable
private fun ProblemsCard(problems: List<HealthItem>, onFix: () -> Unit, onDismissVolume: () -> Unit) {
    Card(Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer)) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            problems.forEach { Text("• ${it.problem}", style = MaterialTheme.typography.bodyMedium) }
            Row {
                TextButton(onClick = onFix) { Text(stringResource(R.string.fix)) }
                if (problems.any { it.key == "volume" }) {
                    TextButton(onClick = onDismissVolume) { Text(stringResource(R.string.dont_warn_volume)) }
                }
            }
        }
    }
}

@Composable
private fun EmptyHint() {
    Text(stringResource(R.string.home_empty), Modifier.padding(vertical = 32.dp), style = MaterialTheme.typography.bodyLarge)
}

@Composable
private fun GroupHeader(
    group: Group, count: Int, collapsed: Boolean,
    onToggleCollapse: () -> Unit, onToggle: (Boolean) -> Unit, onAdd: () -> Unit, onDelete: () -> Unit,
) {
    Row(
        Modifier.fillMaxWidth().clickable(onClick = onToggleCollapse).padding(top = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(if (collapsed) Icons.Filled.KeyboardArrowDown else Icons.Filled.KeyboardArrowUp, null)
        Spacer(Modifier.width(8.dp))
        Column(Modifier.weight(1f)) {
            Text(group.name, style = MaterialTheme.typography.titleLarge)
            Text(pluralStringResource(R.plurals.alarm_count, count, count), style = MaterialTheme.typography.bodySmall)
        }
        IconButton(onClick = onDelete) { Icon(Icons.Filled.Delete, stringResource(R.string.delete_group)) }
        IconButton(onClick = onAdd) { Icon(Icons.Filled.Add, stringResource(R.string.add_alarm_to, group.name)) }
        Switch(checked = group.enabled, onCheckedChange = onToggle)
    }
}

@Composable
private fun AlarmRow(alarm: Alarm, groupOff: Boolean, onClick: () -> Unit, onToggle: (Boolean) -> Unit) {
    val willRing = alarm.enabled && !groupOff
    Card(Modifier.fillMaxWidth().clickable(onClick = onClick)) {
        Row(Modifier.padding(16.dp).alpha(if (willRing) 1f else 0.5f), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(formatTime(alarm.hour, alarm.minute, is24Hour()), style = MaterialTheme.typography.headlineMedium)
                val detail = listOfNotNull(daysSummary(alarm.days), alarm.label.ifEmpty { null }).joinToString(" · ")
                Text(detail, style = MaterialTheme.typography.bodyMedium)
                if (groupOff && alarm.enabled) {
                    Text(stringResource(R.string.group_off), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
                }
            }
            Switch(checked = alarm.enabled, onCheckedChange = onToggle)
        }
    }
}

@Composable
fun DeleteGroupDialog(name: String, count: Int, onConfirm: () -> Unit, onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.delete_group_title)) },
        text = { Text(pluralStringResource(R.plurals.delete_group_text, count, name, count)) },
        confirmButton = { TextButton(onClick = onConfirm) { Text(stringResource(R.string.delete)) } },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) } },
    )
}
