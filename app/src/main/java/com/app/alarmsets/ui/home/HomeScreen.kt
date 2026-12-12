package com.app.alarmsets.ui.home

import androidx.compose.ui.graphics.Color
import androidx.compose.foundation.LocalIndication
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import java.time.Duration
import com.app.alarmsets.ui.theme.pressScale
import androidx.compose.material3.ButtonDefaults
import com.app.alarmsets.ui.common.Notice
import com.app.alarmsets.ui.theme.onSage
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.SwitchColors
import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import com.app.alarmsets.ui.common.SmallPill
import com.app.alarmsets.ui.groupwizard.GroupSheet
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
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
import com.app.alarmsets.engine.nextTrigger
import com.app.alarmsets.engine.shouldRing
import com.app.alarmsets.platform.HealthCheck
import com.app.alarmsets.platform.HealthItem
import com.app.alarmsets.ui.common.LineIcons
import com.app.alarmsets.ui.common.daysSummary
import com.app.alarmsets.ui.common.formatTime
import com.app.alarmsets.ui.common.is24Hour
import com.app.alarmsets.ui.common.ScreenTitle
import com.app.alarmsets.ui.common.timeParts
import com.app.alarmsets.ui.common.showNextRing
import com.app.alarmsets.ui.editor.AlarmSheet
import com.app.alarmsets.designs.Design
import com.app.alarmsets.ui.theme.LocalDesign
import com.app.alarmsets.ui.theme.LocalPalette
import androidx.compose.foundation.lazy.itemsIndexed
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.Instant
import java.time.ZoneId
import java.time.ZonedDateTime
import java.time.format.TextStyle
import javax.inject.Inject

@HiltViewModel
class HomeViewModel @Inject constructor(
    private val repository: AlarmRepository,
    private val settings: SettingsRepository,
    private val health: HealthCheck,
) : ViewModel() {
    val home = repository.home.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)
    val volumeDismissed = settings.lowVolumeWarningDismissed.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), true)
    val problems = MutableStateFlow<List<HealthItem>>(emptyList())

    fun refreshHealth() {
        problems.value = health.items().filter { !it.ok }
    }

    suspend fun setGroupEnabled(id: Long, enabled: Boolean) = repository.setGroupEnabled(id, enabled)
    fun setAlarmEnabled(id: Long, enabled: Boolean) = viewModelScope.launch { repository.setAlarmEnabled(id, enabled) }
    fun deleteGroup(id: Long) = viewModelScope.launch { repository.deleteGroup(id) }
    fun skipNext(id: Long) = viewModelScope.launch { repository.skipNext(id) }
    fun moveToGroup(alarmId: Long, groupId: Long) = viewModelScope.launch { repository.moveToGroup(listOf(alarmId), groupId) }
    fun groupTogether(name: String, alarmIds: List<Long>) =
        viewModelScope.launch { repository.groupTogether(name, LineIcons.groupIcons.keys.first(), alarmIds) }
    fun dismissVolumeWarning() = viewModelScope.launch { settings.dismissLowVolumeWarning() }
}

