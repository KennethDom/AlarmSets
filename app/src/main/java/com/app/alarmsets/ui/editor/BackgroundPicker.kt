package com.app.alarmsets.ui.editor

import androidx.compose.foundation.border
import com.app.alarmsets.ui.theme.pressScale
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.app.alarmsets.R
import com.app.alarmsets.ui.ring.Backdrop
import com.app.alarmsets.ui.theme.LocalPalette
import com.app.alarmsets.ui.theme.RingBackdrops
import com.app.alarmsets.ui.theme.RingText

@Composable
fun backgroundName(id: String) = stringResource(
    when (id) {
        "sage" -> R.string.bg_sage
        "dawn" -> R.string.bg_dawn
        "ember" -> R.string.bg_ember
        "night" -> R.string.bg_night
        else -> R.string.bg_dusk
    },
)

/** "Fondo de la alarma" (solo diseño Amplio): miniaturas de cada fondo de 3 en 3, con su nombre encima. */
@Composable
fun BackgroundDialog(selected: String, onPick: (String) -> Unit, onDismiss: () -> Unit) {
    val p = LocalPalette.current
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.ring_background), style = MaterialTheme.typography.titleMedium) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                RingBackdrops.entries.chunked(3).forEach { row ->
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        row.forEach { (id, backdrop) ->
                            val on = id == selected
                            val shape = RoundedCornerShape(14.dp)
                            Box(
                                Modifier
                                    .weight(1f)
                                    .aspectRatio(0.6f)
                                    .pressScale()
                                    .clip(shape)
                                    .border(if (on) 3.dp else 1.dp, if (on) p.accent else p.divider, shape)
                                    .selectable(on, role = Role.RadioButton) { onPick(id) },
                                contentAlignment = Alignment.TopCenter,
                            ) {
                                Backdrop(backdrop, Modifier.fillMaxSize())
                                Text(backgroundName(id), Modifier.padding(top = 10.dp), color = RingText, fontSize = 12.sp)
                            }
                        }
                        repeat(3 - row.size) { Spacer(Modifier.weight(1f)) }
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.ok)) } },
    )
}
