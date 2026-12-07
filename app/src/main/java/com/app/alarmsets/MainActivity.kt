package com.app.alarmsets

import androidx.compose.foundation.shape.RoundedCornerShape
import android.content.ComponentName
import com.app.alarmsets.ui.theme.pressScale
import android.content.Context
import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import com.app.alarmsets.designs.Design
import com.app.alarmsets.ui.theme.LocalDesign
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.indication
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.lifecycleScope
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.app.alarmsets.data.AlarmRepository
import com.app.alarmsets.data.SettingsRepository
import com.app.alarmsets.engine.AlarmReconciler
import com.app.alarmsets.engine.model.Reason
import com.app.alarmsets.platform.Actions
import com.app.alarmsets.platform.AppLanguage
import com.app.alarmsets.ui.add.AddScreen
import com.app.alarmsets.ui.add.EditAlarmScreen
import com.app.alarmsets.ui.common.NoticeHost
import com.app.alarmsets.ui.common.AnimatedTabIcon
import com.app.alarmsets.ui.common.TabIcon
import com.app.alarmsets.ui.home.HomeScreen
import com.app.alarmsets.ui.onboarding.OnboardingScreen
import com.app.alarmsets.ui.settings.SettingsScreen
import com.app.alarmsets.ui.status.StatusScreen
import com.app.alarmsets.ui.theme.AlarmSetsTheme
import com.app.alarmsets.ui.theme.LocalPalette
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import javax.inject.Inject

private const val HOME = "home"
private const val ADD = "add"
private const val SETTINGS = "settings"
private const val ONBOARDING = "onboarding"

@AndroidEntryPoint
class MainActivity : ComponentActivity() {
    @Inject lateinit var reconciler: AlarmReconciler
    @Inject lateinit var repository: AlarmRepository
    @Inject lateinit var settings: SettingsRepository

    override fun attachBaseContext(newBase: Context) = super.attachBaseContext(AppLanguage.wrap(newBase))

