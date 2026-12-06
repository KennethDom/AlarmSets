package com.app.alarmsets.data.db

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(tableName = "groups")
data class GroupEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val enabled: Boolean,
    val createdAt: Long,
    @ColumnInfo(defaultValue = "bell") val icon: String = "bell",
)

@Entity(
    tableName = "alarms",
    foreignKeys = [ForeignKey(GroupEntity::class, ["id"], ["groupId"], onDelete = ForeignKey.CASCADE)],
    indices = [Index("groupId")],
)
data class AlarmEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val groupId: Long?,
    val hour: Int,
    val minute: Int,
    val days: Int,
    val enabled: Boolean,
    val label: String,
    val dismissGameId: String,
    val difficulty: String,
    val snoozeMinutes: Int,
    val snoozeMax: Int,
    val ringtone: String?,
    val vibrate: Boolean,
    @ColumnInfo(defaultValue = "0") val skipUntil: Long = 0,
    @ColumnInfo(defaultValue = "dusk") val background: String = "dusk",
)

// Sin clave foránea a propósito: si se borra la alarma, el reconciliador todavía ve la sesión y la detiene.
@Entity(tableName = "ring_sessions")
data class RingSessionEntity(
    @PrimaryKey val alarmId: Long,
    val state: String,
    val snoozeCount: Int,
    val timeoutCount: Int,
    val currentDifficulty: String,
    val nextFireAt: Long?,
    val queuedAt: Long?,
    val startedAt: Long,
    val timerEndsAt: Long?,
)

// Sin clave foránea: guarda también ids de alarmas borradas, para cancelarlas en Android.
@Entity(tableName = "scheduled_ids")
data class ScheduledIdEntity(
    @PrimaryKey val alarmId: Long,
    val at: Long,
    val firedAt: Long?,
)

@Entity(tableName = "event_log")
data class EventLogEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val at: Long,
    val type: String,
    val alarmId: Long?,
    val reason: String,
    val permissions: String,
)
