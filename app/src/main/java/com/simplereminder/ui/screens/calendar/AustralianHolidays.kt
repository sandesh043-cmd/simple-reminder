package com.simplereminder.ui.screens.calendar

import java.time.DayOfWeek
import java.time.LocalDate
import java.time.Month
import java.time.temporal.TemporalAdjusters

/**
 * Type of calendar event for styling purposes.
 */
enum class HolidayType {
    NATIONAL,        // Australia-wide public holidays or nationally observed public holidays
    VICTORIA,        // Victoria-specific public holidays
    AUSTRALIA_EVENT, // National observances that are not public holidays
    MELBOURNE_EVENT, // Notable Melbourne events that are not public holidays
    HINDU_FESTIVAL   // Major Hindu festivals; dates can vary by location/tradition
}

data class CalendarEvent(
    val name: String,
    val date: LocalDate,
    val type: HolidayType,
    val description: String = ""
)

/**
 * Computes Victorian public holidays plus major Australian observances.
 */
object AustralianHolidays {

    fun getHolidaysForYear(year: Int): List<CalendarEvent> {
        val events = mutableListOf<CalendarEvent>()

        addNewYearsDay(events, year)
        addAustraliaDay(events, year)
        addEasterPublicHolidays(events, year)
        addFixedEvent(
            events = events,
            name = "ANZAC Day",
            date = LocalDate.of(year, Month.APRIL, 25),
            type = HolidayType.NATIONAL,
            description = "National public holiday"
        )
        addVictorianPublicHolidays(events, year)
        addChristmasAndBoxingDay(events, year)
        addAustralianObservances(events, year)
        addMelbourneEvents(events, year)
        addMajorHinduFestivals(events, year)

        return events
            .distinctBy { "${it.name}|${it.date}|${it.type}" }
            .sortedWith(compareBy<CalendarEvent> { it.date }.thenBy { it.type.ordinal }.thenBy { it.name })
    }

    fun getHolidaysForMonth(year: Int, month: Int): List<CalendarEvent> {
        return getHolidaysForYear(year).filter {
            it.date.year == year && it.date.monthValue == month
        }
    }

    fun getUpcomingEvents(
        fromDate: LocalDate = LocalDate.now(),
        monthsAhead: Long = 18,
        limit: Int = 24
    ): List<CalendarEvent> {
        val endDate = fromDate.plusMonths(monthsAhead)
        return (fromDate.year..endDate.year)
            .flatMap { getHolidaysForYear(it) }
            .filter { !it.date.isBefore(fromDate) && !it.date.isAfter(endDate) }
            .distinctBy { "${it.name}|${it.date}|${it.type}" }
            .sortedBy { it.date }
            .take(limit)
    }

    /**
     * Get public holidays that are exactly 3 days away for reminder scheduling.
     */
    fun getHolidaysIn3Days(fromDate: LocalDate): List<CalendarEvent> {
        val targetDate = fromDate.plusDays(3)
        return getHolidaysForYear(targetDate.year).filter {
            it.date == targetDate && (it.type == HolidayType.NATIONAL || it.type == HolidayType.VICTORIA)
        }
    }

    private fun addNewYearsDay(events: MutableList<CalendarEvent>, year: Int) {
        addFixedPublicHolidayWithObservedDay(
            events = events,
            name = "New Year's Day",
            date = LocalDate.of(year, Month.JANUARY, 1),
            type = HolidayType.NATIONAL,
            description = "National public holiday"
        )
    }

    private fun addAustraliaDay(events: MutableList<CalendarEvent>, year: Int) {
        val date = LocalDate.of(year, Month.JANUARY, 26)
        if (date.isWeekend()) {
            addFixedEvent(
                events = events,
                name = "Australia Day",
                date = date,
                type = HolidayType.AUSTRALIA_EVENT,
                description = "National day; public holiday observed on the following Monday"
            )
            addFixedEvent(
                events = events,
                name = "Australia Day public holiday",
                date = nextWeekdayAfter(date),
                type = HolidayType.NATIONAL,
                description = "Observed national public holiday"
            )
        } else {
            addFixedEvent(
                events = events,
                name = "Australia Day",
                date = date,
                type = HolidayType.NATIONAL,
                description = "National public holiday"
            )
        }
    }

