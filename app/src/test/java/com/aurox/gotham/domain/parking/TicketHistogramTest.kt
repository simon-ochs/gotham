package com.aurox.gotham.domain.parking

import com.aurox.gotham.domain.model.AlternateSideRule
import java.time.DayOfWeek.MONDAY
import java.time.LocalDate
import java.time.LocalTime
import org.junit.Assert.assertEquals
import org.junit.Test

class TicketHistogramTest {
    private fun time(hour: Int, minute: Int = 0) = LocalTime.of(hour, minute)

    @Test
    fun `counts only tickets inside the window`() {
        val rule = AlternateSideRule(setOf(MONDAY), time(8, 30), time(9))
        val monday = LocalDate.of(2026, 12, 7)
        val day = TicketHistogram.build(
            rule,
            listOf(monday to time(8, 30), monday to time(8, 59), monday to time(9, 5))
        ).single()
        assertEquals(2, day.tickets)
        assertEquals(1, day.bins.first())
        assertEquals(1, day.bins.last())
    }
}
