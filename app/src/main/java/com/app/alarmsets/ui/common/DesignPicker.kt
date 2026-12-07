package com.app.alarmsets.ui.common

import androidx.compose.foundation.Canvas
import com.app.alarmsets.ui.theme.pressScale
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.app.alarmsets.R
import com.app.alarmsets.designs.Design
import com.app.alarmsets.ui.theme.LocalPalette
import com.app.alarmsets.ui.theme.Palette

@Composable
fun designName(design: Design) = stringResource(
    when (design) {
        Design.CLASSIC -> R.string.design_classic
        Design.WIDE -> R.string.design_wide
        Design.PLAIN -> R.string.design_plain
    },
)

/** Los diseños en tarjetas lado a lado, cada una con una miniatura de su Inicio; se usa en el primer uso y en Ajustes. */
@Composable
fun DesignCards(selected: Design, onPick: (Design) -> Unit) {
    val p = LocalPalette.current
    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        Design.entries.forEach { design ->
            val on = design == selected
            val shape = RoundedCornerShape(16.dp)
            Column(
                Modifier
                    .weight(1f)
                    .pressScale()
                    .clip(shape)
                    .border(if (on) 2.dp else 1.dp, if (on) p.accent else p.divider, shape)
                    .background(if (on) p.raised else p.card)
                    .selectable(on, role = Role.RadioButton) { onPick(design) }
                    .padding(12.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                // Solo decoración: TalkBack lee el nombre.
                Canvas(Modifier.fillMaxWidth(0.8f).aspectRatio(0.55f).clearAndSetSemantics { }) { miniature(design, p) }
                Text(designName(design), Modifier.padding(top = 10.dp), fontSize = 15.sp)
            }
        }
    }
}

/** Un teléfono pequeño con el Inicio de cada diseño; las medidas van en fracciones del ancho. */
private fun DrawScope.miniature(design: Design, p: Palette) {
    val w = size.width
    val bottom = size.height / w
    val r = CornerRadius(w * 0.06f)
    val pill = CornerRadius(w)
    fun box(color: Color, x: Float, y: Float, bw: Float, bh: Float, round: CornerRadius = r) =
        drawRoundRect(color, Offset(w * x, w * y), Size(w * bw, w * bh), round)

    drawRoundRect(p.bg, cornerRadius = CornerRadius(w * 0.12f))
    when (design) {
        Design.CLASSIC -> {
            box(p.text, 0.1f, 0.14f, 0.45f, 0.07f)
            box(p.accent, 0.1f, 0.3f, 0.8f, 0.3f)
            box(p.card, 0.1f, 0.66f, 0.8f, 0.3f)
            box(p.card, 0.1f, 1.02f, 0.8f, 0.3f)
            box(p.card, 0.04f, bottom - 0.2f, 0.92f, 0.16f)
        }
        Design.WIDE -> {
            box(p.text, 0.18f, 0.3f, 0.64f, 0.1f)
            box(p.sub, 0.28f, 0.46f, 0.44f, 0.05f)
            box(p.raised, 0.1f, 0.72f, 0.36f, 0.09f, pill)
            box(p.card, 0.1f, 0.88f, 0.8f, 0.5f)
            box(p.accent, 0.16f, 0.95f, 0.4f, 0.08f)
            box(p.divider, 0.16f, 1.12f, 0.68f, 0.01f)
            box(p.sub, 0.16f, 1.19f, 0.4f, 0.08f)
            box(p.card, 0.25f, bottom - 0.2f, 0.5f, 0.12f, pill)
        }
        Design.PLAIN -> {
            box(p.text, 0.36f, 0.14f, 0.28f, 0.06f)
            box(p.text, 0.1f, 0.32f, 0.3f, 0.07f)
            for (i in 0..3) {
                val y = 0.48f + i * 0.24f
                box(if (i < 2) p.text else p.sub, 0.1f, y, 0.42f, 0.1f)
                box(if (i < 2) p.accent else p.raised, 0.68f, y + 0.01f, 0.2f, 0.08f, pill)
                box(p.divider, 0.1f, y + 0.17f, 0.8f, 0.01f)
            }
            box(p.card, 0.1f, bottom - 0.2f, 0.8f, 0.12f, pill)
        }
    }
    drawRoundRect(p.outline, cornerRadius = CornerRadius(w * 0.12f), style = Stroke(w * 0.02f))
}