    private fun addEasterPublicHolidays(events: MutableList<CalendarEvent>, year: Int) {
        val easterSunday = computeEasterSunday(year)
        addFixedEvent(events, "Good Friday", easterSunday.minusDays(2), HolidayType.NATIONAL, "National public holiday")
        addFixedEvent(events, "Saturday before Easter Sunday", easterSunday.minusDays(1), HolidayType.NATIONAL, "National public holiday")
        addFixedEvent(events, "Easter Sunday", easterSunday, HolidayType.NATIONAL, "National public holiday")
        addFixedEvent(events, "Easter Monday", easterSunday.plusDays(1), HolidayType.NATIONAL, "National public holiday")
    }

    private fun addVictorianPublicHolidays(events: MutableList<CalendarEvent>, year: Int) {
        addFixedEvent(
            events = events,
            name = "Labour Day",
            date = LocalDate.of(year, Month.MARCH, 1)
                .with(TemporalAdjusters.dayOfWeekInMonth(2, DayOfWeek.MONDAY)),
            type = HolidayType.VICTORIA,
            description = "Victoria public holiday"
        )

        addFixedEvent(
            events = events,
            name = "King's Birthday",
            date = LocalDate.of(year, Month.JUNE, 1)
                .with(TemporalAdjusters.dayOfWeekInMonth(2, DayOfWeek.MONDAY)),
            type = HolidayType.VICTORIA,
            description = "Victoria public holiday"
        )

        addFixedEvent(
            events = events,
            name = "Friday before the AFL Grand Final",
            date = LocalDate.of(year, Month.SEPTEMBER, 1)
                .with(TemporalAdjusters.lastInMonth(DayOfWeek.FRIDAY)),
            type = HolidayType.VICTORIA,
            description = "Victoria public holiday; exact date is subject to the AFL schedule"
        )

        addFixedEvent(
            events = events,
            name = "Melbourne Cup",
            date = LocalDate.of(year, Month.NOVEMBER, 1)
                .with(TemporalAdjusters.dayOfWeekInMonth(1, DayOfWeek.TUESDAY)),
            type = HolidayType.VICTORIA,
            description = "Victoria public holiday in most areas"
        )
    }

    private fun addChristmasAndBoxingDay(events: MutableList<CalendarEvent>, year: Int) {
        val additionalDates = mutableSetOf<LocalDate>()
        val christmas = LocalDate.of(year, Month.DECEMBER, 25)
        val boxingDay = LocalDate.of(year, Month.DECEMBER, 26)

        addFixedEvent(events, "Christmas Day", christmas, HolidayType.NATIONAL, "National public holiday")
        addFixedEvent(events, "Boxing Day", boxingDay, HolidayType.NATIONAL, "National public holiday")

        if (christmas.isWeekend()) {
            val observed = nextAvailableWeekdayAfter(christmas, additionalDates)
            additionalDates.add(observed)
            addFixedEvent(
                events = events,
                name = "Additional public holiday for Christmas Day",
                date = observed,
                type = HolidayType.NATIONAL,
                description = "Observed public holiday"
            )
        }

        if (boxingDay.isWeekend()) {
            val observed = nextAvailableWeekdayAfter(boxingDay, additionalDates)
            additionalDates.add(observed)
            addFixedEvent(
                events = events,
                name = "Additional public holiday for Boxing Day",
                date = observed,
                type = HolidayType.NATIONAL,
                description = "Observed public holiday"
            )
        }
    }

