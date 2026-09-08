package com.simplereminder.domain.model

enum class ReminderCategory(val key: String, val label: String) {
    PERSONAL("personal", "Personal"),
    WORK("work", "Work"),
    HEALTH("health", "Health"),
    TRADING("trading", "Trading"),
    BIRTHDAYS("birthdays", "Birthdays");

    companion object {
        fun fromKey(key: String): ReminderCategory =
            entries.find { it.key == key } ?: PERSONAL
    }
}
