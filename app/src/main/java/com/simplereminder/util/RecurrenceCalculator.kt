package com.simplereminder.util

import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import java.time.ZonedDateTime
import java.time.temporal.TemporalAdjusters

/**
 * Computes the next occurrence of a recurring reminder.
 *
 * All calculations happen in local time (using [timeZone], [localHour], [localMinute])
 * and the result is converted back to UTC epoch millis.  This ensures that "daily at
 * 9:00 AM" fires at 9:00 AM local wall-clock time even across DST transitions or
 * timezone changes.
 *
 * This is a faithful port of the JavaScript `calculateNextOccurrence` function in
 * `app.js:288-422`.
 */
object RecurrenceCalculator {

    private val dayOfWeekMap = mapOf(
        "sunday" to DayOfWeek.SUNDAY,
        "monday" to DayOfWeek.MONDAY,
        "tuesday" to DayOfWeek.TUESDAY,
        "wednesday" to DayOfWeek.WEDNESDAY,
        "thursday" to DayOfWeek.THURSDAY,
        "friday" to DayOfWeek.FRIDAY,
        "saturday" to DayOfWeek.SATURDAY
    )

    /**
     * @param currentDateUtc  The current fire time (UTC epoch millis).
     * @param repeat           Repeat pattern key, e.g. "daily", "every-monday".
     * @param localHour        Hour (0-23) in the reminder's timezone.
     * @param localMinute      Minute (0-59) in the reminder's timezone.
     * @param timeZone         IANA timezone, e.g. "America/New_York".
     * @return The next fire time as UTC epoch millis, guaranteed to be in the future.
     */
    fun calculateNextOccurrence(
        currentDateUtc: Long,
        repeat: String,
        localHour: Int,
        localMinute: Int,
        timeZone: String,
        nowUtc: Long = System.currentTimeMillis()
    ): Long {
        val zone = try { ZoneId.of(timeZone) } catch (_: Exception) { ZoneId.systemDefault() }
        val now = java.time.Instant.ofEpochMilli(nowUtc).atZone(zone)
        val baseInstant = java.time.Instant.ofEpochMilli(currentDateUtc)
        val storedLocal = ZonedDateTime.ofInstant(baseInstant, zone).toLocalDate()

        // Advance from the stored occurrence, not from today. Starting from
        // today can skip calendar-shaped patterns such as "last Saturday".
        var nextDate = computeNextDate(storedLocal, repeat)
        val time = LocalTime.of(localHour, localMinute)

        // Safety: keep advancing if the computed date is still not in the future.
        // This handles edge cases like overdue reminders or late alarm delivery.
        var nextZoned = ZonedDateTime.of(nextDate, time, zone)
        while (!nextZoned.isAfter(now)) {
            nextDate = computeNextDate(nextDate, repeat)
            nextZoned = ZonedDateTime.of(nextDate, time, zone)
        }

        return nextZoned.toInstant().toEpochMilli()
    }

    // NOTE: recomputeNextFireTime was removed.  It blindly returned
    // "today at localHour:localMinute" for ANY repeat pattern, which meant
    // ACTION_DATE_CHANGED (fired every midnight by Android) reset ALL
    // recurring reminders' dates to today.  BootReceiver no longer calls it.
    // If timezone-aware rescheduling is ever needed, use
    // calculateNextOccurrence(currentDateUtc, ...) which preserves the
    // original scheduled date.