    /** La notificación "no sonó" pidió abrir la pantalla de estado. */
    private var openStatus by mutableStateOf(false)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (savedInstanceState == null) openStatus = intent.getBooleanExtra(Actions.EXTRA_OPEN_STATUS, false)
        enableEdgeToEdge()
        setContent {
            val theme by settings.theme.collectAsStateWithLifecycle(initialValue = null)
            val design by settings.design.collectAsStateWithLifecycle(initialValue = null)
            val onboarded by settings.onboarded.collectAsStateWithLifecycle(initialValue = null)
            val ready = onboarded ?: return@setContent
            // Se decide una vez: al terminar el primer uso, la navegación ya lo saca de ahí.
            val start = rememberSaveable { if (ready) HOME else ONBOARDING }
            AlarmSetsTheme(theme ?: return@setContent, design ?: return@setContent) {
                App(start, openStatus = openStatus, onStatusOpened = { openStatus = false })
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        if (intent.getBooleanExtra(Actions.EXTRA_OPEN_STATUS, false)) openStatus = true
    }

    override fun onStart() {
        super.onStart()
        lifecycleScope.launch {
            // Sin cancelar: si la pantalla se cierra a medias, Android y la lista de programadas quedarían distintas.
            withContext(NonCancellable) { reconciler.reconcile(Reason.APP_OPEN) }
            // Si la pantalla que suena no apareció (sin notificaciones o sin pantalla completa), se abre aquí.
            if (repository.activeRinging.first() != null) {
                startActivity(Intent().setComponent(ComponentName(this@MainActivity, Actions.RING_ACTIVITY)))
            }
        }
    }
}

@Composable
private fun App(start: String, openStatus: Boolean, onStatusOpened: () -> Unit) {
    val nav = rememberNavController()
    val route = nav.currentBackStackEntryAsState().value?.destination?.route
    // Si llegó durante el primer uso, espera a que termine: así no se pierde ni corta el primer uso.
    if (openStatus && route != null && route != ONBOARDING) {
        LaunchedEffect(Unit) {
            nav.navigate("status") { launchSingleTop = true }
            onStatusOpened()
        }
    }
    Scaffold(
        containerColor = LocalPalette.current.bg,
        bottomBar = {
            if (route in listOf(HOME, ADD, SETTINGS)) {
                if (LocalDesign.current != Design.CLASSIC) PillBar(route!!) { nav.goTab(it) } else BottomBar(route!!) { nav.goTab(it) }
            }
        },
    ) { padding ->
        val m = Modifier.padding(padding)
        NavHost(nav, startDestination = start) {
            composable(ONBOARDING) {
                OnboardingScreen(
                    onDone = { nav.navigate(HOME) { popUpTo(ONBOARDING) { inclusive = true } } },
                    modifier = m,
                )
            }
            composable(HOME) {
                HomeScreen(
                    onNewAlarm = { groupId -> nav.navigate("editor?groupId=${groupId ?: -1}") },
                    onStatus = { nav.navigate("status") },
                    modifier = m,
                )
            }
            composable(ADD) { AddScreen(onDone = { nav.goTab(HOME) }, modifier = m) }
            composable(SETTINGS) { SettingsScreen(onStatus = { nav.navigate("status") }, modifier = m) }
            composable(
                "editor?alarmId={alarmId}&groupId={groupId}",
                arguments = listOf(
                    navArgument("alarmId") { type = NavType.LongType; defaultValue = -1L },
                    navArgument("groupId") { type = NavType.LongType; defaultValue = -1L },
                ),
            ) { EditAlarmScreen(onDone = { nav.popBackStack() }, modifier = m) }
            composable("status") { StatusScreen(onBack = { nav.popBackStack() }, modifier = m) }
        }
        NoticeHost(Modifier.fillMaxSize().padding(padding).wrapContentHeight(Alignment.Bottom))
    }
}

private fun NavHostController.goTab(route: String) = navigate(route) {
    popUpTo(HOME) { saveState = true }
    launchSingleTop = true
    restoreState = true
}

/** Barra de abajo: Inicio, Agregar (círculo salvia que sobresale) y Ajustes. */
@Composable
private fun BottomBar(selected: String, onSelect: (String) -> Unit) {
    val p = LocalPalette.current
    Box(Modifier.fillMaxWidth()) {
        Column(Modifier.matchParentSize().padding(top = 24.dp).background(p.card)) { HorizontalDivider(color = p.divider) }
        Row(Modifier.fillMaxWidth().navigationBarsPadding().padding(start = 8.dp, end = 8.dp, bottom = 12.dp), verticalAlignment = Alignment.Bottom) {
            NavItem(TabIcon.HOME, stringResource(R.string.tab_home), selected == HOME) { onSelect(HOME) }
            NavItem(TabIcon.ADD, stringResource(R.string.tab_add), selected == ADD, big = true) { onSelect(ADD) }
            NavItem(TabIcon.SETTINGS, stringResource(R.string.tab_settings), selected == SETTINGS) { onSelect(SETTINGS) }
        }
    }
}

@Composable
private fun RowScope.NavItem(icon: TabIcon, label: String, selected: Boolean, big: Boolean = false, onClick: () -> Unit) {
    val p = LocalPalette.current
    var taps by remember { mutableIntStateOf(0) }
    val interaction = remember { MutableInteractionSource() }
    Column(
        Modifier
            .weight(1f)
            .pressScale()
            .clip(RoundedCornerShape(16.dp))
            // En el botón grande el tinte va solo en el círculo verde: en toda la columna se veía un recuadro gris.
            .selectable(selected, interaction, if (big) null else LocalIndication.current, role = Role.Tab) { taps++; onClick() }
            .padding(top = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        if (big) {
            // Anillo del color de la barra alrededor del círculo, como en la maqueta.
            Box(Modifier.size(66.dp).background(p.card, CircleShape), contentAlignment = Alignment.Center) {
                Box(
                    Modifier.size(54.dp).clip(CircleShape).background(p.accent).indication(interaction, LocalIndication.current),
                    contentAlignment = Alignment.Center,
                ) {
                    AnimatedTabIcon(icon, taps, p.onAccent, Modifier.size(24.dp))
                }
            }
        } else {
            Box(Modifier.size(38.dp).background(if (selected) p.accent else p.card, CircleShape), contentAlignment = Alignment.Center) {
                AnimatedTabIcon(icon, taps, if (selected) p.onAccent else p.muted, Modifier.size(22.dp))
            }
        }
        Text(label, Modifier.padding(top = 2.dp), color = if (selected) p.accent else p.muted, fontSize = 12.sp)
    }
}

private val tabs = listOf(Triple(HOME, TabIcon.HOME, R.string.tab_home), Triple(ADD, TabIcon.ADD, R.string.tab_add), Triple(SETTINGS, TabIcon.SETTINGS, R.string.tab_settings))

/** Barra del diseño Amplio: una píldora flotante solo con íconos; la pestaña actual va en otra píldora más clara. */
@Composable
private fun PillBar(selected: String, onSelect: (String) -> Unit) {
    val p = LocalPalette.current
    Box(Modifier.fillMaxWidth().navigationBarsPadding().padding(top = 8.dp, bottom = 12.dp), contentAlignment = Alignment.Center) {
        Row(Modifier.clip(CircleShape).background(p.card).padding(6.dp), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            tabs.forEach { (route, icon, label) ->
                val on = route == selected
                var taps by remember { mutableIntStateOf(0) }
                val name = stringResource(label)
                Box(
                    Modifier
                        .pressScale()
                        .clip(CircleShape)
                        .background(if (on) p.raised else Color.Transparent)
                        .selectable(on, role = Role.Tab) { taps++; onSelect(route) }
                        .semantics { contentDescription = name }
                        .size(width = 76.dp, height = 48.dp),
                    contentAlignment = Alignment.Center,
                ) { AnimatedTabIcon(icon, taps, if (on) p.accent else p.sub, Modifier.size(24.dp)) }
            }
        }
    }
}
