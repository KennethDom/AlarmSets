package com.app.alarmsets.ui.onboarding

import androidx.activity.compose.BackHandler
import androidx.activity.compose.LocalActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.Path
import androidx.compose.ui.graphics.vector.addPathNodes
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.app.alarmsets.R
import com.app.alarmsets.data.AlarmRepository
import com.app.alarmsets.data.SettingsRepository
import com.app.alarmsets.engine.model.Difficulty
import com.app.alarmsets.engine.model.GameIds
import com.app.alarmsets.games.gestures.SlideGesture
import com.app.alarmsets.platform.AppLanguage
import com.app.alarmsets.platform.HealthCheck
import com.app.alarmsets.platform.HealthItem
import com.app.alarmsets.ui.common.LineIcons
import com.app.alarmsets.ui.common.PrimaryButton
import com.app.alarmsets.ui.common.appLanguages
import com.app.alarmsets.ui.common.currentLanguageTag
import com.app.alarmsets.ui.common.gameName
import com.app.alarmsets.ui.theme.LocalPalette
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.launch
import javax.inject.Inject
import kotlin.random.Random

@HiltViewModel
class OnboardingViewModel @Inject constructor(
    private val repository: AlarmRepository,
    private val settings: SettingsRepository,
    val health: HealthCheck,
) : ViewModel() {
    /** Permisos que faltan, uno por pantalla (el volumen no es un permiso). */
    fun missingPermissions(): List<HealthItem> = health.items().filter { !it.ok && it.key != "volume" }

    /** Crea los grupos vacíos según el uso elegido (tabla de valores por defecto del plan). */
    suspend fun createGroups(groups: List<Pair<String, String>>) =
        groups.forEach { (name, icon) -> repository.createGroup(name, icon, emptyList()) }

    suspend fun finish(game: String) = settings.finishOnboarding(game)

    val permissionsOnly = settings.permissionsOnly
    suspend fun finishPermissionsOnly() = settings.finishPermissionsOnly()
}

private const val USE_SCHOOL = 0
private const val USE_WORK = 1
private const val USE_BOTH = 2
private const val USE_NONE = -1
private const val FIRST_PERMISSION_PAGE = 4
private val onboardingGames = listOf(GameIds.DESIGN_DEFAULT, GameIds.MATH, GameIds.TICTACTOE, GameIds.BALLOONS, GameIds.HOLD)

/**
 * Primer uso: bienvenida, idioma, uso, juego y un permiso por pantalla. Sin alarmas: solo crea los grupos vacíos.
 * Tras restaurar una copia solo muestra los permisos.
 * Sale en el idioma del teléfono hasta que se elige otro.
 */
