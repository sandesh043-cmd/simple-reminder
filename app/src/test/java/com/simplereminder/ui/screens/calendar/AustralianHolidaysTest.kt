package com.simplereminder.ui.screens.calendar

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class AustralianHolidaysTest {
    @Test
    fun year2026IncludesMajorHinduFestivals() {
        val festivals = AustralianHolidays.getHolidaysForYear(2026)
            .filter { it.type == HolidayType.HINDU_FESTIVAL }

        assertEquals(10, festivals.size)
        assertTrue(festivals.any { it.name == "Diwali" && it.date == LocalDate.of(2026, 11, 8) })
        assertTrue(festivals.any { it.name == "Ganesh Chaturthi" && it.date == LocalDate.of(2026, 9, 15) })
    }

    @Test
    fun year2027IncludesMajorHinduFestivals() {
        val festivals = AustralianHolidays.getHolidaysForYear(2027)
            .filter { it.type == HolidayType.HINDU_FESTIVAL }

        assertEquals(10, festivals.size)
        assertTrue(festivals.any { it.name == "Diwali" && it.date == LocalDate.of(2027, 10, 29) })
        assertTrue(festivals.any { it.name == "Holi" && it.date == LocalDate.of(2027, 3, 22) })
    }

    @Test
    fun holidayRemindersRemainPublicHolidayOnly() {
        val events = AustralianHolidays.getHolidaysIn3Days(LocalDate.of(2026, 11, 5))

        assertTrue(events.none { it.type == HolidayType.HINDU_FESTIVAL })
    }
}
