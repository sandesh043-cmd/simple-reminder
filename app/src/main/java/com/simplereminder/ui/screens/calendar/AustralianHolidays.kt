package com.simplereminder.ui.screens.calendar

import java.time.DayOfWeek
import java.time.LocalDate
import java.time.Month
import java.time.temporal.TemporalAdjusters

/**
 * Type of calendar event for styling purposes.
 */
enum class HolidayType {
    NATIONAL,       // National public holidays (all of Australia)
    VICTORIA,       // Victoria-specific public holidays
    MELBOURNE_EVENT // Notable Melbourne events/festivals (not public holidays)
}

data class CalendarEvent(
    val name: String,
    val date: LocalDate,
    val type: HolidayType,
    val description: String = ""
)

/**
 * Computes all Victorian + National public holidays and notable Melbourne events
 * for a given year. Handles movable holidays (Easter, Queen's Birthday, etc.)
 * correctly using date calculation rules.
 */
object AustralianHolidays {

    fun getHolidaysForYear(year: Int): List<CalendarEvent> {
        val holidays = mutableListOf<CalendarEvent>()

        // ═══════════════════════════════════════════════════════════
        // NATIONAL PUBLIC HOLIDAYS
        // ═══════════════════════════════════════════════════════════

        // New Year's Day - Jan 1
        holidays.add(CalendarEvent(
            "New Year's Day", LocalDate.of(year, 1, 1),
            HolidayType.NATIONAL, "National public holiday"
        ))

        // Australia Day - Jan 26
        holidays.add(CalendarEvent(
            "Australia Day", LocalDate.of(year, 1, 26),
            HolidayType.NATIONAL, "National public holiday"
        ))

        // Easter dates (Good Friday, Saturday, Easter Sunday, Easter Monday)
        val easterSunday = computeEasterSunday(year)
        holidays.add(CalendarEvent(
            "Good Friday", easterSunday.minusDays(2),
            HolidayType.NATIONAL, "National public holiday"
        ))
        holidays.add(CalendarEvent(
            "Easter Saturday", easterSunday.minusDays(1),
            HolidayType.NATIONAL, "National public holiday"
        ))
        holidays.add(CalendarEvent(
            "Easter Sunday", easterSunday,
            HolidayType.NATIONAL, "National public holiday"
        ))
        holidays.add(CalendarEvent(
            "Easter Monday", easterSunday.plusDays(1),
            HolidayType.NATIONAL, "National public holiday"
        ))

        // Anzac Day - Apr 25
        holidays.add(CalendarEvent(
            "Anzac Day", LocalDate.of(year, 4, 25),
            HolidayType.NATIONAL, "National public holiday"
        ))

        // Queen's Birthday (VIC) - Second Monday of June
        val queensBirthday = LocalDate.of(year, 6, 1)
            .with(TemporalAdjusters.dayOfWeekInMonth(2, DayOfWeek.MONDAY))
        holidays.add(CalendarEvent(
            "Queen's Birthday", queensBirthday,
            HolidayType.NATIONAL, "National public holiday (VIC: 2nd Mon of June)"
        ))

        // Christmas Day - Dec 25
        holidays.add(CalendarEvent(
            "Christmas Day", LocalDate.of(year, 12, 25),
            HolidayType.NATIONAL, "National public holiday"
        ))

        // Boxing Day - Dec 26
        holidays.add(CalendarEvent(
            "Boxing Day", LocalDate.of(year, 12, 26),
            HolidayType.NATIONAL, "National public holiday"
        ))

        // ═══════════════════════════════════════════════════════════
        // VICTORIA-SPECIFIC PUBLIC HOLIDAYS
        // ═══════════════════════════════════════════════════════════

        // Melbourne Cup Day - First Tuesday of November
        val melbourneCup = LocalDate.of(year, 11, 1)
            .with(TemporalAdjusters.dayOfWeekInMonth(1, DayOfWeek.TUESDAY))
        holidays.add(CalendarEvent(
            "Melbourne Cup Day", melbourneCup,
            HolidayType.VICTORIA, "Victoria public holiday - The race that stops a nation"
        ))

        // AFL Grand Final Friday - Friday before the last Saturday of September
        val lastSatSep = LocalDate.of(year, 9, 1)
            .with(TemporalAdjusters.lastInMonth(DayOfWeek.SATURDAY))
        val aflGrandFinalFriday = lastSatSep.minusDays(1)
        holidays.add(CalendarEvent(
            "AFL Grand Final Friday", aflGrandFinalFriday,
            HolidayType.VICTORIA, "Victoria public holiday"
        ))

        // ═══════════════════════════════════════════════════════════
        // NOTABLE MELBOURNE EVENTS & FESTIVALS
        // ═══════════════════════════════════════════════════════════

        // Australian Open - typically starts 2nd or 3rd Monday of January, runs 2 weeks
        val aoStart = LocalDate.of(year, 1, 1)
            .with(TemporalAdjusters.dayOfWeekInMonth(2, DayOfWeek.MONDAY))
        holidays.add(CalendarEvent(
            "Australian Open (starts)", aoStart,
            HolidayType.MELBOURNE_EVENT, "Grand Slam tennis at Melbourne Park"
        ))

        // Formula 1 Australian Grand Prix - typically mid-March
        val f1Weekend = LocalDate.of(year, 3, 1)
            .with(TemporalAdjusters.dayOfWeekInMonth(3, DayOfWeek.SUNDAY))
        holidays.add(CalendarEvent(
            "F1 Australian Grand Prix", f1Weekend,
            HolidayType.MELBOURNE_EVENT, "Formula 1 at Albert Park, Melbourne"
        ))

        // Melbourne International Comedy Festival - starts late March/early April, ~4 weeks
        holidays.add(CalendarEvent(
            "Melbourne Comedy Festival (starts)", LocalDate.of(year, 3, 27),
            HolidayType.MELBOURNE_EVENT, "One of the largest comedy festivals in the world"
        ))

        // Anzac Day March (already a national holiday, but adding the Melbourne event context)
        // Skipped as Anzac Day is already in national holidays

        // Melbourne International Film Festival (MIFF) - typically August
        holidays.add(CalendarEvent(
            "MIFF (starts)", LocalDate.of(year, 8, 1)
                .with(TemporalAdjusters.dayOfWeekInMonth(1, DayOfWeek.THURSDAY)),
            HolidayType.MELBOURNE_EVENT, "Melbourne International Film Festival"
        ))

        // Melbourne Cup Carnival / Spring Racing (broader context around Cup Day)
        // Already covered by Melbourne Cup Day public holiday

        // White Night Melbourne - typically February/March
        holidays.add(CalendarEvent(
            "White Night Melbourne", LocalDate.of(year, 2, 1)
                .with(TemporalAdjusters.dayOfWeekInMonth(3, DayOfWeek.SATURDAY)),
            HolidayType.MELBOURNE_EVENT, "All-night arts and culture festival"
        ))

        // Moomba Festival - Labour Day weekend (2nd Mon of March)
        val labourDay = LocalDate.of(year, 3, 1)
            .with(TemporalAdjusters.dayOfWeekInMonth(2, DayOfWeek.MONDAY))
        holidays.add(CalendarEvent(
            "Labour Day", labourDay,
            HolidayType.VICTORIA, "Victoria public holiday"
        ))
        holidays.add(CalendarEvent(
            "Moomba Festival", labourDay,
            HolidayType.MELBOURNE_EVENT, "Melbourne's free community festival on the Yarra"
        ))

        // Melbourne Food & Wine Festival - typically March
        holidays.add(CalendarEvent(
            "Melbourne Food & Wine Festival", LocalDate.of(year, 3, 1)
                .with(TemporalAdjusters.dayOfWeekInMonth(1, DayOfWeek.FRIDAY)),
            HolidayType.MELBOURNE_EVENT, "Celebrating Melbourne's world-class food scene"
        ))

        // Diwali Festival of Lights - typically October/November
        holidays.add(CalendarEvent(
            "Diwali Festival", LocalDate.of(year, 10, 1)
                .with(TemporalAdjusters.dayOfWeekInMonth(4, DayOfWeek.SATURDAY)),
            HolidayType.MELBOURNE_EVENT, "Festival of Lights celebrations in Federation Square"
        ))

        // New Year's Eve fireworks
        holidays.add(CalendarEvent(
            "New Year's Eve", LocalDate.of(year, 12, 31),
            HolidayType.MELBOURNE_EVENT, "Melbourne NYE fireworks at Docklands & CBD"
        ))

        return holidays.sortedBy { it.date }
    }