    private fun addAustralianObservances(events: MutableList<CalendarEvent>, year: Int) {
        addFixedEvent(
            events,
            "Anniversary of the National Apology",
            LocalDate.of(year, Month.FEBRUARY, 13),
            HolidayType.AUSTRALIA_EVENT,
            "National observance"
        )
        addFixedEvent(
            events,
            "Harmony Day",
            LocalDate.of(year, Month.MARCH, 21),
            HolidayType.AUSTRALIA_EVENT,
            "Celebrates Australia's cultural diversity"
        )
        addFixedEvent(
            events,
            "National Sorry Day",
            LocalDate.of(year, Month.MAY, 26),
            HolidayType.AUSTRALIA_EVENT,
            "Remembers the Stolen Generations"
        )
        addFixedEvent(
            events,
            "National Reconciliation Week starts",
            LocalDate.of(year, Month.MAY, 27),
            HolidayType.AUSTRALIA_EVENT,
            "27 May to 3 June"
        )
        addFixedEvent(
            events,
            "Mabo Day",
            LocalDate.of(year, Month.JUNE, 3),
            HolidayType.AUSTRALIA_EVENT,
            "Anniversary of the Mabo decision"
        )
        addFixedEvent(
            events,
            "NAIDOC Week starts",
            LocalDate.of(year, Month.JULY, 1)
                .with(TemporalAdjusters.firstInMonth(DayOfWeek.SUNDAY)),
            HolidayType.AUSTRALIA_EVENT,
            "National celebration of Aboriginal and Torres Strait Islander peoples"
        )
        addFixedEvent(
            events,
            "Australian National Flag Day",
            LocalDate.of(year, Month.SEPTEMBER, 3),
            HolidayType.AUSTRALIA_EVENT,
            "National observance"
        )
        addFixedEvent(
            events,
            "Remembrance Day",
            LocalDate.of(year, Month.NOVEMBER, 11),
            HolidayType.AUSTRALIA_EVENT,
            "National day of commemoration"
        )
        addFixedEvent(
            events,
            "New Year's Eve",
            LocalDate.of(year, Month.DECEMBER, 31),
            HolidayType.AUSTRALIA_EVENT,
            "Australia-wide New Year's Eve"
        )
    }

    private fun addMelbourneEvents(events: MutableList<CalendarEvent>, year: Int) {
        val labourDay = LocalDate.of(year, Month.MARCH, 1)
            .with(TemporalAdjusters.dayOfWeekInMonth(2, DayOfWeek.MONDAY))

        addFixedEvent(
            events = events,
            name = "Moomba Festival",
            date = labourDay.minusDays(3),
            type = HolidayType.MELBOURNE_EVENT,
            description = "Melbourne's Labour Day weekend community festival"
        )
        addFixedEvent(
            events = events,
            name = "Melbourne Cup Day",
            date = LocalDate.of(year, Month.NOVEMBER, 1)
                .with(TemporalAdjusters.dayOfWeekInMonth(1, DayOfWeek.TUESDAY)),
            type = HolidayType.MELBOURNE_EVENT,
            description = "Major Melbourne racing event"
        )
    }

    private data class HinduFestivalSpec(
        val name: String,
        val date: LocalDate,
        val description: String
    )

