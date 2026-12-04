package com.app.alarmsets.platform

import android.content.Context
import androidx.room.Room
import com.app.alarmsets.data.db.AppDatabase
import com.app.alarmsets.data.di.DataModule
import com.app.alarmsets.engine.FakeStore
import com.app.alarmsets.engine.MutableClock
import com.app.alarmsets.engine.ports.AlarmScheduler
import com.app.alarmsets.engine.ports.AlarmStore
import com.app.alarmsets.engine.ports.PermissionSnapshot
import com.app.alarmsets.engine.ports.RingOutput
import com.app.alarmsets.platform.di.PlatformModule
import dagger.Binds
import dagger.Module
import dagger.Provides
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import dagger.hilt.testing.TestInstallIn
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import java.time.Clock
import java.time.ZoneId
import java.time.ZonedDateTime
import javax.inject.Singleton

/** Las pruebas con Hilt usan el almacén falso del motor; la base en memoria solo completa el grafo. */
@Module
@TestInstallIn(components = [SingletonComponent::class], replaces = [DataModule::class])
object TestDataModule {
    @Provides @Singleton fun fakeStore() = FakeStore()
    @Provides fun store(fake: FakeStore): AlarmStore = fake

    @Provides @Singleton
    fun database(@ApplicationContext context: Context): AppDatabase =
        Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java).allowMainThreadQueries().build()
}

/** El programador y la salida de sonido son los reales; el reloj es fijo y el trabajo de fondo corre en el momento. */
@Module
@TestInstallIn(components = [SingletonComponent::class], replaces = [PlatformModule::class])
abstract class TestPlatformModule {
    @Binds abstract fun scheduler(impl: PlatformAlarmScheduler): AlarmScheduler
    @Binds abstract fun output(impl: AndroidRingOutput): RingOutput
    @Binds abstract fun permissions(impl: HealthCheck): PermissionSnapshot
    @Binds abstract fun clock(impl: MutableClock): Clock

    companion object {
        /** Lunes 2026-11-30 05:00, como el mundo de prueba del motor. */
        @Provides @Singleton
        fun mutableClock() = MutableClock(ZonedDateTime.of(2026, 11, 30, 5, 0, 0, 0, ZoneId.of("America/Mexico_City")).toInstant())

        // Unconfined: el almacén falso no suspende, así que el receptor termina dentro de la difusión.
        @Provides @Singleton
        fun appScope(): CoroutineScope = CoroutineScope(Dispatchers.Unconfined)
    }
}
