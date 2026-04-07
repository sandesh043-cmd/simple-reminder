package com.simplereminder.domain.model

enum class RepeatPattern(val key: String, val label: String) {
    ONE_OFF("one-off", "One-off"),
    DAILY("daily", "Daily"),
    WEEKLY("weekly", "Weekly"),
    BI_WEEKLY("bi-weekly", "Every 2 weeks"),
    TRI_WEEKLY("tri-weekly", "Every 3 weeks"),
    MONTHLY("monthly", "Monthly"),
    QUARTERLY("quarterly", "Quarterly"),
    YEARLY("yearly", "Yearly"),
    WEEKENDS("weekends", "Weekends"),
    LAST_FRIDAY("last-friday", "Last Friday/mo"),
    LAST_SATURDAY("last-saturday", "Last Saturday/mo"),
    LAST_SUNDAY("last-sunday", "Last Sunday/mo"),
    LAST_DAY("last-day", "Last day/mo"),
    LAST_FRIDAY_QUARTER("last-friday-quarter", "Last Friday/quarter"),
    LAST_SATURDAY_QUARTER("last-saturday-quarter", "Last Saturday/quarter"),
    LAST_SUNDAY_QUARTER("last-sunday-quarter", "Last Sunday/quarter");

    companion object {
        fun fromKey(key: String): RepeatPattern =
            entries.find { it.key == key } ?: ONE_OFF
    }
}
