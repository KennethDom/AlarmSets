package com.app.alarmsets.games.tictactoe

import com.app.alarmsets.engine.model.Difficulty
import kotlin.random.Random

/** El usuario juega con O y empieza; la IA juega con X. */
object TicTacToeAi {
    const val USER = 'O'
    const val AI = 'X'
    private val lines = listOf(
        listOf(0, 1, 2), listOf(3, 4, 5), listOf(6, 7, 8), listOf(0, 3, 6),
        listOf(1, 4, 7), listOf(2, 5, 8), listOf(0, 4, 8), listOf(2, 4, 6),
    )

    fun wins(board: List<Char?>, mark: Char) = lines.any { line -> line.all { board[it] == mark } }

    private fun with(board: List<Char?>, i: Int, mark: Char) = board.toMutableList().also { it[i] = mark }

    fun blockChance(difficulty: Difficulty) = when (difficulty) {
        Difficulty.EASY -> 0f
        Difficulty.NORMAL -> 0.5f
        Difficulty.HARD -> 0.85f
    }

    /**
     * Casilla donde juega la IA, o null si no juega. Nunca completa su propia línea, así que el usuario nunca pierde.
     * "Bloquear" = jugar donde el usuario completaría una línea; si no bloquea, juega al azar.
     */
    fun move(board: List<Char?>, difficulty: Difficulty, random: Random): Int? {
        val safe = board.indices.filter { board[it] == null && !wins(with(board, it, AI), AI) }
        if (safe.isEmpty()) return null
        val blocks = safe.filter { wins(with(board, it, USER), USER) }
        if (blocks.isNotEmpty() && random.nextFloat() < blockChance(difficulty)) return blocks.random(random)
        return safe.random(random)
    }
}
