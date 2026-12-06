package com.app.alarmsets.platform

import android.content.Context
import android.media.AudioManager

/** Sonido de las alarmas: lo cambia Ajustes y lo lee el servicio que suena (almacenamiento protegido: sirve antes del primer desbloqueo). */
class RingSettings(context: Context) {
    private val prefs = context.createDeviceProtectedStorageContext().getSharedPreferences("ring", Context.MODE_PRIVATE)
    private val audio = context.getSystemService(AudioManager::class.java)

    /** Segundos en que el volumen sube de 0 al elegido; 0 = suena fuerte desde el inicio. */
    var gradualSeconds: Int
        get() = prefs.getInt(GRADUAL, 0)
        set(value) = prefs.edit().putInt(GRADUAL, value).apply()

    /** Volumen de alarma del teléfono (el mismo de los ajustes de Android), en pasos de 0 a [volumeMax]. */
    val volumeMax: Int get() = audio.getStreamMaxVolume(AudioManager.STREAM_ALARM)
    var volume: Int
        get() = audio.getStreamVolume(AudioManager.STREAM_ALARM)
        set(value) {
            // Algunos teléfonos no dejan cambiarlo con No molestar; entonces el deslizador regresa a su valor real.
            runCatching { audio.setStreamVolume(AudioManager.STREAM_ALARM, value.coerceIn(0, volumeMax), 0) }
        }

    companion object {
        private const val GRADUAL = "gradualSeconds"
        /** Opciones de "Subir el volumen de forma gradual": nunca, y de 5 en 5 hasta 60 segundos. */
        val GRADUAL_CHOICES = listOf(0) + (5..60 step 5)
    }
}
