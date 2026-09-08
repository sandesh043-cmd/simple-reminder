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
    WEEKDAYS("weekdays", "Weekdays"),
    WEEKENDS("weekends", "Weekends"),
    EVERY_SUNDAY("every-sunday", "Every Sunday"),
    EVERY_MONDAY("every-monday", "Every Monday"),
    EVERY_TUESDAY("every-tuesday", "Every Tuesday"),
    EVERY_WEDNESDAY("every-wednesday", "Every Wednesday"),
    EVERY_THURSDAY("every-thursday", "Every Thursday"),
    EVERY_FRIDAY("every-friday", "Every Friday"),
    EVERY_SATURDAY("every-saturday", "Every Saturday"),
    FIRST_SUNDAY("first-sunday", "First Sunday/mo"),
    FIRST_MONDAY("first-monday", "First Monday/mo"),
    FIRST_TUESDAY("first-tuesday", "First Tuesday/mo"),
    FIRST_WEDNESDAY("first-wednesday", "First Wednesday/mo"),
    FIRST_THURSDAY("first-thursday", "First Thursday/mo"),
    FIRST_FRIDAY("first-friday", "First Friday/mo"),
    FIRST_SATURDAY("first-saturday", "First Saturday/mo"),
    LAST_SUNDAY("last-sunday", "Last Sunday/mo"),
    LAST_MONDAY("last-monday", "Last Monday/mo"),
    LAST_TUESDAY("last-tuesday", "Last Tuesday/mo"),
    LAST_WEDNESDAY("last-wednesday", "Last Wednesday/mo"),
    LAST_THURSDAY("last-thursday", "Last Thursday/mo"),
    LAST_FRIDAY("last-friday", "Last Friday/mo"),
    LAST_SATURDAY("last-saturday", "Last Saturday/mo"),
    LAST_DAY("last-day", "Last day/mo"),
    LAST_FRIDAY_QUARTER("last-friday-quarter", "Last Friday/quarter"),
    LAST_SATURDAY_QUARTER("last-saturday-quarter", "Last Saturday/quarter"),
    LAST_SUNDAY_QUARTER("last-sunday-quarter", "Last Sunday/quarter");

    companion object {
        fun fromKey(key: String): RepeatPattern =
            entries.find { it.key == key } ?: ONE_OFF
    }
}
