package com.aurox.gotham.domain.parking

import com.aurox.gotham.domain.model.AlertSettings
import com.aurox.gotham.domain.model.AlternateSideRule
import com.aurox.gotham.domain.model.ParkedSpot
import com.aurox.gotham.domain.model.Suspension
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
    private val mondayDate = LocalDate.of(2026, 12, 7)
    private val evening = sunday.withHour(20)
    private val soon = mondayDate.atTime(8, 0)

    private fun find(
        spot: ParkedSpot = createSpot(1, monday),
        settings: AlertSettings = AlertSettings(),
        suspension: Suspension? = null,
        after: LocalDateTime = sunday,
        now: LocalDateTime = after
    ) = NextAlert.find(listOf(spot), settings, listOfNotNull(suspension).associateBy { it.date }, after, now)

    @Test
    fun `covers every vehicle due at the same time`() {
        val spots = listOf(createSpot(1, monday), createSpot(2, monday))
        val next = NextAlert.find(spots, AlertSettings(), emptyMap(), sunday)!!
        assertEquals(evening, next.at)
        assertEquals(listOf(1L, 2L), next.due.map { it.spot.vehicleId })
    }

    @Test
    fun `alerts the evening before, then half an hour before`() {
        assertEquals(evening, find()!!.at)
        assertEquals(soon, find(after = evening)!!.at)
        assertEquals(evening.plusDays(7), find(after = soon)!!.at)
    }

    @Test
    fun `follows the alert settings`() {
        assertEquals(soon, find(settings = AlertSettings(evening = false))!!.at)
        assertEquals(evening.plusDays(7), find(settings = AlertSettings(soon = false), after = evening)!!.at)
        assertEquals(mondayDate.atTime(7, 30), find(settings = AlertSettings(evening = false, leadMinutes = 60))!!.at)
        assertEquals(sunday.withHour(18), find(settings = AlertSettings(eveningTime = LocalTime.of(18, 0)))!!.at)
        assertNull(find(settings = AlertSettings(evening = false, soon = false)))
        assertNull(find(settings = AlertSettings(enabled = false)))
    }

    @Test
    fun `an evening alert can come before tonight's window`() {
        val tonight = AlternateSideRule(setOf(MONDAY), LocalTime.of(23, 0), LocalTime.of(23, 30))
        val tomorrow = AlternateSideRule(setOf(TUESDAY), LocalTime.of(8, 30), LocalTime.of(9, 0))
        val next = find(createSpot(1, tonight, tomorrow), after = sunday.plusDays(1))!!
        assertEquals(evening.plusDays(1), next.at)
        assertEquals(TUESDAY, next.due.single().window.start.dayOfWeek)
    }

    @Test
    fun `a window just after midnight gets both alerts the day before`() {
        val midnight = createSpot(1, monday.copy(start = LocalTime.MIDNIGHT, end = LocalTime.of(3, 0)))
        assertEquals(evening, find(midnight)!!.at)
        assertEquals(sunday.withHour(23).withMinute(30), find(midnight, after = evening)!!.at)
    }

    @Test
    fun `a calendar suspension replaces the first alert and drops the second`() {
        val holiday = Suspension(mondayDate, "Snow")
        assertEquals(holiday, find(suspension = holiday)!!.takeIf { it.at == evening }!!.due.single().suspension)
        assertEquals(soon, find(suspension = holiday, settings = AlertSettings(evening = false))!!.at)
        val following = find(suspension = holiday, after = evening)!!
        assertEquals(evening.plusDays(7), following.at)
        assertNull(following.due.single().suspension)
    }

    @Test
    fun `a same-day suspension was already announced`() {
        val snow = Suspension(mondayDate, "Snow", sameDay = true)
        assertEquals(evening.plusDays(7), find(suspension = snow, after = evening)!!.at)
        assertEquals(soon.plusDays(7), find(suspension = snow, settings = AlertSettings(evening = false))!!.at)
    }

    @Test
    fun `a missed alert is still found until its window starts`() {
        fun missed(now: LocalDateTime) = find(after = evening.minusNanos(1), now = now)!!.at
        assertEquals(evening, missed(mondayDate.atTime(7, 0)))
        assertEquals(evening.plusDays(7), missed(mondayDate.atTime(8, 30)))
    }

    @Test
    fun `nothing is due without spots`() =
        assertNull(NextAlert.find(emptyList(), AlertSettings(), emptyMap(), sunday))
}