@Composable
fun OnboardingScreen(onDone: () -> Unit, modifier: Modifier = Modifier, vm: OnboardingViewModel = hiltViewModel()) {
    val permissionsOnly = vm.permissionsOnly.collectAsStateWithLifecycle(initialValue = null).value ?: return
    val first = if (permissionsOnly) FIRST_PERMISSION_PAGE else 0
    var step by rememberSaveable { mutableIntStateOf(first) }
    var use by rememberSaveable { mutableIntStateOf(USE_SCHOOL) }
    var game by rememberSaveable { mutableIntStateOf(0) }
    var finishing by remember { mutableStateOf(false) }
    val language = currentLanguageTag()
    // Se vuelven a leer al cambiar de idioma para que sus textos también cambien.
    val permissions = remember(language) { vm.missingPermissions() }
    val total = FIRST_PERMISSION_PAGE + permissions.size
    val scope = rememberCoroutineScope()
    val schoolName = stringResource(R.string.ob_school)
    val workName = stringResource(R.string.ob_work)

    fun finish() {
        if (finishing) return
        finishing = true
        scope.launch {
            if (permissionsOnly) {
                vm.finishPermissionsOnly()
                onDone()
                return@launch
            }
            val groups = when (use) {
                USE_SCHOOL -> listOf(schoolName to "book")
                USE_WORK -> listOf(workName to "brief")
                USE_BOTH -> listOf(schoolName to "book", workName to "brief")
                else -> emptyList()
            }
            vm.createGroups(groups)
            vm.finish(onboardingGames[game])
            onDone()
        }
    }
    val next: () -> Unit = { if (step == total - 1) finish() else step++ }
    val back: (() -> Unit)? = if (step > first) ({ step-- }) else null
    val nextLabel = stringResource(if (step == total - 1) R.string.ob_finish else R.string.ob_next)

    BackHandler(enabled = step > first) { step-- }
    if (step >= total) { // tras restaurar, sin permisos que pedir
        LaunchedEffect(Unit) { finish() }
        return
    }

    Column(modifier.fillMaxSize().padding(horizontal = 16.dp).padding(top = 8.dp, bottom = 16.dp)) {
        StepDots(step - first, total - first)
        // Siguiente desliza hacia la izquierda y Anterior hacia la derecha; al cambiar de idioma solo se funde.
        AnimatedContent(
            targetState = step to language,
            transitionSpec = {
                val dir = targetState.first.compareTo(initialState.first)
                if (dir == 0) fadeIn(tween(250)) togetherWith fadeOut(tween(250))
                else (slideInHorizontally(tween(300)) { it * dir } + fadeIn(tween(300))) togetherWith
                    (slideOutHorizontally(tween(300)) { -it * dir } + fadeOut(tween(300)))
            },
            modifier = Modifier.weight(1f),
            label = "onboarding",
        ) { (page, _) ->
            when {
                page == 0 -> Page(Art.CLOCK, stringResource(R.string.ob_welcome), stringResource(R.string.ob_welcome_sub), stringResource(R.string.ob_start), next, null)
                page == 1 -> Page(null, stringResource(R.string.ob_language), null, nextLabel, next, back) { LanguageTiles(language) }
                page == 2 -> Page(null, stringResource(R.string.ob_use), stringResource(R.string.ob_use_sub), nextLabel, next, back,
                    secondary = stringResource(R.string.ob_skip) to { use = USE_NONE; next() }) {
                    UseTiles(use) { use = it }
                }
                page == 3 -> Page(null, stringResource(R.string.ob_game), stringResource(R.string.ob_game_sub), nextLabel, next, back) {
                    GamePicker(game) { game = it }
                }
                else -> {
                    val item = permissions[page - FIRST_PERMISSION_PAGE]
                    PermissionPage(item, vm.health.notificationPermission, { vm.health.items().any { it.key == item.key && it.ok } }, onNext = next, onBack = back)
                }
            }
        }
    }
}

/** Puntitos de los pasos: el actual es una pastilla salvia. */
@Composable
private fun StepDots(step: Int, total: Int) {
    val p = LocalPalette.current
    Row(Modifier.padding(top = 8.dp, bottom = 18.dp), horizontalArrangement = Arrangement.spacedBy(5.dp)) {
        repeat(total) { i ->
            Box(Modifier.size(if (i == step) 18.dp else 6.dp, 6.dp).background(if (i == step) p.accent else p.divider, CircleShape))
        }
    }
}

/** Pantalla de un paso: dibujo, título, texto, contenido y abajo Anterior (solo borde) y el botón principal. */
@Composable
private fun Page(
    art: List<String>?, title: String, subtitle: String?, button: String, onButton: () -> Unit, onBack: (() -> Unit)?,
    secondary: Pair<String, () -> Unit>? = null, content: @Composable () -> Unit = {},
) {
    val p = LocalPalette.current
    // El contenido se desplaza si no cabe; los botones quedan siempre abajo, como en la maqueta.
    Column(Modifier.fillMaxSize()) {
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState())) {
            if (art != null) LineArt(art, Modifier.fillMaxWidth().padding(top = 28.dp, bottom = 18.dp).height(132.dp))
            Text(title, Modifier.padding(bottom = 8.dp), style = MaterialTheme.typography.titleLarge.copy(fontSize = 24.sp, lineHeight = 28.sp))
            if (subtitle != null) Text(subtitle, Modifier.padding(bottom = 16.dp), color = p.sub, fontSize = 14.sp, lineHeight = 20.sp)
            content()
            Spacer(Modifier.height(16.dp))
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            if (onBack != null) {
                Box(
                    Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(14.dp))
                        .border(1.5.dp, p.text, RoundedCornerShape(14.dp))
                        .clickable(role = Role.Button, onClick = onBack)
                        .heightIn(min = 48.dp)
                        .padding(13.dp),
                    contentAlignment = Alignment.Center,
                ) { Text(stringResource(R.string.ob_back), color = p.text, style = MaterialTheme.typography.titleMedium, fontSize = 15.sp) }
            }
            PrimaryButton(button, onButton, Modifier.weight(1f))
        }
        if (secondary != null) {
            Text(
                secondary.first,
                Modifier.fillMaxWidth().clickable(role = Role.Button, onClick = secondary.second).heightIn(min = 48.dp).padding(12.dp),
                color = p.sub, fontSize = 14.sp, textAlign = androidx.compose.ui.text.style.TextAlign.Center,
            )
        }
    }
}

