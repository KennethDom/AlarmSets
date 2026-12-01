package com.app.alarmsets.ui.status

import android.content.Intent
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.app.alarmsets.R
import com.app.alarmsets.data.AlarmRepository
import com.app.alarmsets.platform.HealthCheck
import com.app.alarmsets.platform.HealthItem
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import javax.inject.Inject

@HiltViewModel
class StatusViewModel @Inject constructor(
    private val health: HealthCheck,
    private val repository: AlarmRepository,
) : ViewModel() {
    val items = MutableStateFlow<List<HealthItem>>(emptyList())
    val nextAlarm = MutableStateFlow<Long?>(null)

    fun refresh() {
        items.value = health.items()
        nextAlarm.value = health.nextSystemAlarmIsOurs()
    }

    suspend fun createTestAlarm() {
        repository.createTestAlarm()
        refresh()
    }

    suspend fun exportLog() = repository.exportLog()
}

private val timeFormat = DateTimeFormatter.ofPattern("EEE d MMM, HH:mm")

@Composable
fun StatusScreen(modifier: Modifier = Modifier, vm: StatusViewModel = hiltViewModel()) {
    val items by vm.items.collectAsStateWithLifecycle()
    val next by vm.nextAlarm.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var message by androidx.compose.runtime.remember { mutableStateOf<String?>(null) }
    LifecycleResumeEffect(Unit) {
        vm.refresh()
        onPauseOrDispose { }
    }

    LazyColumn(modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        item { Text(stringResource(R.string.status_title), style = MaterialTheme.typography.headlineMedium) }
        items(items, key = { it.key }) { item -> HealthRow(item) { context.startActivity(it) } }
        item {
            val text = next?.let {
                stringResource(R.string.status_next_alarm, timeFormat.withZone(ZoneId.systemDefault()).format(Instant.ofEpochMilli(it)))
            } ?: stringResource(R.string.status_no_alarm)
            Text(text, style = MaterialTheme.typography.bodyLarge)
        }
        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(onClick = { scope.launch { vm.createTestAlarm() } }, Modifier.fillMaxWidth()) {
                    Text(stringResource(R.string.status_test_alarm))
                }
                OutlinedButton(
                    onClick = {
                        scope.launch {
                            val share = Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT, vm.exportLog())
                            context.startActivity(Intent.createChooser(share, null))
                        }
                    },
                    Modifier.fillMaxWidth(),
                ) { Text(stringResource(R.string.status_export_log)) }
            }
        }
    }
}

@Composable
private fun HealthRow(item: HealthItem, open: (Intent) -> Unit) {
    Card(Modifier.fillMaxWidth()) {
        Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(
                    (if (item.ok) "✓ " else "✗ ") + item.title,
                    style = MaterialTheme.typography.titleMedium,
                    color = if (item.ok) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error,
                )
                if (!item.ok) Text(item.problem, style = MaterialTheme.typography.bodyMedium)
            }
            if (!item.ok && item.fix != null) TextButton(onClick = { open(item.fix) }) { Text(stringResource(R.string.fix)) }
        }
    }
}
