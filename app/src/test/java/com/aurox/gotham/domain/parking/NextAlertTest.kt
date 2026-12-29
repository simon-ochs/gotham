package com.aurox.gotham.domain.parking

import com.aurox.gotham.domain.model.AlternateSideRule
import com.aurox.gotham.testutil.createSpot
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.DayOfWeek.MONDAY
import java.time.DayOfWeek.TUESDAY
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime

class NextAlertTest {
    private val monday = AlternateSideRule(setOf(MONDAY), LocalTime.of(8, 30), LocalTime.of(9, 0))
    private val sunday = LocalDateTime.of(2026, 12, 6, 12, 0)

    @Test
    fun `covers every vehicle due at the same time`() {
        val next = NextAlert.find(listOf(createSpot(1, monday), createSpot(2, monday)), sunday, emptySet())!!
        assertEquals(sunday.withHour(20), next.at)
        assertEquals(listOf(1L, 2L), next.due.map { it.spot.vehicleId })
    }

    @Test
    fun `an evening alert can come before tonight's window`() {
        val tonight = AlternateSideRule(setOf(MONDAY), LocalTime.of(23, 0), LocalTime.of(23, 30))
        val tomorrow = AlternateSideRule(setOf(TUESDAY), LocalTime.of(8, 30), LocalTime.of(9, 0))
        val next = NextAlert.find(listOf(createSpot(1, tonight, tomorrow)), sunday.plusDays(1), emptySet())!!
        assertEquals(sunday.plusDays(1).withHour(20), next.at)
        assertEquals(TUESDAY, next.due.single().window.start.dayOfWeek)
    }

    @Test
    fun `skips suspended days`() {
        val next = NextAlert.find(listOf(createSpot(1, monday)), sunday, setOf(LocalDate.of(2026, 12, 7)))!!
        assertEquals(LocalDateTime.of(2026, 12, 13, 20, 0), next.at)
    }

    @Test
    fun `nothing is due without spots`() = assertNull(NextAlert.find(emptyList(), sunday, emptySet()))
}
