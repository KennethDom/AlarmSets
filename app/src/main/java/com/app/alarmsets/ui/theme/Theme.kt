package com.app.alarmsets.ui.theme

import android.graphics.Color
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.LocalActivity
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.LocalRippleConfiguration
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.staticCompositionLocalOf

import com.app.alarmsets.data.ThemeMode
import com.app.alarmsets.designs.Design

/** Diseño activo: las pantallas eligen sus piezas con él. */
val LocalDesign = staticCompositionLocalOf { Design.CLASSIC }

/**
 * Los juegos solo ven `MaterialTheme.colorScheme` (no importan `ui/`), así que la paleta se reparte así:
 * primary = salvia, secondary y tertiary = los otros dos colores de los globos, surfaceContainerHighest = relieve.
 */
private fun Palette.scheme(dark: Boolean) = (if (dark) darkColorScheme() else lightColorScheme()).copy(
    primary = accent, onPrimary = onAccent,
    secondary = amber, tertiary = coral,
    // Contenedores (pista de los indicadores de progreso, etc.): relieve de la paleta, no los morados de Material.
    primaryContainer = raised, onPrimaryContainer = text,
    secondaryContainer = raised, onSecondaryContainer = text,
    tertiaryContainer = raised, onTertiaryContainer = text,
    background = bg, onBackground = text,
    surface = bg, onSurface = text, onSurfaceVariant = sub,
    surfaceVariant = raised,
    surfaceContainerLowest = bg, surfaceContainerLow = card, surfaceContainer = card,
    surfaceContainerHigh = card, surfaceContainerHighest = raised,
    outline = outline, outlineVariant = divider,
    inverseSurface = button, inverseOnSurface = onButton,
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AlarmSetsTheme(mode: ThemeMode = ThemeMode.SYSTEM, design: Design = Design.CLASSIC, content: @Composable () -> Unit) {
    val dark = when (mode) {
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
    }
    val palette = if (dark) DarkPalette else LightPalette
    // Iconos de la barra de estado claros u oscuros según el tema elegido, no el del teléfono.
    val activity = LocalActivity.current as? ComponentActivity
    LaunchedEffect(dark) {
        val style = if (dark) SystemBarStyle.dark(Color.TRANSPARENT) else SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT)
        activity?.enableEdgeToEdge(style, style)
    }
    MaterialTheme(colorScheme = palette.scheme(dark), typography = Typography) {
        // Sin el recuadro que se ilumina al pulsar: lo tocado se encoge un poco (PressIndication).
        CompositionLocalProvider(
            LocalPalette provides palette,
            LocalDesign provides design,
            LocalRippleConfiguration provides null,
            LocalIndication provides PressIndication,
            content = content,
        )
    }
}