    /**
     * Compute Easter Sunday using the Anonymous Gregorian algorithm.
     */
    private fun computeEasterSunday(year: Int): LocalDate {
        val a = year % 19
        val b = year / 100
        val c = year % 100
        val d = b / 4
        val e = b % 4
        val f = (b + 8) / 25
        val g = (b - f + 1) / 3
        val h = (19 * a + b - d - g + 15) % 30
        val i = c / 4
        val k = c % 4
        val l = (32 + 2 * e + 2 * i - h - k) % 7
        val m = (a + 11 * h + 22 * l) / 451
        val month = (h + l - 7 * m + 114) / 31
        val day = ((h + l - 7 * m + 114) % 31) + 1
        return LocalDate.of(year, month, day)
    }

    /**
     * Get holidays for a specific month across the current and next year
     * (to support year-boundary scrolling).
     */
    fun getHolidaysForMonth(year: Int, month: Int): List<CalendarEvent> {
        return getHolidaysForYear(year).filter {
            it.date.monthValue == month && it.date.year == year
        }
    }

    /**
     * Get upcoming holidays that are exactly 3 days away (for reminder scheduling).
     */
    fun getHolidaysIn3Days(fromDate: LocalDate): List<CalendarEvent> {
        val targetDate = fromDate.plusDays(3)
        val allHolidays = getHolidaysForYear(targetDate.year)
        return allHolidays.filter {
            it.date == targetDate && (it.type == HolidayType.NATIONAL || it.type == HolidayType.VICTORIA)
        }
    }
}
