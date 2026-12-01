package com.app.alarmsets.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.app.alarmsets.R

val Outfit = FontFamily(
    Font(R.font.outfit_regular, FontWeight.Normal),
    Font(R.font.outfit_medium, FontWeight.Medium),
)

private val base = Typography()

/** Outfit en toda la app; nunca negrita (solo regular y media). */
val Typography = Typography(
    displayLarge = base.displayLarge.copy(fontFamily = Outfit),
    displayMedium = base.displayMedium.copy(fontFamily = Outfit),
    displaySmall = base.displaySmall.copy(fontFamily = Outfit),
    headlineLarge = base.headlineLarge.copy(fontFamily = Outfit),
    headlineMedium = base.headlineMedium.copy(fontFamily = Outfit),
    headlineSmall = base.headlineSmall.copy(fontFamily = Outfit),
    titleLarge = TextStyle(fontFamily = Outfit, fontWeight = FontWeight.Medium, fontSize = 22.sp, lineHeight = 28.sp),
    titleMedium = TextStyle(fontFamily = Outfit, fontWeight = FontWeight.Medium, fontSize = 16.sp, lineHeight = 22.sp),
    titleSmall = base.titleSmall.copy(fontFamily = Outfit),
    bodyLarge = TextStyle(fontFamily = Outfit, fontSize = 16.sp, lineHeight = 22.sp),
    bodyMedium = TextStyle(fontFamily = Outfit, fontSize = 14.sp, lineHeight = 20.sp),
    bodySmall = TextStyle(fontFamily = Outfit, fontSize = 12.sp, lineHeight = 16.sp),
    labelLarge = base.labelLarge.copy(fontFamily = Outfit),
    labelMedium = base.labelMedium.copy(fontFamily = Outfit),
    labelSmall = base.labelSmall.copy(fontFamily = Outfit),
)
