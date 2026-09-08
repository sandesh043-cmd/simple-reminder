package com.simplereminder.data.local

import org.junit.Assert.assertTrue
import org.junit.Assert.assertFalse
import org.junit.Test
import java.io.File

class ReminderDaoQueryTest {
    @Test
    fun pendingDeletesOnlyReturnsUnsyncedTombstones() {
        val source = listOf(
            File("src/main/java/com/simplereminder/data/local/ReminderDao.kt"),
            File("app/src/main/java/com/simplereminder/data/local/ReminderDao.kt")
        ).firstOrNull { it.exists() }
            ?: error("ReminderDao.kt source file not found")

        val text = source.readText()

        assertTrue(text.contains("SELECT * FROM reminders WHERE is_deleted = 1 AND is_synced = 0"))
    }

    @Test
    fun completedRemindersQueryIsNotCapped() {
        val source = listOf(
            File("src/main/java/com/simplereminder/data/local/ReminderDao.kt"),
            File("app/src/main/java/com/simplereminder/data/local/ReminderDao.kt")
        ).firstOrNull { it.exists() }
            ?: error("ReminderDao.kt source file not found")

        val completedQuery = source.readText()
            .substringAfter("WHERE status = 'completed' AND is_deleted = 0")
            .substringBefore("fun getCompletedReminders")

        assertFalse(completedQuery.contains("LIMIT", ignoreCase = true))
    }
}
