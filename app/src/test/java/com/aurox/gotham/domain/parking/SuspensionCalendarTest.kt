package com.aurox.gotham.domain.parking

import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Test

class SuspensionCalendarTest {
    @Test
    fun `reads suspended dates from the calendar`() {
        val ics = "BEGIN:VEVENT\r\nDTEND;VALUE=DATE:20261226\r\nDTSTART;VALUE=DATE:20261225\r\n" +
            "SUMMARY;LANGUAGE=en-us:Alternate Side Parking Suspended\r\nEND:VEVENT"
        assertEquals(setOf(LocalDate.of(2026, 12, 25)), SuspensionCalendar.parse(ics))
    }
}
