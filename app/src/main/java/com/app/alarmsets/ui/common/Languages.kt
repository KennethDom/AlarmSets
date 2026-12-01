package com.app.alarmsets.ui.common

import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalConfiguration
import com.app.alarmsets.R

data class AppLang(val tag: String, val flag: String, val name: Int)

/** Idiomas de la app, con su bandera y su nombre en su propio idioma. */
val appLanguages = listOf(
    AppLang("es", "🇲🇽", R.string.lang_es),
    AppLang("en", "🇺🇸", R.string.lang_en),
    AppLang("pt-BR", "🇧🇷", R.string.lang_pt),
    AppLang("fr", "🇫🇷", R.string.lang_fr),
    AppLang("de", "🇩🇪", R.string.lang_de),
    AppLang("it", "🇮🇹", R.string.lang_it),
)

/** El idioma en que se ve la app: el elegido o, si no, el del teléfono (inglés si no es ninguno de estos). */
@Composable
fun currentLanguageTag(): String = LocalConfiguration.current.locales[0].language.let { lang ->
    appLanguages.firstOrNull { it.tag.substringBefore('-') == lang }?.tag ?: "en"
}
