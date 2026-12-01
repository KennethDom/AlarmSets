package com.app.alarmsets.ui.theme

import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

/** Paleta "Dormitorio de noche" con acento salvia (decisión del autor). */
data class Palette(
    val bg: Color,
    val card: Color,
    val raised: Color,
    val outline: Color,
    val divider: Color,
    val text: Color,
    val sub: Color,
    val muted: Color,
    val accent: Color,
    val onAccent: Color,
    /** Botón principal: casi blanco en oscuro, casi negro en claro; no el acento. */
    val button: Color,
    val onButton: Color,
    /** Colores de los globos además del acento. */
    val amber: Color,
    val coral: Color,
)

val DarkPalette = Palette(
    bg = Color(0xFF0F0E0D), card = Color(0xFF1C1B19), raised = Color(0xFF262422),
    outline = Color(0xFF4A4743), divider = Color(0xFF34322F),
    text = Color(0xFFEDEAE4), sub = Color(0xFFB5B0A8), muted = Color(0xFF8F8A82),
    accent = Color(0xFFA6C49F), onAccent = Color(0xFF0F0E0D),
    button = Color(0xFFEDEAE4), onButton = Color(0xFF0F0E0D),
    amber = Color(0xFFE9A961), coral = Color(0xFFE58E72),
)

val LightPalette = Palette(
    bg = Color(0xFFF7F5F1), card = Color(0xFFEFECE7), raised = Color(0xFFE7E3DD),
    outline = Color(0xFF8E8982), divider = Color(0xFFD3CFC8),
    text = Color(0xFF1C1B19), sub = Color(0xFF56524C), muted = Color(0xFF6F6A63),
    accent = Color(0xFF466B41), onAccent = Color(0xFFFFFFFF),
    button = Color(0xFF1C1B19), onButton = Color(0xFFFFFFFF),
    amber = Color(0xFF93520E), coral = Color(0xFFA3442A),
)

val LocalPalette = staticCompositionLocalOf { DarkPalette }
