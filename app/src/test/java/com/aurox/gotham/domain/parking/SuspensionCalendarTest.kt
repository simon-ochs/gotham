package com.aurox.gotham.domain.parking

import com.aurox.gotham.domain.model.Suspension
import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.LocalDate

class SuspensionCalendarTest {
    private fun event(description: String, start: String, end: String) =
        "BEGIN:VEVENT\r\nDESCRIPTION:$description\r\nDTEND;VALUE=DATE:$end\r\nDTSTART;VALUE=DATE:$start\r\n" +
            "SUMMARY;LANGUAGE=en-us:Alternate Side Parking Suspended\r\nEND:VEVENT\r\n"

    @Test
    fun `reads dates and reasons across wrapped lines`() {
        val ics = event("Alternate Side Parking suspended for Christmas Day. Parking met\r\n\ters will", "20261225", "20261226") +
            event("Alternate Side Parking suspended for Martin Luther King\r\n\t Jr.\u2019s Birthday. Parking meters", "20270118", "20270119") +
            event("Alternate Side Parking suspended for Easter.", "20270328", "20270329")
        assertEquals(
            listOf(
                Suspension(LocalDate.of(2026, 12, 25), "Christmas Day"),
                Suspension(LocalDate.of(2027, 1, 18), "Martin Luther King Jr.\u2019s Birthday"),
                Suspension(LocalDate.of(2027, 3, 28), "Easter")
            ),
            SuspensionCalendar.parse(ics)
        )
    }

    @Test
    fun `covers every day of an event and joins reasons on the same date`() {
        val ics = event("Suspended for Passover. Parking meters", "20260402", "20260404") +
            event("Suspended for Holy Thursday. Parking meters", "20260402", "20260403")
        assertEquals(
            listOf(
                Suspension(LocalDate.of(2026, 4, 2), "Passover and Holy Thursday"),
                Suspension(LocalDate.of(2026, 4, 3), "Passover")
            ),
            SuspensionCalendar.parse(ics)
        )
    }

    @Test
    fun `keeps a suspension without a readable reason`() = assertEquals(
        listOf(Suspension(LocalDate.of(2026, 12, 25), null)),
        SuspensionCalendar.parse(event("", "20261225", "20261226"))
    )
}
