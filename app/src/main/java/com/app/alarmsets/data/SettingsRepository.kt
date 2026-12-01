package com.app.alarmsets.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.preferencesDataStoreFile
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

/** Ajustes que no son alarmas, en almacenamiento protegido del dispositivo (se leen antes del primer desbloqueo). */
@Singleton
class SettingsRepository @Inject constructor(@ApplicationContext context: Context) {
    private val store: DataStore<Preferences> = PreferenceDataStoreFactory.create {
        context.createDeviceProtectedStorageContext().preferencesDataStoreFile("settings")
    }

    val lowVolumeWarningDismissed = store.data.map { it[LOW_VOLUME_DISMISSED] ?: false }

    suspend fun dismissLowVolumeWarning() {
        store.edit { it[LOW_VOLUME_DISMISSED] = true }
    }

    private companion object {
        val LOW_VOLUME_DISMISSED = booleanPreferencesKey("lowVolumeWarningDismissed")
    }
}
