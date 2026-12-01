package com.app.alarmsets.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStoreFile
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

enum class ThemeMode { SYSTEM, LIGHT, DARK }

/** Ajustes que no son alarmas, en almacenamiento protegido del dispositivo (se leen antes del primer desbloqueo). */
@Singleton
class SettingsRepository @Inject constructor(@ApplicationContext context: Context) {
    private val store: DataStore<Preferences> = PreferenceDataStoreFactory.create {
        context.createDeviceProtectedStorageContext().preferencesDataStoreFile("settings")
    }

    val lowVolumeWarningDismissed = store.data.map { it[LOW_VOLUME_DISMISSED] ?: false }
    val theme = store.data.map { p -> ThemeMode.entries.firstOrNull { it.name == p[THEME] } ?: ThemeMode.SYSTEM }
    /** Vibración de las alarmas nuevas (el tono por defecto siempre es el de alarma del teléfono). */
    val defaultVibrate = store.data.map { it[DEFAULT_VIBRATE] ?: true }

    suspend fun dismissLowVolumeWarning() = store.edit { it[LOW_VOLUME_DISMISSED] = true }
    suspend fun setTheme(mode: ThemeMode) = store.edit { it[THEME] = mode.name }
    suspend fun setDefaultVibrate(on: Boolean) = store.edit { it[DEFAULT_VIBRATE] = on }

    private companion object {
        val LOW_VOLUME_DISMISSED = booleanPreferencesKey("lowVolumeWarningDismissed")
        val THEME = stringPreferencesKey("theme")
        val DEFAULT_VIBRATE = booleanPreferencesKey("defaultVibrate")
    }
}