@Composable
fun HomeScreen(
    onNewAlarm: (groupId: Long?) -> Unit,
    onStatus: () -> Unit,
    modifier: Modifier = Modifier,
    vm: HomeViewModel = hiltViewModel(),
) {
    val home by vm.home.collectAsStateWithLifecycle()
    val problems by vm.problems.collectAsStateWithLifecycle()
    val volumeDismissed by vm.volumeDismissed.collectAsStateWithLifecycle()
    val snackbar = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    var conflictList by remember { mutableStateOf<List<Alarm>?>(null) }
    var deleting by remember { mutableStateOf<Pair<Group, Int>?>(null) }
    val expanded = remember { mutableStateMapOf<String, Boolean>() }
    var sheetFor by remember { mutableStateOf<Long?>(null) }
    // Grupo abierto con pulsación larga: sus opciones para todas sus alarmas.
    var groupSheetFor by remember { mutableStateOf<Long?>(null) }
    val drag = remember { DragToGroup() }
    var grouping by remember { mutableStateOf<List<Long>?>(null) }
    // La línea "Siguiente: …" y la hora en salvia se recalculan cada minuto y al volver a la app.
    var now by remember { mutableStateOf(ZonedDateTime.now()) }
    LifecycleResumeEffect(Unit) {
        vm.refreshHealth()
        now = ZonedDateTime.now()
        onPauseOrDispose { }
    }
    LaunchedEffect(Unit) {
        while (true) {
            delay(60_000 - System.currentTimeMillis() % 60_000) // justo al cambiar el minuto
            now = ZonedDateTime.now()
        }
    }

    val context = LocalContext.current
    val resources = context.resources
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

    // Soltar una alarma: sobre un grupo entra en él; sobre otra alarma pide el nombre del grupo nuevo.
    // Si ya hay una alarma a esa hora ahí, avisa y la alarma vuelve a su lugar.
    val onDrop: (Long, String) -> Unit = drop@{ id, target ->
        val data = home ?: return@drop
        val alarm = data.ungrouped.firstOrNull { it.id == id } ?: return@drop
        val sameTime = { other: Alarm -> other.hour == alarm.hour && other.minute == alarm.minute }
        val into = data.groups.firstOrNull { "g${it.group.id}" == target }
        val other = data.ungrouped.firstOrNull { "a${it.id}" == target }
        when {
            into != null && into.alarms.any(sameTime) -> Notice.text.value = resources.getString(R.string.drop_same_time)
            into != null -> {
                vm.moveToGroup(id, into.group.id)
                Notice.text.value = resources.getString(R.string.moved_to_group, into.group.name)
            }
            other != null && sameTime(other) -> Notice.text.value = resources.getString(R.string.drop_same_time)
            other != null -> grouping = listOf(other.id, id)
        }
    }

    val wide = LocalDesign.current == Design.WIDE
    val plain = LocalDesign.current == Design.PLAIN
    Box(modifier.fillMaxSize()) {
        val data = home ?: return@Box
        LazyColumn(
            Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 16.dp),
            // Amplio: las alarmas sin grupo van pegadas en una sola tarjeta; cada pieza pone su propio espacio.
            verticalArrangement = Arrangement.spacedBy(if (wide || plain) 0.dp else 10.dp),
        ) {
            item {
                when {
                    wide -> WideHero(data, now)
                    plain -> PlainTitle()
                    else -> ScreenTitle(stringResource(R.string.alarms))
                }
            }
            val shown = problems.filter { it.key != "volume" || !volumeDismissed }
            if (shown.isNotEmpty()) item { ProblemsCard(shown, onStatus, vm::dismissVolumeWarning) }
            if (data.groups.isEmpty() && data.ungrouped.isEmpty()) item { EmptyHint() }

            val skip: (Alarm) -> Unit = { alarm ->
                vm.skipNext(alarm.id)
                // El aviso dice cuándo vuelve a sonar, ya sin la descartada (pospuesta: la hora normal).
                if (alarm.id in data.snoozedUntil) context.showNextRing(alarm)
                else nextTrigger(alarm, ZonedDateTime.now())?.let { context.showNextRing(alarm.copy(skipUntil = it.toEpochMilli())) }
            }
            val skipById: (Long) -> Unit = { id -> data.groups.firstNotNullOfOrNull { g -> g.alarms.firstOrNull { it.id == id } }?.let(skip) }
            for ((group, alarms) in data.groups) {
                val key = "g${group.id}"
                item(key = key) {
                    val onToggleAlarm: (Long, Boolean) -> Unit = { id, on ->
                        vm.setAlarmEnabled(id, on)
                        if (on && group.enabled) alarms.firstOrNull { it.id == id }?.let(context::showNextRing)
                    }
                    if (plain) DragSlot(drag, key, alarmId = null, onDrop) {
                        // Liso: abierto de entrada, como Amplio; tocar el encabezado lo pliega.
                        val open = expanded[key] != false
                        PlainGroup(
                            group, alarms, LineIcons.group(group.icon), now, data.snoozedUntil, open, onExpand = { expanded[key] = !open },
                            onToggle = { onToggleGroup(group, it) },
                            onAdd = { onNewAlarm(group.id) }, onEdit = { sheetFor = it }, onToggleAlarm = onToggleAlarm, onSkip = skipById,
                            onDelete = { deleting = group to alarms.size }, onOptions = { groupSheetFor = group.id },
                        )
                    } else if (wide) DragSlot(drag, key, alarmId = null, onDrop) {
                        // Amplio: abierto de entrada, como el reloj del teléfono.
                        val open = expanded[key] != false
                        WideGroup(
                            group, alarms, LineIcons.group(group.icon), open, onExpand = { expanded[key] = !open },
                            onToggle = { onToggleGroup(group, it) }, onAdd = { onNewAlarm(group.id) }, onEdit = { sheetFor = it },
                            onToggleAlarm = onToggleAlarm, onSkip = skipById, onDelete = { deleting = group to alarms.size }, onOptions = { groupSheetFor = group.id },
                            now = now, snoozed = data.snoozedUntil,
                        )
                    } else DragSlot(drag, key, alarmId = null, onDrop) {
                        GroupCard(
                            icon = LineIcons.group(group.icon), name = group.name, alarms = alarms, group = group, now = now, snoozed = data.snoozedUntil,
                            expanded = expanded[key] == true, onExpand = { expanded[key] = expanded[key] != true },
                            onToggle = { onToggleGroup(group, it) },
                            onAdd = { onNewAlarm(group.id) }, onEdit = { sheetFor = it },
                            onToggleAlarm = onToggleAlarm, onSkip = skipById,
                            onDelete = { deleting = group to alarms.size },
                            onOptions = { groupSheetFor = group.id },
                        )
                    }
                }
            }
            // Liso: si hay grupos, las sueltas van bajo su propio encabezado, como una sección más.
            if (plain && data.groups.isNotEmpty() && data.ungrouped.isNotEmpty()) item { PlainSectionHeader(stringResource(R.string.no_group)) }
            // Sin grupo: cada alarma es su propia tarjeta (decisión del autor, 2026-12-03). Toda alarma se edita en la misma hoja
            itemsIndexed(data.ungrouped, key = { _, it -> "a${it.id}" }) { i, alarm ->
                val onToggle: (Boolean) -> Unit = { on ->
                    vm.setAlarmEnabled(alarm.id, on)
                    if (on) context.showNextRing(alarm)
                }
                val onSkip = { skip(alarm) }
                DragSlot(drag, "a${alarm.id}", alarm.id, onDrop) {
                    if (plain) {
                        PlainAlarmRow(alarm, alarm.enabled, now, data.snoozedUntil, onClick = { sheetFor = alarm.id }, onToggle = onToggle, onSkip = onSkip)
                    } else if (wide) {
                        WideUngroupedRow(
                            alarm, now, data.snoozedUntil, first = i == 0, last = i == data.ungrouped.lastIndex,
                            onClick = { sheetFor = alarm.id }, onToggle = onToggle, onSkip = onSkip,
                        )
                    } else {
                        AlarmCard(alarm, now, data.snoozedUntil, onClick = { sheetFor = alarm.id }, onToggle = onToggle, onSkip = onSkip)
                    }
                }
            }
        }
        SnackbarHost(snackbar, Modifier.align(Alignment.BottomCenter))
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

    sheetFor?.let { AlarmSheet(it, onClose = { sheetFor = null }) }
    groupSheetFor?.let { id ->
        GroupSheet(id, onClose = { groupSheetFor = null })
    }

    grouping?.let { ids ->
        NewGroupDialog(onCreate = { name -> vm.groupTogether(name, ids); grouping = null }, onDismiss = { grouping = null })
    }

    deleting?.let { (group, count) ->
        DeleteGroupDialog(group.name, count, onConfirm = { vm.deleteGroup(group.id); deleting = null }, onDismiss = { deleting = null })
    }
}

