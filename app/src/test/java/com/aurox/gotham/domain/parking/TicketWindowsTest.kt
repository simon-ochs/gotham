package com.aurox.gotham.domain.parking

import com.aurox.gotham.domain.model.AlternateSideRule
import com.aurox.gotham.domain.model.DayHistory
import com.aurox.gotham.domain.model.RiskLevel
import com.aurox.gotham.domain.model.TicketWindow
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.DayOfWeek.MONDAY
import java.time.DayOfWeek.TUESDAY
import java.time.LocalDate
import java.time.LocalTime

class TicketWindowsTest {
    private val rule = AlternateSideRule(setOf(MONDAY), LocalTime.of(8, 30), LocalTime.of(9, 0))
    private val monday = LocalDate.of(2026, 12, 7)

    @Test
    fun `parses ticket times`() {
        assertEquals(LocalTime.of(8, 36), TicketWindows.parseTime("0836A"))
        assertEquals(LocalTime.of(0, 5), TicketWindows.parseTime("1205A"))
        assertEquals(LocalTime.of(12, 5), TicketWindows.parseTime("1205P"))
        assertNull(TicketWindows.parseTime("1360A"))
        assertNull(TicketWindows.parseTime(null))
    }

    @Test
    fun `counts only tickets inside the posted window`() {
        val tickets = listOf(
            monday.atTime(8, 29), monday.atTime(8, 30), monday.atTime(8, 59), monday.atTime(9, 0),
            monday.plusDays(1).atTime(8, 40)
        )
        assertEquals(listOf(listOf(0, 29)), TicketWindows.history(listOf(rule), tickets).single().days)
    }

    @Test
    fun `takes percentiles of each day's first and last ticket, rounding outward`() {
        // Firsts are 0..10 and lasts 10..20, so 5% falls at 0.5 and 19.5, and 20% at exactly 2 and 18.
        val history = DayHistory(rule, MONDAY, (0..10).map { listOf(it, it + 10) })
        assertEquals(TicketWindow(LocalTime.of(8, 30), LocalTime.of(8, 50)), TicketWindows.find(history, RiskLevel.FIVE))
        assertEquals(TicketWindow(LocalTime.of(8, 31), LocalTime.of(8, 49)), TicketWindows.find(history, RiskLevel.TEN))
        assertEquals(TicketWindow(LocalTime.of(8, 32), LocalTime.of(8, 48)), TicketWindows.find(history, RiskLevel.TWENTY))
    }

    @Test
    fun `needs ten ticketed days`() {
        fun find(days: Int) = TicketWindows.find(DayHistory(rule, MONDAY, List(days) { listOf(6) }), RiskLevel.FIVE)
        assertNull(find(9))
        assertEquals(TicketWindow(LocalTime.of(8, 36), LocalTime.of(8, 36)), find(10))
    }

    @Test
    fun `tickets after midnight count toward the day the window started`() {
        val overnight = AlternateSideRule(setOf(MONDAY), LocalTime.of(23, 30), LocalTime.of(1, 0))
        val tickets = listOf(
            monday.atTime(23, 40), monday.plusDays(1).atTime(0, 20),
            monday.atTime(0, 20), monday.plusDays(1).atTime(23, 40)
        )
        val history = TicketWindows.history(listOf(overnight), tickets).single()
        assertEquals(listOf(listOf(10, 50)), history.days)
        val window = TicketWindows.find(history.copy(days = List(10) { listOf(10, 50) }), RiskLevel.FIVE)
        assertEquals(TicketWindow(LocalTime.of(23, 40), LocalTime.of(0, 20)), window)
    }

    @Test
    fun `lists posted days in week order across rules`() {
        val tuesday = rule.copy(days = setOf(TUESDAY))
        val afternoon = rule.copy(start = LocalTime.of(13, 0), end = LocalTime.of(14, 0))
        assertEquals(
            listOf(MONDAY to rule, MONDAY to afternoon, TUESDAY to tuesday),
            TicketWindows.history(listOf(tuesday, afternoon, rule), emptyList()).map { it.day to it.rule }
        )
    }
}