/** Tarjeta grande seleccionable (idioma, uso). */
@Composable
private fun Tile(selected: Boolean, onClick: () -> Unit, modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    val p = LocalPalette.current
    Row(
        modifier
            .clip(RoundedCornerShape(14.dp))
            .background(if (selected) p.raised else p.card)
            .border(1.5.dp, if (selected) p.accent else Color.Transparent, RoundedCornerShape(14.dp))
            .selectable(selected, role = Role.RadioButton, onClick = onClick)
            .heightIn(min = 52.dp)
            .padding(horizontal = 12.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) { content() }
}

/** Banderas en dos columnas; al tocar una, toda la app cambia a ese idioma. */
@Composable
private fun LanguageTiles(current: String) {
    val activity = LocalActivity.current ?: return
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        appLanguages.chunked(2).forEach { row ->
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                row.forEach { lang ->
                    Tile(lang.tag == current, { if (lang.tag != current) AppLanguage.set(activity, lang.tag) }, Modifier.weight(1f)) {
                        Text(lang.flag, fontSize = 20.sp)
                        Text(stringResource(lang.name), fontSize = 14.sp)
                    }
                }
            }
        }
    }
}

@Composable
private fun UseTiles(use: Int, onPick: (Int) -> Unit) {
    val p = LocalPalette.current
    val options = listOf(
        Triple(USE_SCHOOL, LineIcons.Book, R.string.ob_school),
        Triple(USE_WORK, LineIcons.Briefcase, R.string.ob_work),
        Triple(USE_BOTH, LineIcons.Sun, R.string.ob_both),
    )
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        options.forEach { (id, icon, name) ->
            Tile(use == id, { onPick(id) }, Modifier.fillMaxWidth()) {
                Box(Modifier.size(40.dp).background(p.raised, RoundedCornerShape(12.dp)), contentAlignment = Alignment.Center) {
                    Icon(icon, null, Modifier.size(20.dp))
                }
                Text(stringResource(name), fontSize = 15.sp)
            }
        }
    }
}

/** Juegos para elegir y una vista previa del elegido; el deslizar se puede probar ahí mismo. */
@Composable
private fun GamePicker(game: Int, onPick: (Int) -> Unit) {
    val p = LocalPalette.current
    FlowRow(Modifier.padding(bottom = 12.dp), horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        onboardingGames.forEachIndexed { i, id ->
            val on = i == game
            Text(
                gameName(id),
                Modifier
                    .clip(RoundedCornerShape(10.dp))
                    .border(1.dp, if (on) p.accent else p.divider, RoundedCornerShape(10.dp))
                    .background(if (on) p.raised else p.bg)
                    .selectable(on, role = Role.RadioButton) { onPick(i) }
                    .heightIn(min = 40.dp)
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                color = if (on) p.text else p.sub, fontSize = 13.sp,
            )
        }
    }
    Box(
        Modifier.fillMaxWidth().background(p.card, RoundedCornerShape(16.dp)).heightIn(min = 118.dp).padding(14.dp),
        contentAlignment = Alignment.Center,
    ) {
        when (onboardingGames[game]) {
            GameIds.DESIGN_DEFAULT -> {
                var tries by remember { mutableIntStateOf(0) }
                // Al terminar de deslizar, vuelve a empezar: aquí solo se prueba.
                key(tries) { SlideGesture.Content(Difficulty.NORMAL, Random.Default, { tries++ }, {}) }
            }
            GameIds.MATH -> Text(
                buildAnnotatedString {
                    append("7 + 5 = ")
                    withStyle(SpanStyle(color = p.accent)) { append("?") }
                },
                fontSize = 22.sp,
            )
            GameIds.TICTACTOE -> Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                listOf("O X", "OX ", "   ").forEach { row ->
                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        row.forEach { c ->
                            Box(Modifier.size(34.dp).background(p.raised, RoundedCornerShape(8.dp)), contentAlignment = Alignment.Center) {
                                if (c != ' ') Text("$c", fontSize = 18.sp, color = if (c == 'X') p.sub else p.text)
                            }
                        }
                    }
                }
            }
            GameIds.BALLOONS -> Row(horizontalArrangement = Arrangement.spacedBy(14.dp), modifier = Modifier.padding(bottom = 14.dp)) {
                listOf(p.accent, p.amber, p.coral).forEachIndexed { i, c ->
                    Canvas(Modifier.size(30.dp, 52.dp).padding(top = if (i == 1) 0.dp else 8.dp)) {
                        val h = 38.dp.toPx()
                        drawLine(p.muted, androidx.compose.ui.geometry.Offset(size.width / 2, h), androidx.compose.ui.geometry.Offset(size.width / 2, size.height))
                        drawOval(c, size = Size(size.width, h))
                    }
                }
            }
            else -> Box(contentAlignment = Alignment.Center) {
                Canvas(Modifier.size(74.dp)) {
                    val s = Stroke(6.dp.toPx(), cap = StrokeCap.Round)
                    drawArc(p.raised, 0f, 360f, false, style = s)
                    drawArc(p.accent, -90f, 90f, false, style = s)
                }
                Text("3 s", color = p.sub, fontSize = 12.sp)
            }
        }
    }
}

