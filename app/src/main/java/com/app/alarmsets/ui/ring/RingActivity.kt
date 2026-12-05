package com.app.alarmsets.ui.ring

import android.content.Context
import android.os.Bundle
import android.os.SystemClock
import android.view.accessibility.AccessibilityManager
import androidx.activity.ComponentActivity
import androidx.activity.addCallback
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameMillis
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import com.app.alarmsets.R
import com.app.alarmsets.data.AlarmRepository
import com.app.alarmsets.data.SettingsRepository
import com.app.alarmsets.data.ThemeMode
import com.app.alarmsets.engine.AlarmReconciler
import com.app.alarmsets.engine.RingSessionController
import com.app.alarmsets.engine.Timeouts
import com.app.alarmsets.engine.model.Alarm
import com.app.alarmsets.engine.model.GameIds
import com.app.alarmsets.engine.model.Reason
import com.app.alarmsets.engine.model.RingSession
import com.app.alarmsets.engine.model.RingState
import com.app.alarmsets.games.GameRegistry
import com.app.alarmsets.platform.AppLanguage
import com.app.alarmsets.platform.showOverLockScreen
import com.app.alarmsets.ui.common.is24Hour
import com.app.alarmsets.ui.common.timeParts
import com.app.alarmsets.ui.theme.AlarmSetsTheme
import com.app.alarmsets.ui.theme.LocalPalette
import dagger.hilt.android.AndroidEntryPoint
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.delay
import java.time.LocalTime
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject
import kotlin.random.Random

// shortcut: hasta la fase 4 no hay diseños; se usa siempre el gesto del diseño base.
private const val BASE_DESIGN_GESTURE = "gesture_slide"
private const val FIRST_SESSION_WAIT_MS = 2_000L

sealed interface RingUi {
    data object Loading : RingUi
    data object Done : RingUi
    /** [title] = la etiqueta de la alarma o, si no tiene, el nombre de su grupo. */
    data class Active(val session: RingSession, val alarm: Alarm, val title: String) : RingUi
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
        .map { pair ->
            pair?.let { (s, a) ->
                RingUi.Active(s, a, a.label.ifEmpty { a.groupId?.let { repository.group(it)?.name }.orEmpty() })
            } ?: RingUi.Done
        }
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
    @Inject lateinit var settings: SettingsRepository

    override fun attachBaseContext(newBase: Context) = super.attachBaseContext(AppLanguage.wrap(newBase))

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        showOverLockScreen()
        enableEdgeToEdge()
        onBackPressedDispatcher.addCallback(this) { } // atrás no apaga la alarma
        setContent {
            val theme by settings.theme.collectAsStateWithLifecycle(initialValue = ThemeMode.SYSTEM)
            AlarmSetsTheme(theme) { RingScreen(onDone = ::finish) }
        }
    }
}

@Composable
private fun RingScreen(onDone: () -> Unit, vm: RingViewModel = hiltViewModel()) {
    val ui by vm.ui.collectAsStateWithLifecycle()
    var seenActive by remember { mutableStateOf(false) }
    // Surface da el color del texto (sin ella, el texto sin color propio sale negro).
    Surface(Modifier.fillMaxSize(), color = LocalPalette.current.bg) {
        Box(Modifier.fillMaxSize().systemBarsPadding()) {
        when (val state = ui) {
            RingUi.Loading -> Unit
            // La pantalla puede abrir antes de que se guarde la sesión: un primer "nada suena" espera un poco antes de cerrar.
            RingUi.Done -> LaunchedEffect(Unit) {
                if (!seenActive) delay(FIRST_SESSION_WAIT_MS)
                onDone()
            }
            is RingUi.Active -> {
                SideEffect { seenActive = true }
                Ringing(state.session, state.alarm, state.title, vm)
            }
        }
        }
    }
}

