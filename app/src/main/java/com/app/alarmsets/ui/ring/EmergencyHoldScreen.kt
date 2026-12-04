package com.app.alarmsets.ui.ring

import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameMillis
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.role
import androidx.compose.ui.unit.dp
import com.app.alarmsets.R
import com.app.alarmsets.engine.Timeouts

/**
 * Salida de emergencia: mantener presionado 3 s, sin límite de tiempo.
 * Mínima y fija a propósito: no usa piezas de diseños ni código de `games/`, que podrían ser la causa del fallo.
 */
@Composable
fun EmergencyHoldScreen(onSolved: () -> Unit) {
    var pressed by remember { mutableStateOf(false) }
    var progress by remember { mutableFloatStateOf(0f) }
    LaunchedEffect(pressed) {
        if (!pressed) {
            progress = 0f
            return@LaunchedEffect
        }
        val start = withFrameMillis { it }
        while (progress < 1f) withFrameMillis { progress = ((it - start).toFloat() / Timeouts.EMERGENCY_HOLD_MS).coerceAtMost(1f) }
        onSolved()
    }
    val label = stringResource(R.string.emergency_hold)
    Box(
        Modifier
            .size(240.dp)
            .clearAndSetSemantics {
                    // Un solo elemento para TalkBack: tocar dos veces y mantener; el avance va de 10 en 10 %
                    contentDescription = label
                    role = Role.Button
                    progressBarRangeInfo = ProgressBarRangeInfo((progress * 10).toInt() / 10f, 0f..1f)
                }
            .pointerInput(Unit) {
                detectTapGestures(onPress = {
                    pressed = true
                    tryAwaitRelease()
                    pressed = false
                })
            },
        contentAlignment = Alignment.Center,
    ) {
        CircularProgressIndicator(progress = { progress }, Modifier.size(240.dp), strokeWidth = 16.dp)
        Text(label)
    }
}
