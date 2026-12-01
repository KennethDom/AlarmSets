package com.app.alarmsets.data.db

import androidx.room.Dao
import androidx.room.Database
import androidx.room.Insert
import androidx.room.Query
import androidx.room.RoomDatabase
import androidx.room.Transaction
import androidx.room.Upsert
import kotlinx.coroutines.flow.Flow

@Database(
    entities = [GroupEntity::class, AlarmEntity::class, RingSessionEntity::class, ScheduledIdEntity::class, EventLogEntity::class],
    version = 1,
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun groups(): GroupDao
    abstract fun alarms(): AlarmDao
    abstract fun sessions(): RingSessionDao
    abstract fun scheduled(): ScheduledIdDao
    abstract fun events(): EventLogDao

    companion object {
        const val NAME = "alarmsets.db"
    }
}

@Dao
interface GroupDao {
    @Query("SELECT * FROM groups ORDER BY createdAt") suspend fun all(): List<GroupEntity>
    @Query("SELECT * FROM groups WHERE id = :id") suspend fun get(id: Long): GroupEntity?
    @Insert suspend fun insert(group: GroupEntity): Long
}

@Dao
interface AlarmDao {
    @Query("SELECT * FROM alarms") suspend fun all(): List<AlarmEntity>
    @Query("SELECT * FROM alarms WHERE id = :id") suspend fun get(id: Long): AlarmEntity?
    @Query("SELECT * FROM alarms WHERE label = :label LIMIT 1") suspend fun findByLabel(label: String): AlarmEntity?
    @Query("SELECT COUNT(*) FROM alarms") suspend fun count(): Int
    @Upsert suspend fun upsert(alarm: AlarmEntity): Long
    @Query("UPDATE alarms SET enabled = :enabled WHERE id = :id") suspend fun setEnabled(id: Long, enabled: Boolean)
}

@Dao
interface RingSessionDao {
    @Query("SELECT * FROM ring_sessions") suspend fun all(): List<RingSessionEntity>
    @Query("SELECT * FROM ring_sessions WHERE alarmId = :id") suspend fun get(id: Long): RingSessionEntity?
    @Query("SELECT * FROM ring_sessions WHERE state IN ('RINGING', 'EMERGENCY_HOLD') LIMIT 1")
    fun observeActive(): Flow<RingSessionEntity?>
    @Upsert suspend fun upsert(session: RingSessionEntity)
    @Query("DELETE FROM ring_sessions WHERE alarmId = :id") suspend fun delete(id: Long)
    @Query("UPDATE ring_sessions SET timerEndsAt = :endsAt WHERE alarmId = :id") suspend fun setTimer(id: Long, endsAt: Long?)
    @Query("DELETE FROM ring_sessions") suspend fun clear()
}

@Dao
interface ScheduledIdDao {
    @Query("SELECT * FROM scheduled_ids") suspend fun all(): List<ScheduledIdEntity>
    @Query("DELETE FROM scheduled_ids") suspend fun clear()
    @Insert suspend fun insertAll(ids: List<ScheduledIdEntity>)
    @Query("UPDATE scheduled_ids SET firedAt = :at WHERE alarmId = :id") suspend fun markFired(id: Long, at: Long)

    @Transaction
    suspend fun replace(ids: List<ScheduledIdEntity>) {
        clear()
        insertAll(ids)
    }
}

@Dao
interface EventLogDao {
    @Insert suspend fun insert(event: EventLogEntity)
    @Query("DELETE FROM event_log WHERE id NOT IN (SELECT id FROM event_log ORDER BY id DESC LIMIT 500)") suspend fun trim()
    @Query("SELECT * FROM event_log ORDER BY id") suspend fun all(): List<EventLogEntity>
    @Query("DELETE FROM event_log") suspend fun clear()

    @Transaction
    suspend fun add(event: EventLogEntity) {
        insert(event)
        trim()
    }
}
