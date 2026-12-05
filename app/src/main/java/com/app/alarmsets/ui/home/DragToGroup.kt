package com.app.alarmsets.ui.home

import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.zIndex
import com.app.alarmsets.R
import com.app.alarmsets.ui.common.NameInput

/**
 * Arrastrar una alarma sin grupo en Inicio (mantener presionado y mover): soltarla sobre otra alarma crea un grupo,
 * sobre un grupo la mete en él. Las tarjetas se ubican por la clave de la lista: "a<id>" alarma, "g<id>" grupo.
 * Quien no puede arrastrar (TalkBack) tiene lo mismo en la opción Grupo de la hoja de la alarma.
 */
class DragToGroup {
    var alarmId by mutableStateOf<Long?>(null)
        private set
    private var offset by mutableStateOf(Offset.Zero)
    private val bounds = mutableStateMapOf<String, Rect>()

    /** La tarjeta bajo el centro de la que se arrastra, sin contarse a sí misma. */
    fun target(): String? {
        val key = alarmId?.let { "a$it" } ?: return null
        val point = (bounds[key] ?: return null).center + offset
        return bounds.entries.firstOrNull { it.key != key && it.value.contains(point) }?.key
    }

    fun offsetOf(key: String) = if (key == alarmId?.let { "a$it" }) offset else Offset.Zero

    fun start(id: Long) {
        alarmId = id
        offset = Offset.Zero
    }

    fun move(by: Offset) {
        offset += by
    }

    /** Termina el arrastre y devuelve la alarma soltada con la tarjeta donde cayó. */
    fun end(): Pair<Long, String>? {
        val dropped = alarmId?.let { id -> target()?.let { id to it } }
        alarmId = null
        offset = Offset.Zero
        return dropped
    }

    fun place(key: String, rect: Rect) {
        bounds[key] = rect
    }

    fun forget(key: String) {
        bounds.remove(key)
    }
}

/**
 * Una tarjeta de Inicio que recibe alarmas soltadas; si [alarmId] no es null, también se puede arrastrar.
 * shortcut: la lista no se desplaza sola al arrastrar hasta el borde; si hay muchas tarjetas, hacerlo con LazyListState.
 */
@Composable
fun DragSlot(drag: DragToGroup, key: String, alarmId: Long?, onDrop: (Long, String) -> Unit, content: @Composable () -> Unit) {
    val haptic = LocalHapticFeedback.current
    DisposableEffect(key) { onDispose { drag.forget(key) } }
    val dragging = alarmId != null && drag.alarmId == alarmId
    val hovered = drag.target() == key
    var mod = Modifier
        .onGloballyPositioned { drag.place(key, it.boundsInRoot()) }
        .zIndex(if (dragging) 1f else 0f)
        .graphicsLayer {
            val o = drag.offsetOf(key)
            translationX = o.x
            translationY = o.y
            val scale = if (dragging) 1.03f else if (hovered) 1.05f else 1f
            scaleX = scale
            scaleY = scale
            alpha = if (dragging) 0.9f else 1f
        }
    if (alarmId != null) {
        mod = mod.pointerInput(alarmId) {
            detectDragGesturesAfterLongPress(
                onDragStart = {
                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                    drag.start(alarmId)
                },
                onDrag = { change, amount ->
                    change.consume()
                    drag.move(amount)
                },
                onDragEnd = { drag.end()?.let { (id, target) -> onDrop(id, target) } },
                onDragCancel = { drag.end() },
            )
        }
    }
    Box(mod) { content() }
}

/** Nombre del grupo nuevo que sale al soltar una alarma sobre otra. */
@Composable
fun NewGroupDialog(onCreate: (String) -> Unit, onDismiss: () -> Unit) {
    var name by rememberSaveable { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.new_group)) },
        text = { NameInput(name, { name = it }, stringResource(R.string.group_name_hint), maxLength = 30, Modifier.fillMaxWidth()) },
        confirmButton = {
            TextButton(onClick = { onCreate(name.trim()) }, enabled = name.isNotBlank()) { Text(stringResource(R.string.create_group)) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) } },
    )
}
