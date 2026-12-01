package com.app.alarmsets.games.math

import com.app.alarmsets.engine.model.Difficulty
import kotlin.random.Random

data class MathProblem(val a: Int, val plus: Boolean, val b: Int) {
    val answer get() = if (plus) a + b else a - b
}

/**
 * Tabla del plan: fácil 1 operación de 1 dígito, normal 2 de 2 dígitos, difícil 3 de 2 dígitos con llevada o préstamo.
 * Solo sumas y restas; nunca un resultado negativo ni un número 0.
 */
object MathProblemGenerator {
    fun count(difficulty: Difficulty) = when (difficulty) {
        Difficulty.EASY -> 1
        Difficulty.NORMAL -> 2
        Difficulty.HARD -> 3
    }

    fun generate(difficulty: Difficulty, random: Random): List<MathProblem> = List(count(difficulty)) { one(difficulty, random) }

    fun one(difficulty: Difficulty, random: Random): MathProblem {
        val plus = random.nextBoolean()
        return when (difficulty) {
            Difficulty.EASY ->
                if (plus) MathProblem(random.nextInt(1, 10), true, random.nextInt(1, 10))
                else random.nextInt(2, 10).let { a -> MathProblem(a, false, random.nextInt(1, a)) }
            Difficulty.NORMAL ->
                if (plus) MathProblem(random.nextInt(10, 100), true, random.nextInt(10, 100))
                else random.nextInt(11, 100).let { a -> MathProblem(a, false, random.nextInt(10, a)) }
            Difficulty.HARD -> generateSequence {
                if (plus) MathProblem(random.nextInt(10, 100), true, random.nextInt(10, 100))
                else random.nextInt(21, 100).let { a -> MathProblem(a, false, random.nextInt(10, a)) }
            }.first { needsCarry(it) }
        }
    }

    /** Suma con llevada (las unidades pasan de 9) o resta con préstamo (unidades de arriba menores). */
    fun needsCarry(p: MathProblem) = if (p.plus) p.a % 10 + p.b % 10 >= 10 else p.a % 10 < p.b % 10
}
