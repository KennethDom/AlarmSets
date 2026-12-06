package com.app.alarmsets.games.balloons

import android.provider.Settings
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.keyframes
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.withFrameMillis
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.app.alarmsets.R
import com.app.alarmsets.engine.model.Difficulty
import com.app.alarmsets.engine.model.GameIds
import com.app.alarmsets.games.DismissGame
import com.app.alarmsets.ui.theme.BalloonShine
import kotlinx.coroutines.delay
import kotlin.random.Random

private val BALLOON_W = 44.dp
private val BALLOON_H = 54.dp

object BalloonsGame : DismissGame {
    override val id = GameIds.BALLOONS
    override val supportedDifficulties = Difficulty.entries.toSet()

    @Composable
    override fun Content(difficulty: Difficulty, random: Random, onSolved: () -> Unit, onProgress: (Float) -> Unit) {
        val total = BalloonSpawner.count(difficulty)
        val balloons = remember { BalloonSpawner.spawn(total, random) }
        val popped = remember { mutableStateListOf<Int>() }
        val context = LocalContext.current
        // En difícil los globos suben solos; con "quitar animaciones" del sistema se quedan quietos.
        val moving = difficulty == Difficulty.HARD && remember {
            Settings.Global.getFloat(context.contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f) != 0f
        }
        val seconds by produceState(0f, moving) {
            if (!moving) return@produceState
            val start = withFrameMillis { it }
            while (true) withFrameMillis { value = (it - start) / 1000f }
        }
        LaunchedEffect(popped.size) {
            onProgress(popped.size.toFloat() / total)
            if (popped.size == total) {
                delay(220) // que se vea tronar el último
                onSolved()
            }
        }

        val c = MaterialTheme.colorScheme
        val colors = listOf(c.primary, c.secondary, c.tertiary)
        Column {
            Text(
                stringResource(R.string.balloons_progress, total, popped.size, total),
                Modifier.padding(bottom = 10.dp), color = c.onSurfaceVariant, fontSize = 13.sp,
            )
            BoxWithConstraints(
                Modifier
                    .fillMaxWidth()
                    .height(if (total > 6) 280.dp else 230.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(c.surfaceContainerHighest),
            ) {
                balloons.forEachIndexed { i, b ->
                    // Sube y vuelve a entrar por abajo; cada globo a su propio ritmo.
                    val y = if (moving) ((b.y - seconds * (0.05f + 0.02f * (i % 3))) % 1f + 1f) % 1f else b.y
                    BalloonView(
                        color = colors[b.color], popping = i in popped, label = stringResource(R.string.balloon_n, i + 1),
                        modifier = Modifier.offset(maxWidth * b.x - BALLOON_W / 2, maxHeight * y - BALLOON_H / 2),
                    ) { if (i !in popped) popped += i }
                }
            }
        }
    }
}

/** Globo con su brillo y su hilo; al tocarlo se infla un poco y se desvanece, como si tronara. */
@Composable
private fun BalloonView(color: Color, popping: Boolean, label: String, modifier: Modifier, onPop: () -> Unit) {
    val pop = remember { Animatable(0f) }
    LaunchedEffect(popping) {
        if (popping) pop.animateTo(1f, keyframes { durationMillis = 200; 0.4f at 80 })
    }
    if (pop.value >= 1f) return
    val scale = if (pop.value < 0.4f) 1f + pop.value / 0.4f * 0.25f else 1.25f + (pop.value - 0.4f) / 0.6f * 0.45f
    val string = MaterialTheme.colorScheme.outline
    Box(
        modifier
            .size(BALLOON_W + 8.dp, BALLOON_H + 8.dp) // área táctil un poco mayor que el globo (≥ 48dp)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
                alpha = if (pop.value < 0.4f) 1f else 1f - (pop.value - 0.4f) / 0.6f
            }
            // Sin gris al tocar: el área táctil es un rectángulo y el globo ya tiene su animación al reventar.
            .clickable(interactionSource = null, indication = null, enabled = !popping, role = Role.Button, onClick = onPop)
            .semantics { contentDescription = label },
        contentAlignment = Alignment.Center,
    ) {
        if (!popping) {
            Box(Modifier.offset(y = BALLOON_H / 2 + 13.dp).size(1.dp, 26.dp).background(string))
        }
        Canvas(Modifier.size(BALLOON_W, BALLOON_H)) {
            drawOval(color)
            drawOval(BalloonShine, topLeft = Offset(10.dp.toPx(), 9.dp.toPx()), size = Size(10.dp.toPx(), 16.dp.toPx()))
        }
    }
}
