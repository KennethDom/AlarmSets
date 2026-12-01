package com.app.alarmsets.data.di

import android.content.Context
import androidx.room.Room
import com.app.alarmsets.data.RoomAlarmStore
import com.app.alarmsets.data.db.AppDatabase
import com.app.alarmsets.engine.ports.AlarmStore
import dagger.Binds
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
abstract class DataModule {
    @Binds abstract fun store(impl: RoomAlarmStore): AlarmStore

    companion object {
        // Almacenamiento protegido del dispositivo: se puede leer antes del primer desbloqueo.
        @Provides @Singleton
        fun database(@ApplicationContext context: Context): AppDatabase =
            Room.databaseBuilder(context.createDeviceProtectedStorageContext(), AppDatabase::class.java, AppDatabase.NAME)
                .build()
    }
}
