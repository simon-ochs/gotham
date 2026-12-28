package com.aurox.gotham.domain.parking

import com.aurox.gotham.domain.model.CleaningRule
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.DayOfWeek.FRIDAY
import java.time.DayOfWeek.MONDAY
import java.time.DayOfWeek.SUNDAY
import java.time.DayOfWeek.THURSDAY
import java.time.DayOfWeek.TUESDAY
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime

class ParkingLogicTest {
    private fun sign(text: String) = SignParser.parse("NO PARKING (SANITATION BROOM SYMBOL) $text")
    private fun time(hour: Int, minute: Int = 0) = LocalTime.of(hour, minute)

    @Test
    fun `parses common sign formats`() {
        assertEquals(
            CleaningRule(setOf(MONDAY, THURSDAY), time(8, 30), time(9)),
            sign("MONDAY THURSDAY 8:30AM-9AM <-> (SUPERSEDES SP-413C)")
        )
        assertEquals(CleaningRule(setOf(TUESDAY), time(11, 30), time(13)), sign("TUESDAY 11:30AM-1PM <->"))
        assertEquals(
            CleaningRule(setOf(TUESDAY, FRIDAY), time(0), time(3)),
            sign("MOON & STARS (SYMBOLS) TUESDAY FRIDAY MIDNIGHT-3AM -->")
        )
        assertEquals(
            CleaningRule(setOf(TUESDAY, FRIDAY), time(9, 30), time(11)),
            sign("9:30-11AM TUES & FRI <-----> (SUPERSEDED BY SP-63C)")
        )
        assertEquals(CleaningRule(setOf(MONDAY, THURSDAY), time(11), time(12, 30)), sign("11AM TO 12:30PM MON & THURS"))
        assertEquals(5, sign("MONDAY-FRIDAY 7:30AM-8AM <->")?.days?.size)
        assertEquals(
            DayOfWeekSets.exceptSunday,
            sign("7:30AM-8AM EXCEPT SUNDAY <->")?.days
        )
    }

    @Test
    fun `does not guess when a sign has no time`() {
        assertNull(sign("<-> (SUPERSEDES SP-864C)"))
    }

    @Test
    fun `next cleaning skips suspended days`() {
        val rules = listOf(CleaningRule(setOf(MONDAY, FRIDAY), time(8, 30), time(9)))
        val now = LocalDateTime.of(2026, 12, 25, 7, 0)
        val suspended = setOf(LocalDate.of(2026, 12, 25))
        val next = NextCleaning.find(rules, now, suspended)!!
        assertEquals(LocalDateTime.of(2026, 12, 28, 8, 30), next.start)
        assertEquals(listOf(LocalDate.of(2026, 12, 25)), NextCleaning.skipped(rules, now, next, suspended))
    }

    @Test
    fun `reads suspended dates from the calendar`() {
        val ics = "BEGIN:VEVENT\r\nDTEND;VALUE=DATE:20261226\r\nDTSTART;VALUE=DATE:20261225\r\n" +
            "SUMMARY;LANGUAGE=en-us:Alternate Side Parking Suspended\r\nEND:VEVENT"
        assertEquals(setOf(LocalDate.of(2026, 12, 25)), SuspensionCalendar.parse(ics))
    }

    @Test
    fun `converts coordinates to the sign grid`() {
        val (x, y) = StatePlane.fromLatLon(40.0 + 10.0 / 60, -74.0)
        assertEquals(984250.0, x, 1.0)
        assertEquals(0.0, y, 1.0)
    }

    @Test
    fun `covers the ways tickets spell an address`() {
        val variants = TicketQuery.streetVariants("1 AVENUE")
        assertTrue(variants.containsAll(listOf("1ST AVE", "1 AVE", "FIRST AVENUE")))
        assertTrue("100" in TicketQuery.nearbyHouseNumbers("110"))
        assertTrue("34-08" in TicketQuery.nearbyHouseNumbers("34-10"))
    }

    @Test
    fun `counts only tickets inside the window`() {
        val rule = CleaningRule(setOf(MONDAY), time(8, 30), time(9))
        val monday = LocalDate.of(2026, 12, 7)
        val day = TicketHistogram.build(
            rule,
            listOf(monday to time(8, 30), monday to time(8, 59), monday to time(9, 5))
        ).single()
        assertEquals(2, day.tickets)
        assertEquals(1, day.bins.first())
        assertEquals(1, day.bins.last())
    }

    private object DayOfWeekSets {
        val exceptSunday = java.time.DayOfWeek.entries.toSet() - SUNDAY
    }
}
