package com.app.alarmsets.ui.theme

import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

/** Paleta con acento salvia: oscuro en negro neutro, claro en "Dormitorio de noche" (decisiones del autor). */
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
    /** Casi blanco en oscuro, casi negro en claro; solo para inverseSurface (los botones van en salvia). */
    val button: Color,
    val onButton: Color,
    /** Colores de los globos además del acento. */
    val amber: Color,
    val coral: Color,
)

val DarkPalette = Palette(
    // Negro neutro, sin tono rojizo (decisión del autor del 01-12-2026).
    bg = Color(0xFF0E0E0E), card = Color(0xFF1B1B1D), raised = Color(0xFF262628),
    outline = Color(0xFF48484B), divider = Color(0xFF333336),
    text = Color(0xFFEDEAE4), sub = Color(0xFFB5B0A8), muted = Color(0xFF8F8A82),
    accent = Color(0xFFA6C49F), onAccent = Color(0xFF0E0E0E),
    button = Color(0xFFEDEAE4), onButton = Color(0xFF0E0E0E),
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

/** Brillo de los globos: blanco al 30 %, igual en los dos temas. */
val BalloonShine = Color(0x4DFFFFFF)

/** La misma paleta sobre un fondo salvia (tarjeta prendida): letra clara y el acento pasa a ser el claro. */
fun Palette.onSage() = copy(
    card = accent, raised = onAccent.copy(alpha = 0.18f), outline = onAccent.copy(alpha = 0.6f), divider = onAccent.copy(alpha = 0.3f),
    text = onAccent, sub = onAccent.copy(alpha = 0.8f), muted = onAccent.copy(alpha = 0.6f), accent = onAccent, onAccent = accent,
)

val LocalPalette = staticCompositionLocalOf { DarkPalette }
