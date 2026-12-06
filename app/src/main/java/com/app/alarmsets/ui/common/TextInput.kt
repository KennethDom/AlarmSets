package com.app.alarmsets.ui.common

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.isImeVisible
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.selection.LocalTextSelectionColors
import androidx.compose.foundation.text.selection.TextSelectionColors
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.OffsetMapping
import androidx.compose.ui.text.input.TransformedText
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.unit.sp
import com.app.alarmsets.ui.theme.LocalPalette

/**
 * Campo de un nombre. Al tocarlo se selecciona todo en salvia, así la primera letra reemplaza lo que había,
 * y el texto de ejemplo se quita en cuanto se puede escribir.
 * [inline]: sin recuadro, a la derecha de su fila como el valor de las otras opciones; si no, recuadro a lo ancho.
 * [underlined]: a lo ancho, sin recuadro y con una línea abajo (diseño Amplio).
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun NameInput(
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    maxLength: Int,
    modifier: Modifier = Modifier,
    inline: Boolean = false,
    underlined: Boolean = false,
    focusRequester: FocusRequester = remember { FocusRequester() },
) {
    val p = LocalPalette.current
    val focus = LocalFocusManager.current
    var field by remember { mutableStateOf(TextFieldValue(value)) }
    var focused by remember { mutableStateOf(false) }
    var selectAll by remember { mutableStateOf(false) }
    // Solo se toma el valor de fuera sin foco (al abrir, o si se borra al crear): mientras se escribe manda el campo,
    // porque el valor de fuera llega un momento después y se perderían letras.
    if (!focused && value != field.text) field = TextFieldValue(value)
    // Si se cierra el teclado (atrás o la flecha), el campo suelta el foco: así otro toque vuelve a seleccionar todo.
    val imeVisible = WindowInsets.isImeVisible
    var imeWasShown by remember { mutableStateOf(false) }
    LaunchedEffect(imeVisible, focused) {
        when {
            !focused -> imeWasShown = false
            imeVisible -> imeWasShown = true
            imeWasShown -> focus.clearFocus()
        }
    }
    val textAlign = if (inline) TextAlign.End else TextAlign.Start
    val fontSize = if (inline) 13.sp else if (underlined) 17.sp else 14.sp
    CompositionLocalProvider(LocalTextSelectionColors provides TextSelectionColors(p.accent, p.accent.copy(alpha = 0.4f))) {
        BasicTextField(
            field,
            { new ->
                val next = when {
                    new.text.length > maxLength -> field
                    // El toque que da el foco pone el cursor después; ese primer cambio de solo selección se vuelve "todo".
                    selectAll && new.text == field.text -> new.copy(selection = TextRange(0, new.text.length))
                    else -> new
                }
                selectAll = false
                if (next.text != field.text) onValueChange(next.text)
                field = next
            },
            singleLine = true,
            textStyle = TextStyle(
                color = if (inline && !focused) p.sub else p.text, fontSize = fontSize,
                fontFamily = MaterialTheme.typography.bodyMedium.fontFamily, textAlign = textAlign,
            ),
            cursorBrush = SolidColor(p.accent),
            visualTransformation = if (inline) CursorRoom else VisualTransformation.None,
            keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences, imeAction = ImeAction.Done),
            keyboardActions = KeyboardActions(onDone = { focus.clearFocus() }),
            modifier = modifier.focusRequester(focusRequester).onFocusChanged {
                if (it.isFocused && !focused) {
                    field = field.copy(selection = TextRange(0, field.text.length))
                    selectAll = true
                }
                focused = it.isFocused
            },
            decorationBox = { inner ->
                val box = if (inline) Modifier
                else if (underlined) Modifier.fillMaxWidth().heightIn(min = 52.dp).drawBehind {
                    drawLine(if (focused) p.accent else p.outline, Offset(0f, size.height), Offset(size.width, size.height), 1.dp.toPx())
                }
                else Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(p.raised).heightIn(min = 48.dp).padding(horizontal = 12.dp)
                Box(box, contentAlignment = if (inline) Alignment.CenterEnd else Alignment.CenterStart) {
                    if (field.text.isEmpty() && !focused) Text(placeholder, color = p.muted, fontSize = fontSize)
                    inner()
                }
            },
        )
    }
}

/**
 * Con el texto a la derecha, Compose deja el cursor dentro del campo y tapa la última letra ("hola" parecía "hold").
 * Un espacio fino al final, que no se puede seleccionar, le deja lugar.
 */
private object CursorRoom : VisualTransformation {
    override fun filter(text: AnnotatedString): TransformedText {
        val length = text.length
        return TransformedText(
            text + AnnotatedString(" "),
            object : OffsetMapping {
                override fun originalToTransformed(offset: Int) = offset
                override fun transformedToOriginal(offset: Int) = offset.coerceAtMost(length)
            },
        )
    }
}