    private fun computeNextDate(currentDate: LocalDate, repeat: String): LocalDate {
        return when (repeat) {
            "daily" -> currentDate.plusDays(1)
            "weekly" -> currentDate.plusWeeks(1)
            "bi-weekly" -> currentDate.plusWeeks(2)
            "tri-weekly" -> currentDate.plusWeeks(3)
            "monthly" -> currentDate.plusMonths(1)
            "quarterly" -> currentDate.plusMonths(3)
            "yearly" -> currentDate.plusYears(1)

            "weekdays" -> {
                var next = currentDate.plusDays(1)
                while (next.dayOfWeek == DayOfWeek.SATURDAY || next.dayOfWeek == DayOfWeek.SUNDAY) {
                    next = next.plusDays(1)
                }
                next
            }

            "weekends" -> {
                var next = currentDate.plusDays(1)
                while (next.dayOfWeek != DayOfWeek.SATURDAY && next.dayOfWeek != DayOfWeek.SUNDAY) {
                    next = next.plusDays(1)
                }
                next
            }

            // Every specific day of week: find the next occurrence of targetDay
            // after currentDate (always advances to the next matching weekday).
            "every-sunday", "every-monday", "every-tuesday", "every-wednesday",
            "every-thursday", "every-friday", "every-saturday" -> {
                val dayName = repeat.removePrefix("every-")
                val targetDay = dayOfWeekMap[dayName] ?: DayOfWeek.MONDAY
                currentDate.plusDays(1).with(TemporalAdjusters.nextOrSame(targetDay))
            }

            // First [weekday] of next month
            "first-sunday", "first-monday", "first-tuesday", "first-wednesday",
            "first-thursday", "first-friday", "first-saturday" -> {
                val dayName = repeat.removePrefix("first-")
                val targetDay = dayOfWeekMap[dayName] ?: DayOfWeek.MONDAY
                getFirstWeekdayOfNextMonth(currentDate, targetDay)
            }

            // Last [weekday] of next month
            "last-sunday", "last-monday", "last-tuesday", "last-wednesday",
            "last-thursday", "last-friday", "last-saturday" -> {
                val dayName = repeat.removePrefix("last-")
                val targetDay = dayOfWeekMap[dayName] ?: DayOfWeek.MONDAY
                getLastWeekdayOfNextMonth(currentDate, targetDay)
            }

            "last-day" -> getLastDayOfNextMonth(currentDate)

            // Last Friday/Saturday/Sunday of next quarter
            "last-friday-quarter" -> getLastWeekdayOfNextQuarter(currentDate, DayOfWeek.FRIDAY)
            "last-saturday-quarter" -> getLastWeekdayOfNextQuarter(currentDate, DayOfWeek.SATURDAY)
            "last-sunday-quarter" -> getLastWeekdayOfNextQuarter(currentDate, DayOfWeek.SUNDAY)

            // Fallback: treat as daily
            else -> currentDate.plusDays(1)
        }
    }

    /**
     * First occurrence of [targetDay] in the month after [currentDate].
     * Mirrors JS `getFirstWeekdayOfMonth`.
     */
    private fun getFirstWeekdayOfNextMonth(currentDate: LocalDate, targetDay: DayOfWeek): LocalDate {
        val firstOfNextMonth = currentDate.plusMonths(1).withDayOfMonth(1)
        return firstOfNextMonth.with(TemporalAdjusters.firstInMonth(targetDay))
    }

    /**
     * Last occurrence of [targetDay] in the month after [currentDate].
     * Mirrors JS `getLastWeekdayOfMonth`.
     */
    private fun getLastWeekdayOfNextMonth(currentDate: LocalDate, targetDay: DayOfWeek): LocalDate {
        val nextMonth = currentDate.plusMonths(1)
        val lastDayOfNextMonth = nextMonth.with(TemporalAdjusters.lastDayOfMonth())
        return lastDayOfNextMonth.with(TemporalAdjusters.previousOrSame(targetDay))
    }

    /**
     * Last calendar day of the month after [currentDate].
     * Mirrors JS `getLastDayOfMonth`.
     */
    private fun getLastDayOfNextMonth(currentDate: LocalDate): LocalDate {
        return currentDate.plusMonths(1).with(TemporalAdjusters.lastDayOfMonth())
    }

    /**
     * Last occurrence of [targetDay] in the next quarter after [currentDate].
     * Quarters: Q1=Jan-Mar, Q2=Apr-Jun, Q3=Jul-Sep, Q4=Oct-Dec.
     */
    private fun getLastWeekdayOfNextQuarter(currentDate: LocalDate, targetDay: DayOfWeek): LocalDate {
        val currentMonth = currentDate.monthValue
        // Find the last month of the next quarter
        val currentQuarter = (currentMonth - 1) / 3 // 0-based: 0,1,2,3
        val nextQuarter = (currentQuarter + 1) % 4
        val lastMonthOfNextQuarter = (nextQuarter * 3) + 3 // 3, 6, 9, or 12
        val yearOffset = if (nextQuarter == 0 && currentQuarter == 3) 1 else 0
        val lastDayOfQuarter = LocalDate.of(
            currentDate.year + yearOffset,
            lastMonthOfNextQuarter,
            1
        ).with(TemporalAdjusters.lastDayOfMonth())
        return lastDayOfQuarter.with(TemporalAdjusters.previousOrSame(targetDay))
    }
}



