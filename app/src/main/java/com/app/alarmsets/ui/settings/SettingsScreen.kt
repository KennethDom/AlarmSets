package com.app.alarmsets.ui.settings

import android.app.Activity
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
import androidx.compose.material3.Icon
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
import com.app.alarmsets.ui.common.LineIcons
import com.app.alarmsets.ui.common.OptionRow
import com.app.alarmsets.ui.common.ScreenTitle
import com.app.alarmsets.ui.common.SectionLabel
import com.app.alarmsets.ui.common.Segmented
import com.app.alarmsets.ui.common.SwitchRow
import com.app.alarmsets.ui.common.rememberTonePicker
import com.app.alarmsets.ui.common.toneName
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
) : ViewModel() {
    val theme = settings.theme.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), ThemeMode.SYSTEM)
    val tone = settings.defaultRingtone.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)
    val vibrate = settings.defaultVibrate.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), true)
    val problemCount = MutableStateFlow(0)

    fun refresh() {
        problemCount.value = health.items().count { !it.ok }
    }

    fun setTheme(mode: ThemeMode) = viewModelScope.launch { settings.setTheme(mode) }
    fun setTone(uri: String?) = viewModelScope.launch { settings.setDefaultRingtone(uri) }
    fun setVibrate(on: Boolean) = viewModelScope.launch { settings.setDefaultVibrate(on) }
}

/** Idiomas de la app: etiqueta del idioma, bandera y nombre en su propio idioma. "" = el del teléfono. */
private val languages = listOf(
    Triple(AppLanguage.PHONE, null, null),
    Triple("es", "🇲🇽", R.string.lang_es),
    Triple("en", "🇺🇸", R.string.lang_en),
    Triple("pt-BR", "🇧🇷", R.string.lang_pt),
    Triple("fr", "🇫🇷", R.string.lang_fr),
    Triple("de", "🇩🇪", R.string.lang_de),
)

@Composable
fun SettingsScreen(onStatus: () -> Unit, modifier: Modifier = Modifier, vm: SettingsViewModel = hiltViewModel()) {
    val theme by vm.theme.collectAsStateWithLifecycle()
    val tone by vm.tone.collectAsStateWithLifecycle()
    val vibrate by vm.vibrate.collectAsStateWithLifecycle()
    val problems by vm.problemCount.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val p = LocalPalette.current
    val pickTone = rememberTonePicker(vm::setTone)
    val language = remember { AppLanguage.current(context).takeIf { t -> languages.any { it.first == t } } ?: AppLanguage.PHONE }
    LifecycleResumeEffect(Unit) {
        vm.refresh()
        onPauseOrDispose { }
    }

    Column(modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 16.dp).padding(bottom = 16.dp)) {
        ScreenTitle(stringResource(R.string.settings))

        SectionLabel(stringResource(R.string.theme), top = true)
        Segmented(
            listOf(stringResource(R.string.theme_system), stringResource(R.string.theme_light), stringResource(R.string.theme_dark)),
            theme.ordinal, { vm.setTheme(ThemeMode.entries[it]) },
        )

        SectionLabel(stringResource(R.string.language))
        languages.forEach { (tag, flag, name) ->
            val on = tag == language
            Column {
                Row(
                    Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .selectable(on, role = Role.RadioButton) { if (!on) AppLanguage.set(context as Activity, tag) },
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(Modifier.width(22.dp), contentAlignment = Alignment.Center) {
                        if (flag == null) Icon(LineIcons.Globe, null, Modifier.size(20.dp))
                        else Text(flag, fontSize = 18.sp, textAlign = TextAlign.Center)
                    }
                    Spacer(Modifier.width(10.dp))
                    Text(stringResource(name ?: R.string.lang_phone), Modifier.weight(1f), style = MaterialTheme.typography.bodyMedium)
                    RadioButton(selected = on, onClick = null)
                }
                HorizontalDivider(color = p.divider)
            }
        }

        SectionLabel(stringResource(R.string.sound))
        OptionRow(stringResource(R.string.alarm_tone), toneName(tone), { pickTone(tone) }, leading = { Icon(LineIcons.Bell, null, Modifier.size(20.dp)) })
        SwitchRow(stringResource(R.string.vibrate), vibrate, vm::setVibrate)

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
