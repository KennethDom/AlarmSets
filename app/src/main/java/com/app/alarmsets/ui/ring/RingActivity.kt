package com.app.alarmsets.ui.ring

import android.os.Bundle
import android.os.SystemClock
import android.view.accessibility.AccessibilityManager
import androidx.activity.ComponentActivity
import androidx.activity.addCallback
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import com.app.alarmsets.R
import com.app.alarmsets.data.AlarmRepository
import com.app.alarmsets.engine.AlarmReconciler
import com.app.alarmsets.engine.RingSessionController
import com.app.alarmsets.engine.Timeouts
import com.app.alarmsets.engine.model.Alarm
import com.app.alarmsets.engine.model.GameIds
import com.app.alarmsets.engine.model.Reason
import com.app.alarmsets.engine.model.RingSession
import com.app.alarmsets.engine.model.RingState
import com.app.alarmsets.games.GameRegistry
import com.app.alarmsets.platform.showOverLockScreen
import com.app.alarmsets.ui.theme.AlarmSetsTheme
import dagger.hilt.android.AndroidEntryPoint
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject
import kotlin.random.Random

// shortcut: hasta la fase 4 no hay diseños; el gesto del diseño base todavía no existe y cae en EMERGENCY_HOLD.
private const val BASE_DESIGN_GESTURE = "gesture_slide"

sealed interface RingUi {
    data object Loading : RingUi
    data object Done : RingUi
    data class Active(val session: RingSession, val alarm: Alarm) : RingUi
}

@HiltViewModel
class RingViewModel @Inject constructor(
    repository: AlarmRepository,
    private val controller: RingSessionController,
    private val reconciler: AlarmReconciler,
    val games: GameRegistry,
    private val appScope: CoroutineScope, // las acciones terminan aunque la pantalla se cierre
) : ViewModel() {
    val ui = repository.activeRinging
        .map { it?.let { (s, a) -> RingUi.Active(s, a) } ?: RingUi.Done }
        .stateIn(viewModelScope, SharingStarted.Eagerly, RingUi.Loading)

    fun solved(id: Long) = appScope.launch {
        controller.onSolved(id)
        reconciler.reconcile(Reason.DATA_CHANGED)
    }

    fun snooze(id: Long) = appScope.launch {
        controller.onSnooze(id)
        reconciler.reconcile(Reason.DATA_CHANGED)
    }

    fun gameMissing(id: Long) = appScope.launch { controller.onGameMissing(id) }
}

@AndroidEntryPoint
class RingActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        showOverLockScreen()
        onBackPressedDispatcher.addCallback(this) { } // atrás no apaga la alarma
        setContent { AlarmSetsTheme { RingScreen(onDone = ::finish) } }
    }
}

@Composable
private fun RingScreen(onDone: () -> Unit, vm: RingViewModel = hiltViewModel()) {
    val ui by vm.ui.collectAsStateWithLifecycle()
    Surface(Modifier.fillMaxSize()) {
        when (val state = ui) {
            RingUi.Loading -> Unit
            RingUi.Done -> LaunchedEffect(Unit) { onDone() }
            is RingUi.Active -> Ringing(state.session, state.alarm, vm)
        }
    }
}

@Composable
private fun Ringing(session: RingSession, alarm: Alarm, vm: RingViewModel) {
    val context = LocalContext.current
    val talkBack = remember {
        context.getSystemService(AccessibilityManager::class.java).isTouchExplorationEnabled
    }
    Column(
        Modifier.fillMaxSize().padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.SpaceEvenly,
    ) {
        Text("%02d:%02d".format(alarm.hour, alarm.minute), style = MaterialTheme.typography.displayLarge)
        if (alarm.label.isNotEmpty()) Text(alarm.label, style = MaterialTheme.typography.titleLarge)

        if (session.state == RingState.EMERGENCY_HOLD) {
            EmergencyHoldScreen(onSolved = { vm.solved(alarm.id) })
        } else {
            session.timerEndsAt?.let { Countdown(it, Timeouts.gameMillis(alarm.dismissGameId, session.currentDifficulty)) }
            // Con TalkBack, el único juego que se puede usar con lector de pantalla es "mantener presionado".
            val gameId = if (talkBack) GameIds.HOLD else alarm.dismissGameId
            val game = vm.games.resolve(gameId, BASE_DESIGN_GESTURE)
            if (game == null) {
                LaunchedEffect(alarm.id) { vm.gameMissing(alarm.id) }
            } else {
                // La clave reinicia el juego cuando baja la dificultad.
                androidx.compose.runtime.key(session.currentDifficulty, session.timeoutCount) {
                    game.Content(session.currentDifficulty, remember { Random.Default }, { vm.solved(alarm.id) }, {})
                }
            }
        }

        if (session.snoozeCount < alarm.snoozeMax) {
            OutlinedButton(onClick = { vm.snooze(alarm.id) }) {
                Text(stringResource(R.string.snooze, alarm.snoozeMinutes, alarm.snoozeMax - session.snoozeCount))
            }
        }
    }
}

@Composable
private fun Countdown(endsAt: Long, totalMs: Long) {
    var now by remember { mutableLongStateOf(SystemClock.elapsedRealtime()) }
    LaunchedEffect(endsAt) {
        while (true) {
            now = SystemClock.elapsedRealtime()
            delay(250)
        }
    }
    val left = ((endsAt - now) / 1000).coerceAtLeast(0)
    Box(contentAlignment = Alignment.Center) {
        CircularProgressIndicator(progress = { left * 1000f / totalMs }, Modifier.size(72.dp))
        Text("$left", style = MaterialTheme.typography.titleLarge)
    }
}
