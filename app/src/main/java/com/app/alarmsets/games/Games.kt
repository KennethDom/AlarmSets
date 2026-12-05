package com.app.alarmsets.games

import androidx.compose.runtime.Composable
import com.app.alarmsets.engine.model.Difficulty
import com.app.alarmsets.engine.model.GameIds
import com.app.alarmsets.games.balloons.BalloonsGame
import com.app.alarmsets.games.gestures.SlideGesture
import com.app.alarmsets.games.hold.HoldGame
import com.app.alarmsets.games.math.MathGame
import com.app.alarmsets.games.tictactoe.TicTacToeGame
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.random.Random

/** Contrato común de todos los juegos para apagar la alarma. */
interface DismissGame {
    val id: String
    /** Vacío = el juego no tiene dificultad (gestos de diseño). */
    val supportedDifficulties: Set<Difficulty>

    @Composable
    fun Content(difficulty: Difficulty, random: Random, onSolved: () -> Unit, onProgress: (Float) -> Unit)
}

@Singleton
class GameRegistry @Inject constructor(private val games: Map<String, @JvmSuppressWildcards DismissGame>) {
    /**
     * Juegos que el usuario puede elegir: el gesto del diseño primero y luego los demás, en el orden del módulo.
     * Globos ya no se ofrece (decisión del autor, 2026-12-03), pero sigue registrado: las alarmas que lo usan siguen sonando con él.
     */
    val choices: List<String> = listOf(GameIds.DESIGN_DEFAULT) + games.keys.filterNot { GameIds.isGesture(it) || it == GameIds.BALLOONS }

    /** Traduce `design_default` al gesto del diseño activo. Null = id desconocido → `EMERGENCY_HOLD`. */
    fun resolve(id: String, designGestureId: String): DismissGame? =
        games[if (id == GameIds.DESIGN_DEFAULT) designGestureId else id]
}

@Module
@InstallIn(SingletonComponent::class)
object GamesModule {
    // Agregar un juego = un archivo nuevo más una línea aquí.
    @Provides
    fun games(): Map<String, @JvmSuppressWildcards DismissGame> = listOf(MathGame, TicTacToeGame, HoldGame, BalloonsGame, SlideGesture).associateBy { it.id }
}
