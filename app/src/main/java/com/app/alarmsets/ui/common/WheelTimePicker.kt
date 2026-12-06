package com.app.alarmsets.ui.common

import androidx.compose.ui.draw.clip
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.snapping.rememberSnapFlingBehavior
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.setProgress
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.app.alarmsets.R
import com.app.alarmsets.ui.theme.LocalPalette
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.launch
import java.text.DateFormatSymbols
import androidx.compose.ui.platform.LocalConfiguration
import kotlin.math.abs
import kotlin.math.roundToInt

private val ROW = 80.dp
// Las horas y los minutos dan vueltas: la lista es larga y empieza a la mitad.
private const val LOOPS = 2_000

/**
 * Rueda grande de la hora (diseño Amplio): horas, minutos y a. m./p. m. en columnas que se deslizan y se quedan
 * en la fila de en medio. Con TalkBack cada columna se ajusta como un deslizador (arriba/abajo).
 */
@Composable
fun WheelTimePicker(hour: Int, minute: Int, is24: Boolean, onChange: (hour: Int, minute: Int) -> Unit, modifier: Modifier = Modifier) {
    val pm = hour >= 12
    val amPm = DateFormatSymbols.getInstance(LocalConfiguration.current.locales[0]).amPmStrings
    Row(modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically) {
        if (is24) {
            Wheel(24, hour, true, stringResource(R.string.wheel_hour), 96.dp, { "%02d".format(it) }) { onChange(it, minute) }
        } else {
            // Índice 0..11 = 12, 1, 2 … 11
            Wheel(12, hour % 12, true, stringResource(R.string.wheel_hour), 96.dp, { if (it == 0) "12" else "$it" }) {
                onChange(it + if (pm) 12 else 0, minute)
            }
        }
        Text(":", Modifier.width(28.dp), color = LocalPalette.current.text, fontSize = 52.sp, fontWeight = FontWeight.Medium)
        Wheel(60, minute, true, stringResource(R.string.wheel_minute), 96.dp, { "%02d".format(it) }) { onChange(hour, it) }
        if (!is24) {
            Wheel(2, if (pm) 1 else 0, false, stringResource(R.string.wheel_am_pm), 110.dp, { amPm[it] }, small = true) {
                onChange(hour % 12 + if (it == 1) 12 else 0, minute)
            }
        }
    }
}

@Composable
private fun Wheel(
    count: Int, value: Int, loop: Boolean, label: String, width: Dp, text: (Int) -> String,
    small: Boolean = false, onSelect: (Int) -> Unit,
) {
    val p = LocalPalette.current
    val state = rememberLazyListState(if (loop) count * (LOOPS / 2) + value else value)
    val centered by remember { derivedStateOf { state.centerIndex() } }
    val scope = rememberCoroutineScope()
    val current by rememberUpdatedState(value)
    val select by rememberUpdatedState(onSelect)
    fun scrollTo(target: Int) = scope.launch { state.animateScrollToItem(nearest(centered, target, count, loop)) }

    // Al soltar, el valor de en medio es el elegido.
    LaunchedEffect(state) {
        snapshotFlow { state.isScrollInProgress to state.centerIndex() }.filter { !it.first }.collect { (_, i) ->
            if (i % count != current) select(i % count)
        }
    }
    // Si el valor cambia desde fuera (otra alarma, o el formulario se reinicia), la rueda va a él.
    LaunchedEffect(value) {
        if (!state.isScrollInProgress && centered % count != value) state.scrollToItem(nearest(centered, value, count, loop))
    }

    Box(
        Modifier.width(width).height(ROW * 3).clearAndSetSemantics {
            contentDescription = label
            stateDescription = text(value)
            progressBarRangeInfo = ProgressBarRangeInfo(value.toFloat(), 0f..(count - 1).toFloat(), steps = (count - 2).coerceAtLeast(0))
            setProgress { target -> scrollTo(target.roundToInt().mod(count)); true }
        },
    ) {
        LazyColumn(
            state = state,
            flingBehavior = rememberSnapFlingBehavior(state),
            contentPadding = PaddingValues(vertical = ROW),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            items(if (loop) count * LOOPS else count) { i ->
                val on = i == centered
                Box(Modifier.height(ROW).fillMaxWidth().clip(RoundedCornerShape(16.dp)).clickable(enabled = !on) { scrollTo(i % count) }, contentAlignment = Alignment.Center) {
                    Text(
                        text(i % count),
                        color = if (on) p.text else p.muted.copy(alpha = 0.45f),
                        fontSize = if (small) 30.sp else 56.sp,
                        fontWeight = if (on) FontWeight.SemiBold else FontWeight.Medium,
                    )
                }
            }
        }
    }
}

/** El elemento cuyo centro queda más cerca del centro de la rueda. */
private fun LazyListState.centerIndex(): Int {
    val info = layoutInfo
    val mid = (info.viewportStartOffset + info.viewportEndOffset) / 2
    return info.visibleItemsInfo.minByOrNull { abs(it.offset + it.size / 2 - mid) }?.index ?: firstVisibleItemIndex
}

/** Índice de la lista para [value] más cercano a [from] (en las ruedas que dan vueltas hay muchos). */
private fun nearest(from: Int, value: Int, count: Int, loop: Boolean): Int {
    if (!loop) return value
    val base = from - from.mod(count) + value
    return listOf(base - count, base, base + count).minBy { abs(it - from) }
}
