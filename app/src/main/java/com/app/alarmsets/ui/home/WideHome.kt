package com.app.alarmsets.ui.home

import androidx.compose.ui.graphics.Color
import android.text.format.DateFormat
import com.app.alarmsets.ui.theme.pressScale
import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import com.app.alarmsets.ui.common.SmallPill
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.app.alarmsets.R
import com.app.alarmsets.data.HomeData
import com.app.alarmsets.engine.model.Alarm
import com.app.alarmsets.engine.model.Group
import com.app.alarmsets.engine.shouldRing
import com.app.alarmsets.ui.common.dayLetters
import com.app.alarmsets.ui.common.daysSummary
import com.app.alarmsets.ui.common.formatTime
import com.app.alarmsets.ui.common.heroIn
import com.app.alarmsets.ui.common.is24Hour
import com.app.alarmsets.ui.common.timeParts
import com.app.alarmsets.ui.theme.LocalPalette
import java.time.Duration
import java.time.ZoneId
import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter

private val CARD = RoundedCornerShape(28.dp)
private val CARD_TOP = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
private val CARD_BOTTOM = RoundedCornerShape(bottomStart = 28.dp, bottomEnd = 28.dp)

/** Diseño Amplio: arriba, con mucho aire, cuánto falta para la próxima alarma y cuándo es. */
@Composable
internal fun WideHero(data: HomeData, now: ZonedDateTime) {
    val p = LocalPalette.current
    val res = LocalContext.current.resources
    val locale = LocalConfiguration.current.locales[0]
    val candidates = data.groups.flatMap { (g, alarms) -> alarms.filter { shouldRing(it, g) } } + data.ungrouped.filter { shouldRing(it, null) }
    val next = candidates.mapNotNull { nextRing(it, now, data.snoozedUntil) }.minOrNull()
    Column(Modifier.fillMaxWidth().padding(top = 64.dp, bottom = 48.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        val title = next?.let { heroIn(res, Duration.between(now.toInstant(), it), daysFrom(now, it)) } ?: stringResource(R.string.hero_none)
        Text(title, style = MaterialTheme.typography.headlineMedium.copy(fontSize = 30.sp, lineHeight = 36.sp), textAlign = TextAlign.Center)
        if (next != null) {
            val at = next.atZone(ZoneId.systemDefault())
            val date = DateTimeFormatter.ofPattern(DateFormat.getBestDateTimePattern(locale, "EEEdMMM"), locale).format(at)
            Text("$date, ${formatTime(at.hour, at.minute, is24Hour())}", Modifier.padding(top = 6.dp), color = p.sub, fontSize = 14.sp)
        }
    }
}

/** Diseño Amplio: el grupo es una píldora (ícono, nombre, cuántas suenan, interruptor) y debajo una sola tarjeta con sus alarmas. */
@Composable
internal fun WideGroup(
    group: Group, alarms: List<Alarm>, icon: ImageVector, expanded: Boolean, onExpand: () -> Unit, onToggle: (Boolean) -> Unit,
    onAdd: () -> Unit, onEdit: (Long) -> Unit, onToggleAlarm: (Long, Boolean) -> Unit, onSkip: (Long) -> Unit, onDelete: () -> Unit,
    onOptions: () -> Unit, now: ZonedDateTime, snoozed: Map<Long, Long>,
) {
    val p = LocalPalette.current
    val on = group.enabled
    Column(Modifier.fillMaxWidth().padding(bottom = 16.dp).animateContentSize()) {
        Row(
            // Abierto, la píldora y sus alarmas forman un solo bloque: arriba redondo, abajo la tarjeta.
            Modifier.fillMaxWidth().pressScale().clip(if (expanded) CARD_TOP else CircleShape).background(p.card).combinedClickable(onClick = onExpand, onLongClick = onOptions).padding(start = 10.dp, end = 14.dp, top = 8.dp, bottom = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(Modifier.size(42.dp).background(if (on) p.accent else p.raised, CircleShape), contentAlignment = Alignment.Center) {
                Icon(icon, null, Modifier.size(22.dp), tint = if (on) p.onAccent else p.sub)
            }
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(group.name, color = if (on) p.accent else p.sub, style = MaterialTheme.typography.titleMedium)
                Text(stringResource(R.string.group_active, alarms.count { it.enabled }, alarms.size), color = p.sub, fontSize = 12.sp)
            }
            Switch(checked = on, onCheckedChange = onToggle, colors = paletteSwitch())
        }
        if (expanded) {
            Column(Modifier.fillMaxWidth().clip(CARD_BOTTOM).background(p.card)) {
                HorizontalDivider(Modifier.padding(horizontal = 18.dp), color = p.divider)
                alarms.forEachIndexed { i, a ->
                    if (i > 0) HorizontalDivider(Modifier.padding(horizontal = 18.dp), color = p.divider)
                    WideAlarmRow(a, willRing = a.enabled && on, detail = daysOrOnce(a), onClick = { onEdit(a.id) }, onToggle = { onToggleAlarm(a.id, it) }) {
                        if (on && canSkip(a, now, if (a.enabled) nextRing(a, now, snoozed) else null)) {
                            SmallPill(stringResource(R.string.skip), p.accent, { onSkip(a.id) }, container = Color.Transparent)
                        }
                    }
                }
                if (alarms.isNotEmpty()) HorizontalDivider(Modifier.padding(horizontal = 18.dp), color = p.divider)
                Row(Modifier.padding(horizontal = 14.dp, vertical = 12.dp)) {
                    SmallPill(stringResource(R.string.delete_group), MaterialTheme.colorScheme.error, onDelete)
                    Spacer(Modifier.weight(1f))
                    SmallPill(stringResource(R.string.add_alarm), p.accent, onAdd)
                }
            }
        }
    }
}

/** Diseño Amplio: las alarmas sin grupo forman una sola tarjeta; cada fila redondea solo sus esquinas de la orilla. */
@Composable
internal fun WideUngroupedRow(
    alarm: Alarm, now: ZonedDateTime, snoozed: Map<Long, Long>, first: Boolean, last: Boolean,
    onClick: () -> Unit, onToggle: (Boolean) -> Unit, onSkip: () -> Unit,
) {
    val p = LocalPalette.current
    val next = if (alarm.enabled) nextRing(alarm, now, snoozed) else null
    val r = 28.dp
    val shape = RoundedCornerShape(if (first) r else 0.dp, if (first) r else 0.dp, if (last) r else 0.dp, if (last) r else 0.dp)
    Column(Modifier.fillMaxWidth().clip(shape).background(p.card)) {
        if (!first) HorizontalDivider(Modifier.padding(horizontal = 18.dp), color = p.divider)
        val detail = if (alarm.days != 0) null else onceText(next, now)
        WideAlarmRow(alarm, willRing = alarm.enabled, detail = detail, onClick = onClick, onToggle = onToggle) {
            if (canSkip(alarm, now, next)) SmallPill(stringResource(R.string.skip), p.accent, onSkip, container = Color.Transparent)
        }
    }
}

/**
 * Una alarma de Amplio: nombre chico, la hora grande y abajo los días (los que suena, más claros). [detail] reemplaza los días.
 * [extra] ("Descartar") va a la altura de los días; con él, esa línea guarda su alto aunque no esté, así la fila no cambia de tamaño.
 */
@Composable
private fun WideAlarmRow(
    alarm: Alarm, willRing: Boolean, detail: String?, onClick: () -> Unit, onToggle: (Boolean) -> Unit,
    extra: (@Composable () -> Unit)? = null,
) {
    val p = LocalPalette.current
    val (time, amPm) = timeParts(alarm.hour, alarm.minute, is24Hour())
    Row(
        Modifier.fillMaxWidth().heightIn(min = 88.dp).pressScale().clip(RoundedCornerShape(20.dp)).clickable(onClick = onClick).padding(horizontal = 18.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            val faded = Modifier.alpha(if (willRing) 1f else 0.45f)
            if (alarm.label.isNotEmpty()) Text(alarm.label, faded, color = p.sub, fontSize = 13.sp)
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    buildAnnotatedString {
                        append(time)
                        if (amPm != null) withStyle(SpanStyle(fontSize = 16.sp, color = p.sub)) { append(" $amPm") }
                    },
                    faded.weight(1f), fontSize = 44.sp, lineHeight = 48.sp,
                )
                Switch(checked = alarm.enabled, onCheckedChange = onToggle, colors = paletteSwitch())
            }
            Row(Modifier.heightIn(min = if (extra != null) 36.dp else 0.dp), verticalAlignment = Alignment.CenterVertically) {
                Box(faded.weight(1f)) { if (detail != null) Text(detail, color = p.sub, fontSize = 13.sp) else DayLetters(alarm.days) }
                extra?.invoke()
            }
        }
    }
}

/** En un grupo, la de una vez dice "Una vez"; las que se repiten, sus letras. */
@Composable
private fun daysOrOnce(alarm: Alarm): String? = if (alarm.days == 0) daysSummary(0) else null

/** L M M J V S D: los días en que suena en color de texto; los demás, apagados. TalkBack lee el resumen. */
@Composable
private fun DayLetters(days: Int) {
    val p = LocalPalette.current
    val summary = daysSummary(days)
    Row(Modifier.clearAndSetSemantics { contentDescription = summary }, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        for (i in 0..6) {
            val on = days and (1 shl i) != 0
            Text(stringResource(dayLetters[i]), color = if (on) p.text else p.muted.copy(alpha = 0.6f), fontSize = 13.sp)
        }
    }
}
