package com.app.alarmsets.games.balloons

import com.app.alarmsets.engine.model.Difficulty
import kotlin.random.Random

/** Posición del centro de un globo como fracción del cielo (0..1) y cuál de los 3 colores lleva. */
data class Balloon(val x: Float, val y: Float, val color: Int)

object BalloonSpawner {
    private const val COLS = 4
    private const val ROWS = 3

    fun count(difficulty: Difficulty) = when (difficulty) {
        Difficulty.EASY -> 3
        Difficulty.NORMAL -> 6
        Difficulty.HARD -> 10
    }

    /**
     * Cada globo va en una casilla distinta de una cuadrícula de 4 × 3, movido un poco al azar dentro de ella:
     * así nunca se tapan (un globo de 44×54dp en un cielo de ~300×230dp cabe en una casilla).
     */
    fun spawn(n: Int, random: Random): List<Balloon> {
        require(n <= COLS * ROWS)
        return (0 until COLS * ROWS).shuffled(random).take(n).mapIndexed { i, cell ->
            Balloon(
                x = 0.12f + (cell % COLS + 0.5f) * 0.76f / COLS + (random.nextFloat() - 0.5f) * 0.04f,
                y = 0.1f + (cell / COLS + 0.5f) * 0.8f / ROWS + (random.nextFloat() - 0.5f) * 0.03f,
                color = i % 3,
            )
        }
    }
}
