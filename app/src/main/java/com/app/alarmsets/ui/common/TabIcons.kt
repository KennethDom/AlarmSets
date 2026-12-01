package com.app.alarmsets.ui.common

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.Group
import androidx.compose.ui.graphics.vector.Path
import androidx.compose.ui.graphics.vector.addPathNodes
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import androidx.compose.ui.unit.dp

enum class TabIcon { HOME, ADD, SETTINGS }

private const val GEAR = "M12.22 2h-.44a2 2 0 0 0-2 2v.18a2 2 0 0 1-1 1.73l-.43.25a2 2 0 0 1-2 0l-.15-.08a2 2 0 0 0-2.73.73l-.22.38a2 2 0 0 0 .73 2.73l.15.1a2 2 0 0 1 1 1.72v.51a2 2 0 0 1-1 1.74l-.15.09a2 2 0 0 0-.73 2.73l.22.38a2 2 0 0 0 2.73.73l.15-.08a2 2 0 0 1 2 0l.43.25a2 2 0 0 1 1 1.73V20a2 2 0 0 0 2 2h.44a2 2 0 0 0 2-2v-.18a2 2 0 0 1 1-1.73l.43-.25a2 2 0 0 1 2 0l.15.08a2 2 0 0 0 2.73-.73l.22-.39a2 2 0 0 0-.73-2.73l-.15-.08a2 2 0 0 1-1-1.74v-.5a2 2 0 0 1 1-1.74l.15-.09a2 2 0 0 0 .73-2.73l-.22-.38a2 2 0 0 0-2.73-.73l-.15.08a2 2 0 0 1-2 0l-.43-.25a2 2 0 0 1-1-1.73V4a2 2 0 0 0-2-2z"

/** Trazo de línea de la maqueta (1.5 en la cuadrícula de 24); `Icon` le pone el color. */
@Composable
private fun LinePath(d: String) = Path(
    pathData = remember(d) { addPathNodes(d) }, stroke = SolidColor(Color.Black), strokeLineWidth = 1.5f,
    strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round,
)

/**
 * Ícono de la barra de abajo que se anima cada vez que cambia [trigger]:
 * el techo de la casa salta, el + da un cuarto de vuelta con rebote y el engrane gira.
 */
@Composable
fun AnimatedTabIcon(icon: TabIcon, trigger: Int, tint: Color, modifier: Modifier = Modifier) {
    val move = remember { Animatable(0f) }
    LaunchedEffect(trigger) {
        if (trigger == 0) return@LaunchedEffect
        when (icon) {
            TabIcon.HOME -> {
                move.animateTo(-3.5f, tween(120))
                move.animateTo(0f, spring(Spring.DampingRatioHighBouncy, Spring.StiffnessMedium))
            }
            TabIcon.ADD -> move.animateTo(move.value + 90f, spring(Spring.DampingRatioMediumBouncy, Spring.StiffnessLow))
            TabIcon.SETTINGS -> move.animateTo(move.value + 180f, spring(Spring.DampingRatioLowBouncy, Spring.StiffnessVeryLow))
        }
    }
    val painter = rememberVectorPainter(24.dp, 24.dp, 24f, 24f, autoMirror = false) { _, _ ->
        when (icon) {
            TabIcon.HOME -> {
                Group(translationY = move.value) { LinePath("M3 10.5 12 3l9 7.5") }
                LinePath("M3 10.5V20a1 1 0 0 0 1 1h5v-6h6v6h5a1 1 0 0 0 1-1V10.5")
            }
            TabIcon.ADD -> Group(rotation = move.value, pivotX = 12f, pivotY = 12f) { LinePath("M12 5v14M5 12h14") }
            TabIcon.SETTINGS -> Group(rotation = move.value, pivotX = 12f, pivotY = 12f) {
                LinePath(GEAR)
                LinePath(LineIcons.circle(12f, 12f, 3f))
            }
        }
    }
    Icon(painter, null, modifier, tint = tint)
}
