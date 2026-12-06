package com.app.alarmsets.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import com.app.alarmsets.designs.Design
import com.app.alarmsets.engine.model.GameIds
import dagger.hilt.android.qualifiers.ApplicationContext
import java.io.File
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

enum class ThemeMode { SYSTEM, LIGHT, DARK }

/** Ajustes que no son alarmas, en almacenamiento protegido del dispositivo (se leen antes del primer desbloqueo). */
@Singleton
class SettingsRepository @Inject constructor(@ApplicationContext context: Context) {
    private val store: DataStore<Preferences> = PreferenceDataStoreFactory.create {
        // preferencesDataStoreFile usa applicationContext y acababa en el almacenamiento normal: antes del primer
        // desbloqueo no se podía leer y la app volvía a abrir el primer uso. Va a mano en el protegido
        val file = File(context.createDeviceProtectedStorageContext().filesDir, "datastore/$FILE")
        val old = File(context.filesDir, "datastore/$FILE")
        // Mover el de versiones anteriores. shortcut: si la primera lectura es antes de desbloquear, no se ve el viejo y se pierden los ajustes una vez
        if (!file.exists() && old.exists()) {
            file.parentFile?.mkdirs()
            old.copyTo(file)
            old.delete()
        }
        file
    }

    val lowVolumeWarningDismissed = store.data.map { it[LOW_VOLUME_DISMISSED] ?: false }
    val theme = store.data.map { p -> ThemeMode.entries.firstOrNull { it.name == p[THEME] } ?: ThemeMode.SYSTEM }
    /** Vibración de las alarmas nuevas (el tono por defecto siempre es el de alarma del teléfono). */
    val defaultVibrate = store.data.map { it[DEFAULT_VIBRATE] ?: true }
    /** Juego para apagar las alarmas nuevas: el que se eligió en un primer uso anterior o, si no, el gesto del diseño. */
    val defaultGame = store.data.map { it[DEFAULT_GAME] ?: GameIds.DESIGN_DEFAULT }
    /** Diseño activo; la pantalla que suena lo lee antes del primer desbloqueo para saber su gesto y su fondo. */
    val design = store.data.map { Design.of(it[DESIGN]) }
    val onboarded = store.data.map { it[ONBOARDED] ?: false }
    /** Tras restaurar una copia, el primer uso solo repite los permisos. */
    val permissionsOnly = store.data.map { it[PERMISSIONS_ONLY] ?: false }

    suspend fun dismissLowVolumeWarning() = store.edit { it[LOW_VOLUME_DISMISSED] = true }
    suspend fun setTheme(mode: ThemeMode) = store.edit { it[THEME] = mode.name }
    suspend fun setDesign(design: Design) = store.edit { it[DESIGN] = design.id }
    suspend fun setDefaultVibrate(on: Boolean) = store.edit { it[DEFAULT_VIBRATE] = on }
    suspend fun finishOnboarding() = store.edit {
        it[ONBOARDED] = true
    }
    /** Los permisos no viajan con la copia: si ya se había hecho el primer uso, se repiten solo los permisos. */
    suspend fun repeatPermissionsAfterRestore() = store.edit {
        if (it[ONBOARDED] == true) {
            it[ONBOARDED] = false
            it[PERMISSIONS_ONLY] = true
        }
    }
    suspend fun finishPermissionsOnly() = store.edit {
        it[ONBOARDED] = true
        it[PERMISSIONS_ONLY] = false
    }

    private companion object {
        const val FILE = "settings.preferences_pb"
        val LOW_VOLUME_DISMISSED = booleanPreferencesKey("lowVolumeWarningDismissed")
        val THEME = stringPreferencesKey("theme")
        val DEFAULT_VIBRATE = booleanPreferencesKey("defaultVibrate")
        val DEFAULT_GAME = stringPreferencesKey("defaultGame")
        val DESIGN = stringPreferencesKey("designId")
        val ONBOARDED = booleanPreferencesKey("onboarded")
        val PERMISSIONS_ONLY = booleanPreferencesKey("permissionsOnly")
    }
}