/**
 * Tarjeta de un grupo: ícono, nombre, días y número de alarmas, hasta 3 horas y la línea de estado.
 * Al tocarla se abre la lista de sus alarmas.
 */
@Composable
private fun GroupCard(
    icon: ImageVector, name: String, alarms: List<Alarm>, group: Group?, now: ZonedDateTime, snoozed: Map<Long, Long>,
    expanded: Boolean, onExpand: () -> Unit, onToggle: ((Boolean) -> Unit)?,
    onAdd: () -> Unit, onEdit: (Long) -> Unit, onToggleAlarm: (Long, Boolean) -> Unit, onSkip: (Long) -> Unit, onDelete: (() -> Unit)?,
    onOptions: () -> Unit,
) {
    val is24 = is24Hour()
    val off = group?.enabled == false
    // Las horas van en el orden en que sonarán: la primera es la siguiente (en salvia); al sonar se va al final.
    val upcoming = alarms.filter { shouldRing(it, group) }.mapNotNull { a -> nextRing(a, now, snoozed)?.let { a to it } }.sortedBy { it.second }
    val next = upcoming.firstOrNull()
    val chips = upcoming.map { it.first } + alarms.filter { a -> upcoming.none { it.first.id == a.id } }
    val sameDays = alarms.map { it.days }.distinct().singleOrNull()
    val subtitle = listOfNotNull(
        sameDays?.let { daysSummary(it) } ?: stringResource(R.string.days_various).takeIf { alarms.isNotEmpty() },
        pluralStringResource(R.plurals.alarm_count, alarms.size, alarms.size),
    ).joinToString("  ")

    // Prendido: fondo salvia como las alarmas solas; todo lo de adentro toma la paleta sobre salvia.
    val base = LocalPalette.current
    val sage = group?.enabled == true
    CompositionLocalProvider(
        LocalPalette provides if (sage) base.onSage() else base,
        LocalContentColor provides if (sage) base.onAccent else LocalContentColor.current,
    ) {
        val p = LocalPalette.current
        // Se hunde mientras se presiona la tarjeta misma; una alarma de adentro se queda con el toque y el grupo no salta.
        val press = remember { MutableInteractionSource() }
        val pressed by press.collectIsPressedAsState()
        val pop by animateFloatAsState(
            if (pressed) 0.95f else 1f,
            if (pressed) tween(90) else spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMedium),
            label = "groupPress",
        )
        Column(
            Modifier
                .fillMaxWidth()
                .graphicsLayer { scaleX = pop; scaleY = pop }
                .clip(RoundedCornerShape(18.dp))
                .background(p.card)
                // Sin pressScale: también reacciona al tocar una alarma de adentro y saltaba todo el grupo.
                .combinedClickable(press, LocalIndication.current, onClick = onExpand, onLongClick = onOptions)
                .padding(14.dp)
                .animateContentSize(),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    Modifier.size(40.dp).alpha(if (off) 0.45f else 1f).background(p.raised, RoundedCornerShape(12.dp)),
                    contentAlignment = Alignment.Center,
                ) { Icon(icon, null, Modifier.size(20.dp)) }
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f).alpha(if (off) 0.45f else 1f)) {
                    Text(name, style = MaterialTheme.typography.titleMedium)
                    Text(subtitle, color = p.sub, fontSize = 12.sp)
                }
                if (onToggle != null && group != null) Switch(checked = group.enabled, onCheckedChange = onToggle, colors = paletteSwitch())
            }
            if (alarms.isNotEmpty() && !expanded) {
                FlowRow(
                    Modifier.padding(top = 12.dp).alpha(if (off) 0.45f else 1f),
                    horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    chips.take(3).forEach { a ->
                        val isNext = a.id == next?.first?.id
                        Text(
                            formatTime(a.hour, a.minute, is24),
                            Modifier
                                .border(1.dp, if (isNext) p.accent else p.divider, RoundedCornerShape(10.dp))
                                .background(if (isNext) p.raised else p.card, RoundedCornerShape(10.dp))
                                .padding(horizontal = 8.dp, vertical = 5.dp),
                            fontSize = 13.sp,
                        )
                    }
                    if (alarms.size > 3) {
                        Text(
                            "+${alarms.size - 3}",
                            Modifier.border(1.dp, p.divider, RoundedCornerShape(10.dp)).padding(horizontal = 8.dp, vertical = 5.dp),
                            fontSize = 13.sp,
                        )
                    }
                }
            }
            if (group != null) {
                val status = when {
                    off -> stringResource(R.string.group_status_off)
                    next == null -> stringResource(R.string.group_status_none)
                    else -> nextLine(next.second, now, is24)
                }
                Text(status, Modifier.padding(top = 10.dp), color = if (off) p.muted else p.accent, fontSize = 12.sp)
            }
            if (expanded) {
                Column(Modifier.padding(top = 8.dp)) {
                    alarms.forEach { a ->
                        val canSkip = !off && canSkip(a, now, if (a.enabled) nextRing(a, now, snoozed) else null)
                        AlarmLine(a, groupOff = off, onClick = { onEdit(a.id) }, onToggle = { onToggleAlarm(a.id, it) }, onSkip = { onSkip(a.id) }.takeIf { canSkip })
                    }
                    Row(Modifier.padding(top = 8.dp)) {
                        if (onDelete != null) SmallPill(stringResource(R.string.delete_group), if (sage) p.text else MaterialTheme.colorScheme.error, onDelete)
                        Spacer(Modifier.weight(1f))
                        SmallPill(stringResource(R.string.add_alarm), p.accent, onAdd)
                    }
                }
            }
        }
    }
}

