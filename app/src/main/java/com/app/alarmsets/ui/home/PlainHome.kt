package com.app.alarmsets.ui.home

import androidx.compose.ui.graphics.Color
import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import com.app.alarmsets.ui.common.SmallPill
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.app.alarmsets.R
import com.app.alarmsets.engine.model.Alarm
import com.app.alarmsets.engine.model.Group
import com.app.alarmsets.ui.common.LineIcons
import com.app.alarmsets.ui.common.daysSummary
import com.app.alarmsets.ui.common.is24Hour
import com.app.alarmsets.ui.common.timeParts
import com.app.alarmsets.ui.theme.LocalPalette
import com.app.alarmsets.ui.theme.pressScale
import java.time.ZonedDateTime

/** Diseño Liso: título chico y centrado, como la barra de arriba del reloj del teléfono. */
@Composable
internal fun PlainTitle() {
    Text(
        stringResource(R.string.alarms), Modifier.fillMaxWidth().padding(top = 18.dp, bottom = 6.dp),
        fontSize = 19.sp, fontWeight = FontWeight.Medium, textAlign = TextAlign.Center,
    )
}

/**
 * Diseño Liso: encabezado de sección (el grupo con su ícono e interruptor, o "Sin grupo") y una línea debajo.
 * Con [onExpand], tocarlo pliega o despliega el grupo; plegado muestra cuántas suenan.
 */
@Composable
internal fun PlainSectionHeader(
    title: String, icon: ImageVector? = null, on: Boolean = true, onToggle: ((Boolean) -> Unit)? = null,
    expanded: Boolean = true, summary: String? = null, onExpand: (() -> Unit)? = null, onLongPress: (() -> Unit)? = null,
) {
    val p = LocalPalette.current
    Column(Modifier.padding(top = 22.dp)) {
        val tap = if (onExpand != null) Modifier.pressScale().clip(RoundedCornerShape(14.dp)).combinedClickable(onClick = onExpand, onLongClick = onLongPress) else Modifier
        Row(Modifier.fillMaxWidth().heightIn(min = 48.dp).then(tap), verticalAlignment = Alignment.CenterVertically) {
            if (icon != null) {
                Icon(icon, null, Modifier.size(24.dp), tint = if (on) p.text else p.sub)
                Spacer(Modifier.width(8.dp))
            }
            Column(Modifier.weight(1f)) {
                Text(title, color = if (on) p.text else p.sub, fontSize = 22.sp, fontWeight = FontWeight.Medium)
                if (!expanded && summary != null) Text(summary, color = p.sub, fontSize = 13.sp)
            }
            if (onExpand != null) {
                Icon(LineIcons.Chevron, null, Modifier.padding(end = 8.dp).size(18.dp).rotate(if (expanded) 90f else 0f), tint = p.sub)
            }
            if (onToggle != null) Switch(checked = on, onCheckedChange = onToggle, colors = paletteSwitch())
        }
        HorizontalDivider(color = p.divider)
    }
}

/** Diseño Liso: un grupo es una sección con sus alarmas en lista y, al final, borrar o agregar. */
@Composable
internal fun PlainGroup(
    group: Group, alarms: List<Alarm>, icon: ImageVector, now: ZonedDateTime, snoozed: Map<Long, Long>,
    expanded: Boolean, onExpand: () -> Unit, onToggle: (Boolean) -> Unit,
    onAdd: () -> Unit, onEdit: (Long) -> Unit, onToggleAlarm: (Long, Boolean) -> Unit, onSkip: (Long) -> Unit, onDelete: () -> Unit,
    onOptions: () -> Unit,
) {
    val p = LocalPalette.current
    Column(Modifier.animateContentSize()) {
        PlainSectionHeader(
            group.name, icon, group.enabled, onToggle, expanded,
            stringResource(R.string.group_active, alarms.count { it.enabled }, alarms.size), onExpand, onOptions,
        )
        if (!expanded) return@Column
        alarms.forEach { a ->
            PlainAlarmRow(a, a.enabled && group.enabled, now, snoozed, onClick = { onEdit(a.id) }, onToggle = { onToggleAlarm(a.id, it) }, onSkip = { onSkip(a.id) })
        }
        Row(Modifier.padding(vertical = 10.dp)) {
            SmallPill(stringResource(R.string.delete_group), MaterialTheme.colorScheme.error, onDelete)
            Spacer(Modifier.weight(1f))
            SmallPill(stringResource(R.string.add_alarm), p.accent, onAdd)
        }
    }
}

/**
 * Diseño Liso: la hora grande, debajo el nombre y los días; a la derecha el interruptor.
 * Si no va a sonar, todo va gris. [onSkip] pone "Descartar" a la altura de los días cuando se puede;
 * con [onSkip] la línea de los días guarda su alto aunque no esté, así la fila no cambia de tamaño.
 */
@Composable
internal fun PlainAlarmRow(
    alarm: Alarm, willRing: Boolean, now: ZonedDateTime, snoozed: Map<Long, Long>,
    onClick: () -> Unit, onToggle: (Boolean) -> Unit, onSkip: (() -> Unit)? = null,
) {
    val p = LocalPalette.current
    val (time, amPm) = timeParts(alarm.hour, alarm.minute, is24Hour())
    val next = if (alarm.enabled) nextRing(alarm, now, snoozed) else null
    val color = if (willRing) p.text else p.sub
    val days = if (alarm.days == 0 && willRing) onceText(next, now) else daysSummary(alarm.days)
    Column {
        Row(
            Modifier.fillMaxWidth().heightIn(min = 76.dp).pressScale().clip(RoundedCornerShape(14.dp)).clickable(onClick = onClick).padding(vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        buildAnnotatedString {
                            append(time)
                            if (amPm != null) withStyle(SpanStyle(fontSize = 20.sp)) { append(" $amPm") }
                        },
                        Modifier.weight(1f), color = color, fontSize = 44.sp, lineHeight = 48.sp, letterSpacing = (-1).sp,
                    )
                    Switch(checked = alarm.enabled, onCheckedChange = onToggle, colors = paletteSwitch())
                }
                Row(Modifier.heightIn(min = if (onSkip != null) 36.dp else 0.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text(listOf(alarm.label, days).filter { it.isNotEmpty() }.joinToString(", "), Modifier.weight(1f), color = color, fontSize = 14.sp, maxLines = 1)
                    if (onSkip != null && willRing && canSkip(alarm, now, next)) SmallPill(stringResource(R.string.skip), p.accent, onSkip, container = Color.Transparent)
                }
            }
        }
        HorizontalDivider(color = p.divider)
    }
}
