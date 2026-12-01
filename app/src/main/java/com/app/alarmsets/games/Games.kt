package com.app.alarmsets.games

import androidx.compose.runtime.Composable
import com.app.alarmsets.engine.model.Difficulty
import com.app.alarmsets.engine.model.GameIds
import com.app.alarmsets.games.hold.HoldGame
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
    /** Traduce `design_default` al gesto del diseño activo. Null = id desconocido → `EMERGENCY_HOLD`. */
    fun resolve(id: String, designGestureId: String): DismissGame? =
        games[if (id == GameIds.DESIGN_DEFAULT) designGestureId else id]
}

@Module
@InstallIn(SingletonComponent::class)
object GamesModule {
    // Agregar un juego = un archivo nuevo más una línea aquí.
    @Provides
    fun games(): Map<String, @JvmSuppressWildcards DismissGame> = listOf<DismissGame>(HoldGame).associateBy { it.id }
}