@Composable
private fun BoxScope.Ringing(session: RingSession, alarm: Alarm, title: String, vm: RingViewModel) {
    val context = LocalContext.current
    val p = LocalPalette.current
    val talkBack = remember {
        context.getSystemService(AccessibilityManager::class.java).isTouchExplorationEnabled
    }
    // Sin desplazamiento: arrastrar en el juego (deslizar, globos) no debe mover la pantalla.
    Column(Modifier.fillMaxSize().padding(16.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Text(title, Modifier.padding(top = 20.dp), color = p.sub, fontSize = 14.sp)
        // La hora actual, no la de la alarma: al posponer o tras esperar en cola ya no son la misma.
        val clock by produceState(LocalTime.now()) {
            while (true) {
                delay(60_000 - System.currentTimeMillis() % 60_000) // justo al cambiar el minuto
                value = LocalTime.now()
            }
        }
        val (time, amPm) = timeParts(clock.hour, clock.minute, is24Hour())
        Text(
            buildAnnotatedString {
                append(time)
                if (amPm != null) withStyle(SpanStyle(fontSize = 22.sp, color = p.sub)) { append(" $amPm") }
            },
            Modifier.padding(top = 6.dp, bottom = 10.dp), fontSize = 76.sp, lineHeight = 80.sp, letterSpacing = (-1).sp,
        )
        Box(Modifier.size(56.dp, 2.dp).background(p.accent))

        Column(
            Modifier.fillMaxWidth().padding(top = 26.dp).background(p.card, RoundedCornerShape(18.dp)).padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            if (session.state == RingState.EMERGENCY_HOLD) {
                EmergencyHoldScreen(onSolved = { vm.solved(alarm.id) })
            } else {
                // Con TalkBack, el único juego que se puede usar con lector de pantalla es "mantener presionado".
                val gameId = if (talkBack) GameIds.HOLD else alarm.dismissGameId
                val game = vm.games.resolve(gameId, BASE_DESIGN_GESTURE)
                if (game == null) {
                    LaunchedEffect(alarm.id) { vm.gameMissing(alarm.id) }
                } else {
                    // La clave reinicia el juego cuando baja la dificultad.
                    key(session.currentDifficulty, session.timeoutCount) {
                        game.Content(session.currentDifficulty, remember { Random.Default }, { vm.solved(alarm.id) }, {})
                    }
                }
            }
        }

        Spacer(Modifier.weight(1f).heightIn(min = 16.dp))
        if (session.snoozeCount < alarm.snoozeMax) {
            // Al tocarlo se pone en salvia un momento, para que se vea que sí se pospuso, y luego se pospone.
            var snoozing by remember { mutableStateOf(false) }
            LaunchedEffect(snoozing) {
                if (snoozing) {
                    delay(SNOOZE_FLASH_MS)
                    vm.snooze(alarm.id)
                }
            }
            Text(
                stringResource(R.string.snooze, alarm.snoozeMinutes, alarm.snoozeMax - session.snoozeCount),
                Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .then(if (snoozing) Modifier.background(p.accent) else Modifier)
                    .border(1.dp, if (snoozing) p.accent else p.outline, RoundedCornerShape(14.dp))
                    .clickable(role = Role.Button, enabled = !snoozing) { snoozing = true }
                    .heightIn(min = 48.dp)
                    .padding(13.dp),
                color = if (snoozing) p.onAccent else p.sub, fontSize = 14.sp, textAlign = TextAlign.Center,
            )
        }
    }
    if (session.state != RingState.EMERGENCY_HOLD) {
        session.timerEndsAt?.let {
            Countdown(it, Timeouts.gameMillis(alarm.dismissGameId, session.currentDifficulty), Modifier.align(Alignment.TopStart).padding(16.dp))
        }
    }
}

private const val SNOOZE_FLASH_MS = 350L

/** Anillo pequeño con los segundos en medio; se va vaciando mientras pasa el tiempo para resolver. */
@Composable
private fun Countdown(endsAt: Long, totalMs: Long, modifier: Modifier) {
    val now by produceState(SystemClock.elapsedRealtime(), endsAt) {
        while (true) withFrameMillis { value = SystemClock.elapsedRealtime() }
    }
    val leftMs = (endsAt - now).coerceAtLeast(0)
    val seconds = ((leftMs + 999) / 1000).toInt()
    val p = LocalPalette.current
    val label = pluralStringResource(R.plurals.seconds_left, seconds, seconds)
    Box(modifier.size(28.dp).semantics { contentDescription = label }, contentAlignment = Alignment.Center) {
        Canvas(Modifier.fillMaxSize()) {
            val stroke = Stroke(2.5.dp.toPx(), cap = StrokeCap.Round)
            drawArc(p.raised, 0f, 360f, false, style = stroke)
            drawArc(p.accent, -90f, 360f * leftMs / totalMs, false, style = stroke)
        }
        Text("$seconds", fontSize = 10.sp, fontWeight = FontWeight.Medium)
    }
}
