package com.aurox.gotham.presentation.spot

import com.aurox.gotham.domain.model.AlternateSideRule
import com.aurox.gotham.domain.model.SpotStatus
import com.aurox.gotham.domain.parking.PostedWindows
import com.aurox.gotham.testutil.createSpot
import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.DayOfWeek.MONDAY
import java.time.LocalDateTime
import java.time.LocalTime

class SpotFormatTest {
    private val rule = AlternateSideRule(setOf(MONDAY), LocalTime.of(8, 30), LocalTime.of(9, 0))

    private fun answer(day: Int, hour: Int, minute: Int = 0): String {
        val now = LocalDateTime.of(2026, 12, day, hour, minute)
        return SpotFormat.answer(
            SpotStatus(createSpot(1, rule), PostedWindows.find(listOf(rule), now, emptySet()), emptyList(), now)
        )
    }

    @Test
    fun `answers whether alternate side is coming`() {
        assertEquals("Now, until 9:00 AM", answer(7, 8, 30))
        assertEquals("Today, 8:30 – 9:00 AM", answer(7, 7))
        assertEquals("Tomorrow, 8:30 – 9:00 AM", answer(6, 7))
        assertEquals("Not until Mon, Dec 14, 8:30 AM", answer(7, 9))
    }

    @Test
    fun `reads street names from signs`() = assertEquals("East 11 Street", SpotFormat.street("EAST 11 STREET"))
}
