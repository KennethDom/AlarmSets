package com.app.alarmsets.games.math

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.app.alarmsets.R
import com.app.alarmsets.engine.model.Difficulty
import com.app.alarmsets.engine.model.GameIds
import com.app.alarmsets.games.DismissGame
import kotlinx.coroutines.launch
import kotlin.random.Random

private const val DELETE = "⌫"
private const val CHECK = "✓"
private val keys = listOf("1", "2", "3", "4", "5", "6", "7", "8", "9", DELETE, "0", CHECK)

object MathGame : DismissGame {
    override val id = GameIds.MATH
    override val supportedDifficulties = Difficulty.entries.toSet()

    @Composable
    override fun Content(difficulty: Difficulty, random: Random, onSolved: () -> Unit, onProgress: (Float) -> Unit) {
        val problems = remember { MathProblemGenerator.generate(difficulty, random) }
        var index by remember { mutableIntStateOf(0) }
        var input by remember { mutableStateOf("") }
        var wrong by remember { mutableStateOf(false) }
        val c = MaterialTheme.colorScheme
        val problem = problems[index]

        fun press(key: String) {
            when (key) {
                DELETE -> input = input.dropLast(1)
                CHECK -> {
                    if (input.toIntOrNull() == problem.answer) {
                        wrong = false
                        input = ""
                        if (index + 1 == problems.size) onSolved() else index++
                        onProgress(index.toFloat() / problems.size)
                    } else {
                        // Mal: se borra y se intenta la misma operación.
                        wrong = true
                        input = ""
                    }
                }
                else -> if (input.length < 3) {
                    input += key
                    wrong = false
                }
            }
        }

        Column {
            val header = stringResource(R.string.math_step, index + 1, problems.size) +
                if (wrong) " · " + stringResource(R.string.try_again) else ""
            Text(header, Modifier.padding(bottom = 10.dp), color = c.onSurfaceVariant, fontSize = 13.sp)
            Text(
                buildAnnotatedString {
                    append("${problem.a} ${if (problem.plus) "+" else "−"} ${problem.b} = ")
                    withStyle(SpanStyle(color = if (wrong) c.onSurfaceVariant else c.primary)) { append(input.ifEmpty { "?" }) }
                },
                Modifier.padding(bottom = 12.dp),
                fontSize = 28.sp, fontWeight = FontWeight.Medium,
            )
            keys.chunked(3).forEach { row ->
                Row(Modifier.padding(bottom = 6.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    row.forEach { key -> Key(key, Modifier.weight(1f)) { press(key) } }
                }
            }
        }
    }
}

/** Tecla que se pone salvia un instante al pulsarla, para que se note que se tocó. */
@Composable
private fun Key(key: String, modifier: Modifier, onClick: () -> Unit) {
    val c = MaterialTheme.colorScheme
    val flash = remember { Animatable(0f) }
    val scope = rememberCoroutineScope()
    val isCheck = key == CHECK
    val label = when (key) {
        DELETE -> stringResource(R.string.key_delete)
        CHECK -> stringResource(R.string.key_check)
        else -> key
    }
    Box(
        modifier
            .heightIn(min = 48.dp)
            .clip(RoundedCornerShape(10.dp))
            .background(if (isCheck) c.primary else lerp(c.surfaceContainerHighest, c.primary, flash.value))
            .clickable(role = Role.Button) {
                scope.launch {
                    flash.snapTo(1f)
                    flash.animateTo(0f, tween(300))
                }
                onClick()
            }
            .semantics { contentDescription = label },
        contentAlignment = Alignment.Center,
    ) {
        Text(
            key, fontSize = 17.sp, fontWeight = FontWeight.Medium,
            color = if (isCheck) c.onPrimary else lerp(c.onSurface, c.onPrimary, flash.value),
        )
    }
}
