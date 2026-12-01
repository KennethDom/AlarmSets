package com.app.alarmsets.platform.di

import com.app.alarmsets.engine.ports.AlarmScheduler
import com.app.alarmsets.engine.ports.PermissionSnapshot
import com.app.alarmsets.engine.ports.RingOutput
import com.app.alarmsets.platform.AndroidRingOutput
import com.app.alarmsets.platform.HealthCheck
import com.app.alarmsets.platform.PlatformAlarmScheduler
import dagger.Binds
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import java.time.Clock
import java.time.Instant
import java.time.ZoneId
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
abstract class PlatformModule {
    @Binds abstract fun scheduler(impl: PlatformAlarmScheduler): AlarmScheduler
    @Binds abstract fun output(impl: AndroidRingOutput): RingOutput
    @Binds abstract fun permissions(impl: HealthCheck): PermissionSnapshot

    companion object {
        /** Lee la zona horaria en cada llamada: `Clock.systemDefaultZone()` se quedaría con la zona vieja. */
        @Provides @Singleton
        fun clock(): Clock = object : Clock() {
            override fun getZone(): ZoneId = ZoneId.systemDefault()
            override fun withZone(zone: ZoneId): Clock = system(zone)
            override fun instant(): Instant = Instant.now()
        }

        @Provides @Singleton
        fun appScope(): CoroutineScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    }
}
