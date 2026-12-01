package com.app.alarmsets.games.hold

import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.material3.CircularProgressIndicator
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
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.app.alarmsets.R
import com.app.alarmsets.engine.model.Difficulty
import com.app.alarmsets.engine.model.GameIds
import com.app.alarmsets.games.DismissGame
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
        val label = stringResource(R.string.hold_for, seconds)
        Box(
            Modifier
                .size(220.dp)
                .semantics { contentDescription = label }
                .pointerInput(Unit) {
                    detectTapGestures(onPress = {
                        pressed = true
                        tryAwaitRelease()
                        pressed = false
                    })
                },
            contentAlignment = Alignment.Center,
        ) {
            CircularProgressIndicator(progress = { progress }, Modifier.size(220.dp), strokeWidth = 14.dp)
            Text(label, style = MaterialTheme.typography.titleMedium)
        }
    }
}
