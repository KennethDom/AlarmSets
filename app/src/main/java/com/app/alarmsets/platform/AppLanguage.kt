package com.app.alarmsets.platform

import android.app.Activity
import android.app.LocaleManager
import android.content.Context
import android.content.res.Configuration
import android.content.res.Resources
import android.os.Build
import android.os.LocaleList
import java.util.Locale

/**
 * Idioma de la app elegido en Ajustes. "" = el del teléfono.
 * Android 13+ lo guarda y aplica el sistema; antes se guarda aquí (almacenamiento protegido, se lee antes del
 * primer desbloqueo) y cada actividad o servicio envuelve su contexto con [wrap].
 */
object AppLanguage {
    const val PHONE = ""
    private const val KEY = "tag"

    private fun prefs(context: Context) =
        context.createDeviceProtectedStorageContext().getSharedPreferences("language", Context.MODE_PRIVATE)

    fun current(context: Context): String =
        if (Build.VERSION.SDK_INT >= 33) context.getSystemService(LocaleManager::class.java).applicationLocales.toLanguageTags()
        else prefs(context).getString(KEY, PHONE).orEmpty()

    fun set(activity: Activity, tag: String) {
        if (Build.VERSION.SDK_INT >= 33) {
            // El sistema vuelve a crear las pantallas solo.
            activity.getSystemService(LocaleManager::class.java).applicationLocales =
                if (tag == PHONE) LocaleList.getEmptyLocaleList() else LocaleList.forLanguageTags(tag)
        } else {
            prefs(activity).edit().putString(KEY, tag).commit()
            if (tag == PHONE) Locale.setDefault(Resources.getSystem().configuration.locales[0])
            activity.recreate()
        }
    }

    fun wrap(base: Context): Context {
        if (Build.VERSION.SDK_INT >= 33) return base
        val tag = prefs(base).getString(KEY, PHONE).orEmpty()
        if (tag == PHONE) return base
        val locale = Locale.forLanguageTag(tag)
        Locale.setDefault(locale) // para las horas con "a. m." y los nombres de los días
        val config = Configuration(base.resources.configuration).apply { setLocale(locale) }
        return base.createConfigurationContext(config)
    }
}
