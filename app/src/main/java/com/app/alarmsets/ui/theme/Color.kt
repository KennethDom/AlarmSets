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
    /** Riel de un interruptor prendido: salvia, y sobre una tarjeta salvia, [sageSwitchOn]. */
    val switchOn: Color,
    /** Riel del interruptor prendido sobre salvia: verde oscuro en oscuro, blanco en claro (la tarjeta ya es verde oscuro). */
    val sageSwitchOn: Color,
    /** Casi blanco en oscuro, casi negro en claro; solo para inverseSurface (los botones van en salvia). */
    val button: Color,
    val onButton: Color,
    /** Colores de los globos además del acento. */
    val amber: Color,
    val coral: Color,
)

val DarkPalette = Palette(
    // Gris carbón neutro, sin tono rojizo (decisión del autor del 01-12-2026); más claro desde el 04-12, el negro se sentía muy oscuro.
    bg = Color(0xFF1C1C1E), card = Color(0xFF2A2A2D), raised = Color(0xFF353538),
    outline = Color(0xFF5A5A5E), divider = Color(0xFF424246),
    text = Color(0xFFF0EDE7), sub = Color(0xFFC2BDB5), muted = Color(0xFF9E998F),
    accent = Color(0xFFA6C49F), onAccent = Color(0xFF0E0E0E),
    switchOn = Color(0xFFA6C49F), sageSwitchOn = Color(0xFF2F4A2B),
    button = Color(0xFFEDEAE4), onButton = Color(0xFF0E0E0E),
    amber = Color(0xFFE9A961), coral = Color(0xFFE58E72),
)

val LightPalette = Palette(
    bg = Color(0xFFF7F5F1), card = Color(0xFFEFECE7), raised = Color(0xFFE7E3DD),
    outline = Color(0xFF8E8982), divider = Color(0xFFD3CFC8),
    text = Color(0xFF1C1B19), sub = Color(0xFF56524C), muted = Color(0xFF6F6A63),
    accent = Color(0xFF466B41), onAccent = Color(0xFFFFFFFF),
    switchOn = Color(0xFF466B41), sageSwitchOn = Color(0xFFFFFFFF),
    button = Color(0xFF1C1B19), onButton = Color(0xFFFFFFFF),
    amber = Color(0xFF93520E), coral = Color(0xFFA3442A),
)

/** Brillo de los globos: blanco al 30 %, igual en los dos temas. */
val BalloonShine = Color(0x4DFFFFFF)

/** La misma paleta sobre un fondo salvia (tarjeta prendida): letra clara y el acento pasa a ser el claro. */
fun Palette.onSage() = copy(
    card = accent, raised = onAccent.copy(alpha = 0.18f), outline = onAccent.copy(alpha = 0.6f), divider = onAccent.copy(alpha = 0.3f),
    text = onAccent, sub = onAccent.copy(alpha = 0.8f), muted = onAccent.copy(alpha = 0.6f), accent = onAccent, onAccent = accent, switchOn = sageSwitchOn,
)

val LocalPalette = staticCompositionLocalOf { DarkPalette }

/**
 * Fondos de la pantalla que suena en el diseño Amplio: arriba oscuro y dos manchas difuminadas abajo, con los colores de la paleta.
 * Siempre oscuros (la letra va en [RingText]); el orden es el del selector y el primero es el de respaldo.
 * [button]: color de los botones y del juego sobre ese fondo (en lugar del salvia), con letra [RingOnButton].
 */
data class RingBackdrop(val top: Color, val left: Color, val right: Color, val button: Color)

val RingBackdrops: Map<String, RingBackdrop> = linkedMapOf(
    "dusk" to RingBackdrop(Color(0xFF1C1C1E), Color(0xFFE58E72), Color(0xFFE9A961), Color(0xFFE9A961)),
    "sage" to RingBackdrop(Color(0xFF1C1C1E), Color(0xFFA6C49F), Color(0xFF466B41), Color(0xFFA6C49F)),
    "dawn" to RingBackdrop(Color(0xFF1C1C1E), Color(0xFFA6C49F), Color(0xFFE9A961), Color(0xFFF0C48E)),
    "ember" to RingBackdrop(Color(0xFF1C1C1E), Color(0xFFA3442A), Color(0xFFE58E72), Color(0xFFE58E72)),
    "night" to RingBackdrop(Color(0xFF0E0E0E), Color(0xFF353538), Color(0xFF5A5A5E), Color(0xFFC2BDB5)),
)

fun ringBackdrop(id: String): RingBackdrop = RingBackdrops[id] ?: RingBackdrops.values.first()

/** Letra sobre los fondos de la pantalla que suena. */
val RingText = Color(0xFFF0EDE7)

/** Letra e íconos sobre [RingBackdrop.button] (todos son claros). */
val RingOnButton = Color(0xFF0E0E0E)
