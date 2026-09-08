package com.simplereminder.data.repository

import com.simplereminder.data.local.ReminderEntity
import kotlinx.coroutines.flow.Flow

/**
 * Repository interface for reminder data. Phase 2 implementation is local-only (Room).
 * Phase 3 adds Firestore sync behind the same interface.
 */
interface ReminderRepository {
    fun getAllReminders(): Flow<List<ReminderEntity>>
    fun getOverdueReminders(): Flow<List<ReminderEntity>>
    fun getUpcomingReminders(): Flow<List<ReminderEntity>>
    fun getCompletedReminders(): Flow<List<ReminderEntity>>

    suspend fun getReminderById(id: String): ReminderEntity?
    suspend fun addReminder(entity: ReminderEntity)
    suspend fun updateReminder(entity: ReminderEntity)
    suspend fun deleteReminder(id: String)
    suspend fun completeReminder(id: String)
    suspend fun uncompleteReminder(id: String)
    suspend fun snoozeReminder(id: String, minutes: Int)
    suspend fun getNextAlarmRequestCode(): Int
}