/** Una alarma sin grupo, como en el reloj del teléfono: días (o hoy/mañana) y nombre, y la hora grande con su interruptor. */
@Composable
private fun AlarmCard(
    alarm: Alarm, now: ZonedDateTime, snoozed: Map<Long, Long>,
    onClick: () -> Unit, onToggle: (Boolean) -> Unit, onSkip: () -> Unit,
) {
    val p = LocalPalette.current
    val is24 = is24Hour()
    val (time, amPm) = timeParts(alarm.hour, alarm.minute, is24)
    val next = if (alarm.enabled) nextRing(alarm, now, snoozed) else null
    // Prendida: fondo salvia y letra clara, como el reloj del teléfono.
    val on = alarm.enabled
    val fg = if (on) p.onAccent else p.text
    val sub = if (on) p.onAccent.copy(alpha = 0.8f) else p.sub
    val days = if (alarm.days != 0) daysSummary(alarm.days) else onceText(next, now)
    val canSkip = canSkip(alarm, now, next)
    Column(
        Modifier
            .fillMaxWidth()
            .pressScale()
            .clip(RoundedCornerShape(18.dp))
            .background(if (on) p.accent else p.card)
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 14.dp),
    ) {
        // "Descartar" va a la altura de los días; la fila guarda su alto aunque no esté, así la tarjeta no cambia de tamaño.
        Row(Modifier.heightIn(min = ButtonDefaults.MinHeight), verticalAlignment = Alignment.CenterVertically) {
            Text(listOfNotNull(days, alarm.label.ifEmpty { null }).joinToString("  "), Modifier.weight(1f), color = sub, fontSize = 13.sp)
            if (canSkip) SmallPill(stringResource(R.string.skip), fg, onSkip, container = Color.Transparent)
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                buildAnnotatedString {
                    append(time)
                    if (amPm != null) withStyle(SpanStyle(fontSize = 16.sp, color = sub)) { append(" $amPm") }
                },
                Modifier.weight(1f).alpha(if (on) 1f else 0.5f),
                color = fg,
                fontSize = 40.sp,
            )
            Switch(
                checked = on, onCheckedChange = onToggle,
                colors = SwitchDefaults.colors(checkedTrackColor = p.sageSwitchOn, checkedThumbColor = p.accent, checkedBorderColor = p.sageSwitchOn),
            )
        }
    }
}

