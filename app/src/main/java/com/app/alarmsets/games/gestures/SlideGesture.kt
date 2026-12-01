package com.app.alarmsets.games.gestures

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.app.alarmsets.R
import com.app.alarmsets.engine.model.Difficulty
import com.app.alarmsets.games.DismissGame
import kotlinx.coroutines.launch
import kotlin.math.roundToInt
import kotlin.random.Random

private val RAIL = 64.dp
private val KNOB = 56.dp
private val INSET = 4.dp

/** Gesto del diseño base: deslizar el círculo hasta el otro lado. Sin dificultad (decisión del autor). */
object SlideGesture : DismissGame {
    override val id = "gesture_slide"
    override val supportedDifficulties = emptySet<Difficulty>()

    @Composable
    override fun Content(difficulty: Difficulty, random: Random, onSolved: () -> Unit, onProgress: (Float) -> Unit) {
        val c = MaterialTheme.colorScheme
        Column {
            Text(stringResource(R.string.slide_hint), Modifier.padding(bottom = 10.dp), color = c.onSurfaceVariant, fontSize = 13.sp)
            BoxWithConstraints(Modifier.fillMaxWidth().height(RAIL).background(c.surfaceContainerHighest, CircleShape)) {
                val density = LocalDensity.current
                val max = with(density) { (maxWidth - KNOB - INSET * 2).toPx() }
                val offset = remember { Animatable(0f) }
                var dragging by remember { mutableStateOf(false) }
                val scope = rememberCoroutineScope()
                // El texto se va mientras se desliza y vuelve al soltar.
                val textAlpha by animateFloatAsState(if (dragging || offset.value > 0f) 0f else 1f, label = "slideText")

                // Relleno salvia por donde ya pasó el círculo; no se ve hasta que empieza a moverse.
                if (offset.value > 0f) {
                    Box(
                        Modifier
                            .width(with(density) { offset.value.toDp() } + KNOB + INSET * 2)
                            .fillMaxHeight()
                            .background(c.primary, CircleShape),
                    )
                }
                Text(
                    stringResource(R.string.slide_to_dismiss),
                    Modifier.align(Alignment.Center).padding(start = 40.dp).alpha(textAlpha),
                    color = c.onSurfaceVariant, fontSize = 15.sp,
                )
                Box(
                    Modifier
                        .padding(INSET)
                        .offset { IntOffset(offset.value.roundToInt(), 0) }
                        .size(KNOB)
                        .background(c.primary, CircleShape)
                        .draggable(
                            orientation = Orientation.Horizontal,
                            state = rememberDraggableState { delta ->
                                scope.launch { offset.snapTo((offset.value + delta).coerceIn(0f, max)) }
                                onProgress(offset.value / max)
                            },
                            onDragStarted = { dragging = true },
                            onDragStopped = {
                                dragging = false
                                if (offset.value >= max * 0.85f) onSolved() else offset.animateTo(0f)
                            },
                        ),
                )
            }
        }
    }
}