/** Un permiso que falta: dibujo, para qué sirve, "Permitir" y "Ahora no". */
@Composable
private fun PermissionPage(
    item: HealthItem, runtimePermission: String?, isGranted: () -> Boolean, onNext: () -> Unit, onBack: (() -> Unit)?,
) {
    val context = LocalContext.current
    // Notificaciones y ahorro de batería son obligatorios (decisión del autor): sin "Ahora no" y solo avanza si se dio.
    val required = item.key == "notifications" || item.key == "battery"
    var asked by remember(item.key) { mutableStateOf(false) }
    var opened by remember(item.key) { mutableStateOf(false) }
    var away by remember(item.key) { mutableStateOf(false) }
    val afterAsking = { if (isGranted() || !required) onNext() }
    val askRuntime = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {
        asked = true
        afterAsking()
    }
    // Al volver de la pantalla de Android donde se da el permiso, revisa si ya se dio.
    androidx.lifecycle.compose.LifecycleResumeEffect(item.key) {
        if (away) {
            away = false
            afterAsking()
        }
        onPauseOrDispose { if (opened) away = true }
    }
    val art = when (item.key) {
        "notifications" -> Art.BELL
        "exact" -> Art.CLOCK
        "fullscreen" -> Art.PHONE
        else -> Art.BATTERY
    }
    Page(
        art, item.title, item.problem, stringResource(R.string.ob_allow),
        {
            when {
                isGranted() -> onNext()
                // Si ya lo negó una vez, Android no vuelve a preguntar: se abren sus ajustes.
                item.key == "notifications" && runtimePermission != null && !asked -> askRuntime.launch(runtimePermission)
                item.fix != null -> {
                    context.startActivity(item.fix)
                    opened = true
                }
                else -> onNext()
            }
        },
        onBack,
        secondary = if (required) null else stringResource(R.string.ob_not_now) to onNext,
    )
}

/** Dibujos de línea salvia de 120×120 que se trazan solos al aparecer. */
private object Art {
    private fun circle(cx: Float, cy: Float, r: Float) = LineIcons.circle(cx, cy, r)
    val CLOCK = listOf(circle(60f, 66f, 36f), "M60 46v20l13 8", "M30 36a14 14 0 0 1 18-12M90 36a14 14 0 0 0-18-12M38 98l-8 10M82 98l8 10")
    val BELL = listOf("M36 52a24 24 0 0 1 48 0c0 28 12 36 12 36H24s12-8 12-36", "M52 98a9 9 0 0 0 16 0", circle(86f, 34f, 4f))
    val PHONE = listOf("M40 12h40a6 6 0 0 1 6 6v84a6 6 0 0 1-6 6H40a6 6 0 0 1-6-6V18a6 6 0 0 1 6-6z", "M54 22h12", "M50 68a10 10 0 0 1 20 0c0 12 5 15 5 15H45s5-3 5-15")
    val BATTERY = listOf("M30 38h52a6 6 0 0 1 6 6v32a6 6 0 0 1-6 6H30a6 6 0 0 1-6-6V44a6 6 0 0 1 6-6z", "M96 52v16", "m60 46-10 15h16l-10 15")
}

@Composable
private fun LineArt(paths: List<String>, modifier: Modifier) {
    val accent = LocalPalette.current.accent
    val drawn = remember(paths) { Animatable(0f) }
    LaunchedEffect(paths) { drawn.animateTo(1f, tween(1600)) }
    val painter = rememberVectorPainter(132.dp, 132.dp, 120f, 120f, autoMirror = false) { _, _ ->
        paths.forEach { d ->
            Path(
                pathData = remember(d) { addPathNodes(d) }, stroke = SolidColor(accent), strokeLineWidth = 2.2f,
                strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round, trimPathEnd = drawn.value,
            )
        }
    }
    Box(modifier, contentAlignment = Alignment.Center) { Icon(painter, null, Modifier.size(132.dp), tint = Color.Unspecified) }
}
