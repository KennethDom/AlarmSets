package com.app.alarmsets.ui.status

import com.app.alarmsets.platform.openSettings
import android.content.Intent
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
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
import com.app.alarmsets.platform.HealthCheck
import com.app.alarmsets.platform.HealthItem
import com.app.alarmsets.ui.common.ScreenTitle
import com.app.alarmsets.ui.theme.LocalPalette
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import javax.inject.Inject

@HiltViewModel
class StatusViewModel @Inject constructor(
    private val health: HealthCheck,
) : ViewModel() {
    val items = MutableStateFlow<List<HealthItem>>(emptyList())
    val nextAlarm = MutableStateFlow<Long?>(null)

    fun refresh() {
        items.value = health.items()
        nextAlarm.value = health.nextSystemAlarmIsOurs()
    }
}

private val timeFormat = DateTimeFormatter.ofPattern("EEE d MMM, HH:mm")

@Composable
fun StatusScreen(onBack: () -> Unit, modifier: Modifier = Modifier, vm: StatusViewModel = hiltViewModel()) {
    val items by vm.items.collectAsStateWithLifecycle()
    val next by vm.nextAlarm.collectAsStateWithLifecycle()
    val context = LocalContext.current
    LifecycleResumeEffect(Unit) {
        vm.refresh()
        onPauseOrDispose { }
    }

    LazyColumn(modifier.padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        item { ScreenTitle(stringResource(R.string.status_title), onBack = onBack) }
        items(items, key = { it.key }) { item -> HealthRow(item) { context.openSettings(it) } }
        item {
            val text = next?.let {
                stringResource(R.string.status_next_alarm, timeFormat.withZone(ZoneId.systemDefault()).format(Instant.ofEpochMilli(it)))
            } ?: stringResource(R.string.status_no_alarm)
            Text(text, style = MaterialTheme.typography.bodyLarge)
        }
    }
}

@Composable
private fun HealthRow(item: HealthItem, open: (Intent) -> Unit) {
    Card(Modifier.fillMaxWidth(), shape = RoundedCornerShape(18.dp), colors = CardDefaults.cardColors(containerColor = LocalPalette.current.card)) {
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
