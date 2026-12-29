package com.aurox.gotham.domain.parking

import com.aurox.gotham.domain.model.AlternateSideRule
import java.time.DayOfWeek
import java.time.DayOfWeek.FRIDAY
import java.time.DayOfWeek.MONDAY
import java.time.DayOfWeek.SUNDAY
import java.time.DayOfWeek.THURSDAY
import java.time.DayOfWeek.TUESDAY
import java.time.LocalTime
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class SignParserTest {
    private fun sign(text: String) = SignParser.parse("NO PARKING (SANITATION BROOM SYMBOL) $text")
    private fun time(hour: Int, minute: Int = 0) = LocalTime.of(hour, minute)

    @Test
    fun `parses common sign formats`() {
        assertEquals(
            AlternateSideRule(setOf(MONDAY, THURSDAY), time(8, 30), time(9)),
            sign("MONDAY THURSDAY 8:30AM-9AM <-> (SUPERSEDES SP-413C)")
        )
        assertEquals(AlternateSideRule(setOf(TUESDAY), time(11, 30), time(13)), sign("TUESDAY 11:30AM-1PM <->"))
        assertEquals(
            AlternateSideRule(setOf(TUESDAY, FRIDAY), time(0), time(3)),
            sign("MOON & STARS (SYMBOLS) TUESDAY FRIDAY MIDNIGHT-3AM -->")
        )
        assertEquals(
            AlternateSideRule(setOf(TUESDAY, FRIDAY), time(9, 30), time(11)),
            sign("9:30-11AM TUES & FRI <-----> (SUPERSEDED BY SP-63C)")
        )
        assertEquals(AlternateSideRule(setOf(MONDAY, THURSDAY), time(11), time(12, 30)), sign("11AM TO 12:30PM MON & THURS"))
        assertEquals(5, sign("MONDAY-FRIDAY 7:30AM-8AM <->")?.days?.size)
        assertEquals(
            DayOfWeek.entries.toSet() - SUNDAY,
            sign("7:30AM-8AM EXCEPT SUNDAY <->")?.days
        )
    }

    @Test
    fun `does not guess when a sign has no time`() {
        assertNull(sign("<-> (SUPERSEDES SP-864C)"))
    }
}