private val SKIP_WINDOW = Duration.ofHours(24)

/** "Descartar" la que viene en las próximas 24 horas (solo las que se repiten); ya descartada, el botón se va. */
internal fun canSkip(alarm: Alarm, now: ZonedDateTime, next: Instant?): Boolean {
    val skipped = alarm.enabled && alarm.skipUntil > now.toInstant().toEpochMilli()
    return alarm.enabled && alarm.days != 0 && !skipped && next != null && Duration.between(now.toInstant(), next) <= SKIP_WINDOW
}

/** Alarma de una vez: "Hoy", "Mañana" o "Sin programar". */
@Composable
internal fun onceText(next: Instant?, now: ZonedDateTime): String = when (next?.let { daysFrom(now, it) }) {
    null -> stringResource(R.string.once_unscheduled)
    0L -> stringResource(R.string.once_today)
    else -> stringResource(R.string.once_tomorrow)
}

/** Lo mismo que programa el reconciliador: la hora normal o la pospuesta, la que llegue antes. */
internal fun nextRing(alarm: Alarm, now: ZonedDateTime, snoozed: Map<Long, Long>): Instant? =
    listOfNotNull(nextTrigger(alarm, now), snoozed[alarm.id]?.let(Instant::ofEpochMilli)).minOrNull()

