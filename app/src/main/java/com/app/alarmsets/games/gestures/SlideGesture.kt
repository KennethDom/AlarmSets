package com.app.alarmsets.games.gestures

import androidx.compose.animation.core.Animatable
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.app.alarmsets.R
import com.app.alarmsets.engine.model.Difficulty
import com.app.alarmsets.games.DismissGame
import kotlinx.coroutines.launch
import kotlin.math.roundToInt
import kotlin.random.Random

/** Gesto del diseño base: deslizar el círculo hasta el otro lado. Sin dificultad (decisión del autor). */
object SlideGesture : DismissGame {
    override val id = "gesture_slide"
    override val supportedDifficulties = emptySet<Difficulty>()

    @Composable
    override fun Content(difficulty: Difficulty, random: Random, onSolved: () -> Unit, onProgress: (Float) -> Unit) {
        val thumb = 72.dp
        BoxWithConstraints(
            Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp)
                .height(thumb)
                .background(MaterialTheme.colorScheme.surfaceVariant, CircleShape),
        ) {
            val max = with(LocalDensity.current) { (maxWidth - thumb).toPx() }
            val offset = remember { Animatable(0f) }
            val scope = rememberCoroutineScope()
            Text(
                stringResource(R.string.slide_to_dismiss),
                Modifier.align(Alignment.Center),
                style = MaterialTheme.typography.titleMedium,
            )
            Box(
                Modifier
                    .offset { IntOffset(offset.value.roundToInt(), 0) }
                    .size(thumb)
                    .background(MaterialTheme.colorScheme.primary, CircleShape)
                    .draggable(
                        orientation = Orientation.Horizontal,
                        state = rememberDraggableState { delta ->
                            scope.launch { offset.snapTo((offset.value + delta).coerceIn(0f, max)) }
                            onProgress(offset.value / max)
                        },
                        onDragStopped = {
                            if (offset.value >= max * 0.95f) onSolved() else offset.animateTo(0f)
                        },
                    ),
            )
        }
    }
}
