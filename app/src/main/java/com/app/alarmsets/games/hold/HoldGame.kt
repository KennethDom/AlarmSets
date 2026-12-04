package com.app.alarmsets.games.hold

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.role
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.app.alarmsets.R
import com.app.alarmsets.engine.model.Difficulty
import com.app.alarmsets.engine.model.GameIds
import com.app.alarmsets.games.DismissGame
import kotlin.math.ceil
import kotlin.random.Random

object HoldGame : DismissGame {
    override val id = GameIds.HOLD
    override val supportedDifficulties = Difficulty.entries.toSet()

    @Composable
    override fun Content(difficulty: Difficulty, random: Random, onSolved: () -> Unit, onProgress: (Float) -> Unit) {
        val seconds = when (difficulty) {
            Difficulty.EASY -> 5
            Difficulty.NORMAL -> 10
            Difficulty.HARD -> 15
        }
        var pressed by remember { mutableStateOf(false) }
        var progress by remember { mutableFloatStateOf(0f) }
        val haptic = LocalHapticFeedback.current
        LaunchedEffect(pressed) {
            if (pressed) {
                val start = withFrameMillis { it }
                while (progress < 1f) {
                    withFrameMillis { progress = ((it - start) / (seconds * 1000f)).coerceAtMost(1f) }
                    onProgress(progress)
                }
                onSolved()
            } else if (progress > 0f) {
                haptic.performHapticFeedback(HapticFeedbackType.LongPress) // se soltó antes: vuelve a cero
                progress = 0f
                onProgress(0f)
            }
        }
        val c = MaterialTheme.colorScheme
        val label = stringResource(R.string.hold_for, seconds)
        Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
            Text(label, Modifier.fillMaxWidth().padding(bottom = 10.dp), color = c.onSurfaceVariant, fontSize = 13.sp)
            Box(
                Modifier
                    .size(180.dp)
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
                Canvas(Modifier.fillMaxSize().padding(6.dp)) {
                    val stroke = 10.dp.toPx()
                    drawArc(c.surfaceContainerHighest, 0f, 360f, false, style = Stroke(stroke))
                    drawArc(c.primary, -90f, 360f * progress, false, style = Stroke(stroke, cap = StrokeCap.Round))
                }
                Text(
                    if (pressed) "${ceil(seconds * (1 - progress)).toInt()} s" else stringResource(R.string.hold_short),
                    color = c.onSurfaceVariant, fontSize = 16.sp,
                )
            }
        }
    }
}
