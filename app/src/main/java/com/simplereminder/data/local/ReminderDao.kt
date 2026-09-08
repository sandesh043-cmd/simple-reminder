package com.simplereminder.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface ReminderDao {

    // ---- Observable queries (UI) ----

    @Query("""
        SELECT * FROM reminders
        WHERE is_deleted = 0 AND status != 'deleted'
        ORDER BY date_time_utc ASC
    """)
    fun getAllReminders(): Flow<List<ReminderEntity>>

    @Query("""
        SELECT * FROM reminders
        WHERE status = 'active' AND is_deleted = 0
              AND date_time_utc > :nowUtc
        ORDER BY date_time_utc ASC
    """)
    fun getUpcomingActiveReminders(nowUtc: Long): Flow<List<ReminderEntity>>

    @Query("""
        SELECT * FROM reminders
        WHERE status = 'active' AND is_deleted = 0
              AND date_time_utc <= :nowUtc
        ORDER BY date_time_utc ASC
    """)
    fun getOverdueReminders(nowUtc: Long): Flow<List<ReminderEntity>>

    @Query("""
        SELECT * FROM reminders
        WHERE status = 'completed' AND is_deleted = 0
        ORDER BY completed_at_utc DESC
    """)
    fun getCompletedReminders(): Flow<List<ReminderEntity>>

    // ---- One-shot queries ----

    @Query("SELECT * FROM reminders WHERE id = :id")
    suspend fun getReminderById(id: String): ReminderEntity?

    @Query("""
        SELECT * FROM reminders
        WHERE status IN ('active', 'snoozed') AND is_deleted = 0
    """)
    suspend fun getAllSchedulableReminders(): List<ReminderEntity>

    @Query("SELECT * FROM reminders WHERE is_synced = 0 AND is_deleted = 0")
    suspend fun getUnsyncedReminders(): List<ReminderEntity>

    @Query("SELECT * FROM reminders WHERE is_deleted = 1 AND is_synced = 0")
    suspend fun getPendingDeletes(): List<ReminderEntity>

    @Query("SELECT MAX(alarm_request_code) FROM reminders")
    suspend fun getMaxAlarmRequestCode(): Int?

    // ---- Writes ----

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(reminder: ReminderEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(reminders: List<ReminderEntity>)

    @Query("DELETE FROM reminders WHERE id = :id")
    suspend fun hardDelete(id: String)

    @Query("DELETE FROM reminders")
    suspend fun deleteAll()

    @Query("UPDATE reminders SET is_synced = :synced WHERE id = :id")
    suspend fun updateSyncStatus(id: String, synced: Boolean)
}