/** Días de calendario de [now] a [at]: 0 hoy, 1 mañana. */
internal fun daysFrom(now: ZonedDateTime, at: Instant): Long =
    at.atZone(ZoneId.systemDefault()).toLocalDate().toEpochDay() - now.toLocalDate().toEpochDay()

/** "Siguiente: hoy a las 6:30 a. m.", "mañana a las…" o "el lunes a las…". */
@Composable
private fun nextLine(at: Instant, now: ZonedDateTime, is24: Boolean): String {
    val t = at.atZone(ZoneId.systemDefault())
    val time = formatTime(t.hour, t.minute, is24)
    return when (daysFrom(now, at)) {
        0L -> stringResource(R.string.next_today, time)
        1L -> stringResource(R.string.next_tomorrow, time)
        else -> stringResource(R.string.next_on_day, t.dayOfWeek.getDisplayName(TextStyle.FULL, LocalConfiguration.current.locales[0]), time)
    }
}

@Composable
private fun AlarmLine(alarm: Alarm, groupOff: Boolean, onClick: () -> Unit, onToggle: (Boolean) -> Unit, onSkip: (() -> Unit)?) {
    val p = LocalPalette.current
    val willRing = alarm.enabled && !groupOff
    Column {
        HorizontalDivider(color = p.divider)
        // Como las alarmas sin grupo: días y "Descartar" arriba, hora e interruptor abajo; la línea de arriba guarda su alto aunque no haya "Descartar"
        Column(Modifier.fillMaxWidth().pressScale().clip(RoundedCornerShape(14.dp)).clickable(onClick = onClick).padding(vertical = 4.dp)) {
            val faded = Modifier.alpha(if (willRing) 1f else 0.5f)
            Row(Modifier.heightIn(min = 36.dp), verticalAlignment = Alignment.CenterVertically) {
                val detail = listOfNotNull(daysSummary(alarm.days), alarm.label.ifEmpty { null }).joinToString("  ")
                Text(detail, faded.weight(1f), color = p.sub, fontSize = 12.sp)
                if (onSkip != null) SmallPill(stringResource(R.string.skip), p.accent, onSkip, container = Color.Transparent)
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(formatTime(alarm.hour, alarm.minute, is24Hour()), faded.weight(1f), fontSize = 22.sp)
                Switch(checked = alarm.enabled, onCheckedChange = onToggle, colors = paletteSwitch())
            }
            if (groupOff && alarm.enabled) Text(stringResource(R.string.group_off), color = p.muted, fontSize = 12.sp)
        }
    }
}

/** Interruptor con los colores de la paleta actual, para que se vea también sobre salvia. */
@Composable
internal fun paletteSwitch(): SwitchColors {
    val p = LocalPalette.current
    return SwitchDefaults.colors(
        checkedTrackColor = p.switchOn, checkedThumbColor = p.onAccent, checkedBorderColor = p.switchOn,
        uncheckedTrackColor = p.raised, uncheckedThumbColor = p.outline, uncheckedBorderColor = p.outline,
    )
}

@Composable
private fun ProblemsCard(problems: List<HealthItem>, onFix: () -> Unit, onDismissVolume: () -> Unit) {
    Column(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp)).background(MaterialTheme.colorScheme.errorContainer).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        val on = MaterialTheme.colorScheme.onErrorContainer
        problems.forEach { Text("• ${it.problem}", color = on, style = MaterialTheme.typography.bodyMedium) }
        Row {
            TextButton(onClick = onFix) { Text(stringResource(R.string.fix), color = on) }
            if (problems.any { it.key == "volume" }) {
                TextButton(onClick = onDismissVolume) { Text(stringResource(R.string.dont_warn_volume), color = on) }
            }
        }
    }
}

@Composable
private fun EmptyHint() {
    Text(stringResource(R.string.home_empty), Modifier.padding(vertical = 32.dp), color = LocalPalette.current.sub, style = MaterialTheme.typography.bodyLarge)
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