    private val hinduFestivalDatesByYear = mapOf(
        2026 to listOf(
            HinduFestivalSpec("Pongal / Makar Sankranti", LocalDate.of(2026, Month.JANUARY, 14), "Major harvest and solar festival"),
            HinduFestivalSpec("Maha Shivaratri", LocalDate.of(2026, Month.FEBRUARY, 15), "Major festival dedicated to Lord Shiva"),
            HinduFestivalSpec("Holi", LocalDate.of(2026, Month.MARCH, 3), "Festival of colours"),
            HinduFestivalSpec("Rama Navami", LocalDate.of(2026, Month.MARCH, 26), "Birth anniversary of Lord Rama"),
            HinduFestivalSpec("Raksha Bandhan", LocalDate.of(2026, Month.AUGUST, 27), "Celebrates the bond between siblings"),
            HinduFestivalSpec("Krishna Janmashtami", LocalDate.of(2026, Month.SEPTEMBER, 4), "Birth anniversary of Lord Krishna"),
            HinduFestivalSpec("Ganesh Chaturthi", LocalDate.of(2026, Month.SEPTEMBER, 15), "Festival dedicated to Lord Ganesha"),
            HinduFestivalSpec("Navaratri starts", LocalDate.of(2026, Month.OCTOBER, 11), "Nine-night festival honouring the Goddess"),
            HinduFestivalSpec("Dussehra", LocalDate.of(2026, Month.OCTOBER, 20), "Vijayadashami; celebrates the victory of dharma"),
            HinduFestivalSpec("Diwali", LocalDate.of(2026, Month.NOVEMBER, 8), "Festival of lights")
        ),
        2027 to listOf(
            HinduFestivalSpec("Pongal / Makar Sankranti", LocalDate.of(2027, Month.JANUARY, 15), "Major harvest and solar festival"),
            HinduFestivalSpec("Maha Shivaratri", LocalDate.of(2027, Month.MARCH, 6), "Major festival dedicated to Lord Shiva"),
            HinduFestivalSpec("Holi", LocalDate.of(2027, Month.MARCH, 22), "Festival of colours"),
            HinduFestivalSpec("Rama Navami", LocalDate.of(2027, Month.APRIL, 15), "Birth anniversary of Lord Rama"),
            HinduFestivalSpec("Raksha Bandhan", LocalDate.of(2027, Month.AUGUST, 16), "Celebrates the bond between siblings"),
            HinduFestivalSpec("Krishna Janmashtami", LocalDate.of(2027, Month.AUGUST, 26), "Birth anniversary of Lord Krishna"),
            HinduFestivalSpec("Ganesh Chaturthi", LocalDate.of(2027, Month.SEPTEMBER, 4), "Festival dedicated to Lord Ganesha"),
            HinduFestivalSpec("Navaratri starts", LocalDate.of(2027, Month.OCTOBER, 1), "Nine-night festival honouring the Goddess"),
            HinduFestivalSpec("Dussehra", LocalDate.of(2027, Month.OCTOBER, 10), "Vijayadashami; celebrates the victory of dharma"),
            HinduFestivalSpec("Diwali", LocalDate.of(2027, Month.OCTOBER, 29), "Festival of lights")
        )
    )

    private fun addMajorHinduFestivals(events: MutableList<CalendarEvent>, year: Int) {
        hinduFestivalDatesByYear[year]?.forEach { festival ->
            addFixedEvent(
                events = events,
                name = festival.name,
                date = festival.date,
                type = HolidayType.HINDU_FESTIVAL,
                description = festival.description
            )
        }
    }

    private fun addFixedPublicHolidayWithObservedDay(
        events: MutableList<CalendarEvent>,
        name: String,
        date: LocalDate,
        type: HolidayType,
        description: String
    ) {
        addFixedEvent(events, name, date, type, description)
        if (date.isWeekend()) {
            addFixedEvent(
                events = events,
                name = "$name public holiday",
                date = nextWeekdayAfter(date),
                type = type,
                description = "Observed public holiday"
            )
        }
    }

    private fun addFixedEvent(
        events: MutableList<CalendarEvent>,
        name: String,
        date: LocalDate,
        type: HolidayType,
        description: String
    ) {
        events.add(CalendarEvent(name, date, type, description))
    }

    private fun nextWeekdayAfter(date: LocalDate): LocalDate {
        var candidate = date.plusDays(1)
        while (candidate.isWeekend()) {
            candidate = candidate.plusDays(1)
        }
        return candidate
    }

    private fun nextAvailableWeekdayAfter(
        date: LocalDate,
        blockedDates: Set<LocalDate>
    ): LocalDate {
        var candidate = date.plusDays(1)
        while (candidate.isWeekend() || candidate in blockedDates) {
            candidate = candidate.plusDays(1)
        }
        return candidate
    }

    private fun LocalDate.isWeekend(): Boolean =
        dayOfWeek == DayOfWeek.SATURDAY || dayOfWeek == DayOfWeek.SUNDAY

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
}


