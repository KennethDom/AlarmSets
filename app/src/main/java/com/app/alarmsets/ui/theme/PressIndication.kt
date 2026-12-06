package com.app.alarmsets.ui.theme

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.IndicationNodeFactory
import androidx.compose.foundation.interaction.InteractionSource
import androidx.compose.foundation.interaction.PressInteraction
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.drawscope.ContentDrawScope
import androidx.compose.ui.input.pointer.PointerEvent
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.changedToDownIgnoreConsumed
import androidx.compose.ui.input.pointer.positionChanged
import androidx.compose.ui.layout.Measurable
import androidx.compose.ui.layout.MeasureResult
import androidx.compose.ui.layout.MeasureScope
import androidx.compose.ui.node.CompositionLocalConsumerModifierNode
import androidx.compose.ui.node.DelegatableNode
import androidx.compose.ui.node.DrawModifierNode
import androidx.compose.ui.node.LayoutModifierNode
import androidx.compose.ui.node.ModifierNodeElement
import androidx.compose.ui.node.PointerInputModifierNode
import androidx.compose.ui.node.currentValueOf
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.IntSize
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch

private const val PRESSED_SCALE = 0.95f
private const val PRESS_MS = 90
private const val TINT_ALPHA = 0.08f

/**
 * Al presionar, el botón o la tarjeta entera (fondo, orilla y contenido) se encoge un poco y regresa con rebote.
 * Va al principio de la cadena, antes de clip/background, para que todo lo que sigue se encoja.
 * Solo mira el dedo, no lo consume: el clickable que viene después sigue recibiendo el toque.
 * Si el dedo se arrastra y otro lo usa para desplazar la pantalla, regresa sin esperar a que se suelte.
 */
fun Modifier.pressScale(): Modifier = this then PressScaleElement

private object PressScaleElement : ModifierNodeElement<PressScaleNode>() {
    override fun create() = PressScaleNode()
    override fun update(node: PressScaleNode) = Unit
    override fun equals(other: Any?) = other === this
    override fun hashCode() = javaClass.hashCode()
}

private class PressScaleNode : Modifier.Node(), LayoutModifierNode, PointerInputModifierNode {
    private val scale = Animatable(1f)
    private var down = false
    private var job: Job? = null

    override fun onPointerEvent(pointerEvent: PointerEvent, pass: PointerEventPass, bounds: IntSize) {
        if (pass != PointerEventPass.Final) return
        val changes = pointerEvent.changes
        when {
            changes.any { it.changedToDownIgnoreConsumed() } -> press() // el clickable de después ya lo consumió
            changes.none { it.pressed } -> release()
            changes.any { it.positionChanged() && it.isConsumed } -> release() // se usó para desplazar
        }
    }

    override fun onCancelPointerInput() = release()

    private fun press() {
        down = true
        job?.cancel()
        job = coroutineScope.launch { scale.animateTo(PRESSED_SCALE, tween(PRESS_MS)) }
    }

    // Aunque el toque sea muy rápido, primero termina de encogerse, para que se note aunque la pantalla cambie enseguida.
    private fun release() {
        if (!down) return
        down = false
        job?.cancel()
        job = coroutineScope.launch {
            scale.animateTo(PRESSED_SCALE, tween(PRESS_MS))
            scale.animateTo(1f, spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMedium))
        }
    }

    override fun MeasureScope.measure(measurable: Measurable, constraints: Constraints): MeasureResult {
        val placeable = measurable.measure(constraints)
        return layout(placeable.width, placeable.height) {
            placeable.placeWithLayer(0, 0) {
                scaleX = scale.value
                scaleY = scale.value
            }
        }
    }
}

/**
 * Indicación de toda la app (en lugar del recuadro que se ilumina): al presionar, la forma recortada se tiñe apenas.
 * El encogimiento lo pone [pressScale] en cada botón o tarjeta.
 */
object PressIndication : IndicationNodeFactory {
    override fun create(interactionSource: InteractionSource): DelegatableNode = TintNode(interactionSource)
    override fun equals(other: Any?) = other === this
    override fun hashCode() = javaClass.hashCode()
}

private class TintNode(private val source: InteractionSource) : Modifier.Node(), DrawModifierNode, CompositionLocalConsumerModifierNode {
    private val tint = Animatable(0f)

    override fun onAttach() {
        coroutineScope.launch {
            source.interactions.collectLatest { interaction ->
                when (interaction) {
                    is PressInteraction.Press -> tint.animateTo(1f, tween(PRESS_MS))
                    is PressInteraction.Release, is PressInteraction.Cancel -> {
                        tint.animateTo(1f, tween(PRESS_MS))
                        tint.animateTo(0f, tween(PRESS_MS * 2))
                    }
                }
            }
        }
    }

    override fun ContentDrawScope.draw() {
        drawContent()
        val t = tint.value
        if (t > 0f) drawRect(currentValueOf(LocalPalette).text.copy(alpha = TINT_ALPHA * t))
    }
}
