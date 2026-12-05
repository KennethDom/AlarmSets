package com.app.alarmsets.games

import com.app.alarmsets.engine.model.Difficulty
import com.app.alarmsets.engine.model.GameIds
import com.app.alarmsets.games.balloons.BalloonSpawner
import com.app.alarmsets.games.gestures.SlideGesture
import com.app.alarmsets.games.math.MathProblemGenerator
import com.app.alarmsets.games.tictactoe.TicTacToeAi
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.abs
import kotlin.random.Random

class GamesLogicTest {
    @Test fun choicesAreTheFourCardsAndBalloonsStillResolves() {
        val registry = GameRegistry(GamesModule.games())
        assertEquals(listOf(GameIds.DESIGN_DEFAULT, GameIds.MATH, GameIds.TICTACTOE, GameIds.HOLD), registry.choices)
        assertEquals("una alarma vieja con globos sigue sonando con globos", GameIds.BALLOONS, registry.resolve(GameIds.BALLOONS, SlideGesture.id)?.id)
    }

    @Test fun mathFollowsTheTable() {
        val r = Random(1)
        repeat(500) {
            Difficulty.entries.forEach { d ->
                val list = MathProblemGenerator.generate(d, r)
                assertEquals(MathProblemGenerator.count(d), list.size)
                list.forEach { p ->
                    assertTrue("$p", p.a > 0 && p.b > 0 && p.answer > 0)
                    val digits = if (d == Difficulty.EASY) 1..9 else 10..99
                    assertTrue("$p", p.a in digits && p.b in digits)
                    if (d == Difficulty.HARD) assertTrue("$p", MathProblemGenerator.needsCarry(p))
                }
            }
        }
    }

    @Test fun aiBlocksWhenItMustAndNeverWins() {
        val o = TicTacToeAi.USER
        val x = TicTacToeAi.AI
        // El usuario tiene dos en la fila de arriba; en difícil casi siempre bloquea en la casilla 2.
        val board = listOf(o, o, null, null, x, null, null, null, null)
        val blocks = (1..200).count { TicTacToeAi.move(board, Difficulty.HARD, Random(it)) == 2 }
        assertTrue("bloqueó $blocks de 200", blocks in 150..195)
        // La IA tiene dos en la columna del centro: nunca juega la casilla que la completa.
        val almost = listOf(o, x, o, null, x, null, o, null, null)
        repeat(200) { assertTrue(TicTacToeAi.move(almost, Difficulty.HARD, Random(it)) != 7) }
        // Si la única casilla libre completaría su línea, no juega.
        val forced = listOf(o, x, o, o, x, o, x, null, x)
        assertEquals(null, TicTacToeAi.move(forced, Difficulty.HARD, Random(0)))
        assertFalse(TicTacToeAi.wins(forced, x))
    }

    @Test fun aiNeverWinsAndGoodPlayerWinsWithinFourGames() {
        Difficulty.entries.forEach { start ->
            val random = Random(42)
            repeat(1000) { session ->
                val games = gamesUntilWin(start, random)
                assertTrue("$start sesión $session: $games partidas", games <= 4)
            }
        }
    }

    /** Juega como TicTacToeGame: tras 2 empates seguidos la partida siguiente baja un nivel. */
    private fun gamesUntilWin(start: Difficulty, random: Random): Int {
        var level = start
        var draws = 0
        for (game in 1..20) {
            val board = MutableList<Char?>(9) { null }
            while (true) {
                board[goodMove(board)] = TicTacToeAi.USER
                if (TicTacToeAi.wins(board, TicTacToeAi.USER)) return game
                TicTacToeAi.move(board, level, random)?.let { board[it] = TicTacToeAi.AI }
                assertFalse("la IA ganó", TicTacToeAi.wins(board, TicTacToeAi.AI))
                if (board.all { it != null }) break
            }
            if (++draws >= 2) {
                level = level.easier() ?: level
                draws = 0
            }
        }
        return Int.MAX_VALUE
    }

    /** Un jugador que juega bien: gana si puede; si no, la casilla que le deja más líneas a una de ganar. */
    private fun goodMove(board: List<Char?>): Int {
        val free = board.indices.filter { board[it] == null }
        fun after(i: Int) = board.toMutableList().also { it[i] = TicTacToeAi.USER }
        free.firstOrNull { TicTacToeAi.wins(after(it), TicTacToeAi.USER) }?.let { return it }
        return free.maxBy { i ->
            val next = after(i)
            free.count { j -> j != i && TicTacToeAi.wins(next.toMutableList().also { it[j] = TicTacToeAi.USER }, TicTacToeAi.USER) }
        }
    }

    @Test fun balloonCountPerDifficulty() {
        assertEquals(3, BalloonSpawner.count(Difficulty.EASY))
        assertEquals(6, BalloonSpawner.count(Difficulty.NORMAL))
        assertEquals(10, BalloonSpawner.count(Difficulty.HARD))
    }

    @Test fun balloonsDoNotOverlap() {
        Difficulty.entries.forEach { d ->
            repeat(50) { seed ->
                val n = BalloonSpawner.count(d)
                val list = BalloonSpawner.spawn(n, Random(seed))
                assertEquals(n, list.size)
                list.forEach { assertTrue(it.x in 0f..1f && it.y in 0f..1f) }
                // Sin encimarse: separados al menos un ancho (44/300) o un alto (54/230) de globo.
                for (a in list.indices) for (b in a + 1 until list.size) {
                    val dx = abs(list[a].x - list[b].x)
                    val dy = abs(list[a].y - list[b].y)
                    assertTrue("$a $b", dx >= 44f / 300 || dy >= 54f / 230)
                }
            }
        }
    }
}
