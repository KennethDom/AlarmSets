package com.app.alarmsets.games.tictactoe

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.keyframes
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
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
import com.app.alarmsets.games.tictactoe.TicTacToeAi.AI
import com.app.alarmsets.games.tictactoe.TicTacToeAi.USER
import kotlinx.coroutines.delay
import kotlin.random.Random

object TicTacToeGame : DismissGame {
    override val id = GameIds.TICTACTOE
    override val supportedDifficulties = Difficulty.entries.toSet()

    @Composable
    override fun Content(difficulty: Difficulty, random: Random, onSolved: () -> Unit, onProgress: (Float) -> Unit) {
        val board = remember { mutableStateListOf<Char?>(*arrayOfNulls(9)) }
        // Tras 2 empates seguidos la siguiente partida baja un nivel; es interno del juego, no cambia la sesión.
        var level by remember { mutableStateOf(difficulty) }
        var draws by remember { mutableIntStateOf(0) }
        var message by remember { mutableStateOf(R.string.ttt_you_are_o) }
        var aiTurn by remember { mutableStateOf(false) }
        var lastTap by remember { mutableIntStateOf(-1) }
        var tapCount by remember { mutableIntStateOf(0) }

        LaunchedEffect(aiTurn) {
            if (!aiTurn) return@LaunchedEffect
            delay(250) // que se vea la jugada del usuario antes de la de la IA
            TicTacToeAi.move(board, level, random)?.let { board[it] = AI }
            if (board.all { it != null }) {
                draws++
                if (draws >= 2) {
                    level = level.easier() ?: level
                    draws = 0
                }
                board.indices.forEach { board[it] = null }
                message = R.string.ttt_draw
            } else {
                message = R.string.ttt_your_turn
            }
            aiTurn = false
        }

        Column {
            Text(stringResource(message), Modifier.padding(bottom = 10.dp), color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 13.sp)
            for (r in 0..2) {
                Row(Modifier.padding(bottom = 6.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    for (col in 0..2) {
                        val i = r * 3 + col
                        Cell(board[i], i, hop = if (lastTap == i) tapCount else 0, Modifier.weight(1f)) {
                            if (board[i] != null || aiTurn) return@Cell
                            board[i] = USER
                            lastTap = i
                            tapCount++
                            if (TicTacToeAi.wins(board, USER)) onSolved() else aiTurn = true
                        }
                    }
                }
            }
        }
    }
}

/** Casilla del gato; [hop] cambia cada vez que el usuario la toca y la hace saltar un poquito. */
@Composable
private fun Cell(mark: Char?, index: Int, hop: Int, modifier: Modifier, onClick: () -> Unit) {
    val c = MaterialTheme.colorScheme
    val jump = remember { Animatable(0f) }
    val lift = with(LocalDensity.current) { 4.dp.toPx() }
    LaunchedEffect(hop) {
        if (hop == 0) return@LaunchedEffect
        jump.animateTo(0f, keyframes { durationMillis = 220; 1f at 110 })
    }
    val label = stringResource(R.string.ttt_cell, index + 1)
    Box(
        modifier
            .aspectRatio(1f)
            .graphicsLayer {
                translationY = -lift * jump.value
                scaleX = 1f + 0.04f * jump.value
                scaleY = 1f + 0.04f * jump.value
            }
            .clip(RoundedCornerShape(12.dp))
            .background(c.surfaceContainerHighest)
            .clickable(enabled = mark == null, role = Role.Button, onClick = onClick)
            .semantics { contentDescription = label + (mark?.let { " $it" } ?: "") },
        contentAlignment = Alignment.Center,
    ) {
        if (mark != null) Text(mark.toString(), fontSize = 38.sp, color = if (mark == AI) c.onSurfaceVariant else c.onSurface)
    }
}
