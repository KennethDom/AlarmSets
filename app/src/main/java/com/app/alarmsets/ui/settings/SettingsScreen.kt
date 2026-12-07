package com.app.alarmsets.ui.settings

import kotlin.math.roundToInt
import com.app.alarmsets.ui.common.ChoiceDialog
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.runtime.setValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Slider
import com.app.alarmsets.platform.RingSettings
import dagger.hilt.android.qualifiers.ApplicationContext
import android.content.Context
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.shape.RoundedCornerShape
import android.app.Activity
import com.app.alarmsets.ui.theme.pressScale
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import com.app.alarmsets.R
import com.app.alarmsets.data.SettingsRepository
import com.app.alarmsets.data.ThemeMode
import com.app.alarmsets.platform.AppLanguage
import com.app.alarmsets.platform.HealthCheck
import com.app.alarmsets.ui.common.OptionRow
import com.app.alarmsets.ui.common.DesignCards
import com.app.alarmsets.designs.Design
import com.app.alarmsets.ui.common.appLanguages
import com.app.alarmsets.ui.common.currentLanguageTag
import com.app.alarmsets.ui.common.ScreenTitle
import com.app.alarmsets.ui.common.SectionLabel
import com.app.alarmsets.ui.common.Segmented
import com.app.alarmsets.ui.common.SwitchRow
import com.app.alarmsets.ui.theme.LocalPalette
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class SettingsViewModel @Inject constructor(
    private val settings: SettingsRepository,
    private val health: HealthCheck,
    @ApplicationContext context: Context,
) : ViewModel() {
    private val ring = RingSettings(context)
    val volumeMax = ring.volumeMax
    val volume = MutableStateFlow(ring.volume)
    val gradualSeconds = MutableStateFlow(ring.gradualSeconds)
    // Empiezan en null y no se dibujan hasta leer lo guardado: con un valor inicial, el primer cuadro marcaba otra opción.
    val theme = settings.theme.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)
    val vibrate = settings.defaultVibrate.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)
    val design = settings.design.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)
    val problemCount = MutableStateFlow(0)

    fun refresh() {
        countProblems()
        volume.value = ring.volume // pudo cambiar con los botones del teléfono
    }

    private fun countProblems() {
        problemCount.value = health.items().count { !it.ok }
    }

    fun setVolume(step: Int) {
        ring.volume = step
        volume.value = ring.volume
        countProblems() // el volumen bajo es uno de los problemas de Estado
    }

    fun setGradual(seconds: Int) {
        ring.gradualSeconds = seconds
        gradualSeconds.value = seconds
    }

    fun setTheme(mode: ThemeMode) = viewModelScope.launch { settings.setTheme(mode) }
    fun setDesign(design: Design) = viewModelScope.launch { settings.setDesign(design) }
    fun setVibrate(on: Boolean) = viewModelScope.launch { settings.setDefaultVibrate(on) }
}

@Composable
private fun gradualName(seconds: Int) =
    if (seconds == 0) stringResource(R.string.never) else pluralStringResource(R.plurals.seconds_count, seconds, seconds)

@Composable
fun SettingsScreen(onStatus: () -> Unit, modifier: Modifier = Modifier, vm: SettingsViewModel = hiltViewModel()) {
    val theme by vm.theme.collectAsStateWithLifecycle()
    val vibrate by vm.vibrate.collectAsStateWithLifecycle()
    val design by vm.design.collectAsStateWithLifecycle()
    val problems by vm.problemCount.collectAsStateWithLifecycle()
    val volume by vm.volume.collectAsStateWithLifecycle()
    val gradual by vm.gradualSeconds.collectAsStateWithLifecycle()
    var gradualDialog by remember { mutableStateOf(false) }
    val context = LocalContext.current
    val p = LocalPalette.current
    val language = currentLanguageTag()
    LifecycleResumeEffect(Unit) {
        vm.refresh()
        onPauseOrDispose { }
    }

    Column(modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 16.dp).padding(bottom = 16.dp)) {
        ScreenTitle(stringResource(R.string.settings))

        SectionLabel(stringResource(R.string.theme), top = true)
        theme?.let {
            Segmented(
                listOf(stringResource(R.string.theme_system), stringResource(R.string.theme_light), stringResource(R.string.theme_dark)),
                it.ordinal, { mode -> vm.setTheme(ThemeMode.entries[mode]) },
            )
        }

        design?.let {
            SectionLabel(stringResource(R.string.design))
            DesignCards(it, vm::setDesign)
        }

        SectionLabel(stringResource(R.string.language))
        appLanguages.forEach { (tag, flag, name) ->
            val on = tag == language
            Column {
                Row(
                    Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .pressScale()
                        .clip(RoundedCornerShape(12.dp))
                        .selectable(on, role = Role.RadioButton) { if (!on) AppLanguage.set(context as Activity, tag) },
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(flag, Modifier.width(22.dp), fontSize = 18.sp, textAlign = TextAlign.Center)
                    Spacer(Modifier.width(10.dp))
                    Text(stringResource(name), Modifier.weight(1f), style = MaterialTheme.typography.bodyMedium)
                    RadioButton(selected = on, onClick = null)
                }
                HorizontalDivider(color = p.divider)
            }
        }

        SectionLabel(stringResource(R.string.sound))
        val volumeLabel = stringResource(R.string.alarm_volume)
        Text(volumeLabel, Modifier.padding(top = 8.dp), style = MaterialTheme.typography.bodyMedium)
        Slider(
            volume.toFloat(), { vm.setVolume(it.roundToInt()) },
            Modifier.fillMaxWidth().semantics { contentDescription = volumeLabel },
            valueRange = 0f..vm.volumeMax.toFloat(), steps = (vm.volumeMax - 1).coerceAtLeast(0),
            colors = SliderDefaults.colors(
                thumbColor = p.accent, activeTrackColor = p.accent, inactiveTrackColor = p.raised,
                activeTickColor = p.onAccent, inactiveTickColor = p.sub,
            ),
        )
        HorizontalDivider(color = p.divider)
        OptionRow(stringResource(R.string.gradual_volume), gradualName(gradual), { gradualDialog = true })
        vibrate?.let { SwitchRow(stringResource(R.string.vibrate), it, vm::setVibrate) }
        if (gradualDialog) {
            val choices = RingSettings.GRADUAL_CHOICES
            ChoiceDialog(
                stringResource(R.string.gradual_volume), choices.map { gradualName(it) }, choices.indexOf(gradual),
                { vm.setGradual(choices[it]); gradualDialog = false }, { gradualDialog = false },
            )
        }

        SectionLabel(stringResource(R.string.alarms))
        OptionRow(
            stringResource(R.string.status_title),
            if (problems == 0) stringResource(R.string.all_good) else pluralStringResource(R.plurals.problem_count, problems, problems),
            onStatus,
            leading = {
                Box(Modifier.size(8.dp).background(if (problems == 0) p.accent else MaterialTheme.colorScheme.error, CircleShape))
            },
        )

        SectionLabel(stringResource(R.string.about))
        val version = remember {
            @Suppress("DEPRECATION")
            context.packageManager.getPackageInfo(context.packageName, 0).versionName.orEmpty()
        }
        Row(Modifier.fillMaxWidth().heightIn(min = 48.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(stringResource(R.string.version), Modifier.weight(1f), style = MaterialTheme.typography.bodyMedium)
            Text(version, color = p.sub, fontSize = 13.sp)
        }
    }
}
