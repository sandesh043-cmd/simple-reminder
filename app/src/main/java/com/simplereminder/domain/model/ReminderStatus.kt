package com.simplereminder.domain.model

enum class ReminderStatus(val key: String) {
    ACTIVE("active"),
    COMPLETED("completed"),
    SNOOZED("snoozed"),
    DELETED("deleted");

    companion object {
        fun fromKey(key: String): ReminderStatus =
            entries.find { it.key == key } ?: ACTIVE
    }
}
