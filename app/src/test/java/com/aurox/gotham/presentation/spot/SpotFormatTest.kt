package com.aurox.gotham.presentation.spot

import com.aurox.gotham.domain.model.AlternateSideRule
import com.aurox.gotham.domain.model.DayHistory
import com.aurox.gotham.domain.model.ParkedSpot
import com.aurox.gotham.domain.model.ParkingAddress
import com.aurox.gotham.domain.model.RiskLevel
import com.aurox.gotham.domain.model.SpotStatus
import com.aurox.gotham.domain.parking.PostedWindows
import com.aurox.gotham.testutil.createSpot
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.DayOfWeek.MONDAY
import java.time.Instant
import java.time.LocalDateTime
import java.time.LocalTime

class SpotFormatTest {
    private val rule = AlternateSideRule(setOf(MONDAY), LocalTime.of(8, 30), LocalTime.of(9, 0))

    private fun status(day: Int, hour: Int, minute: Int = 0): SpotStatus {
        val now = LocalDateTime.of(2026, 12, day, hour, minute)
        return SpotStatus(createSpot(1, rule), PostedWindows.find(listOf(rule), now, emptySet()), emptyList(), now)
    }

    private fun answer(day: Int, hour: Int, minute: Int = 0) = SpotFormat.answer(status(day, hour, minute))

    @Test
    fun `answers whether alternate side is coming`() {
        assertEquals("Parking restrictions end at 9:00 AM", answer(7, 8, 30))
        assertEquals("Parking restrictions begin in 1 minute", answer(7, 8, 29))
        assertEquals("Parking restrictions begin in 59 minutes", answer(7, 7, 31))
        assertEquals("Parking restrictions begin in 1 hour", answer(7, 7))
        assertEquals("Parking restrictions begin tomorrow", answer(6, 23))
        assertEquals("Parking restrictions begin in 7 days", answer(7, 9))
    }

    @Test
    fun `gives the date restrictions begin until they do`() {
        assertEquals("Mon, Dec 14, 8:30 AM", SpotFormat.begins(status(7, 9)))
        assertNull(SpotFormat.begins(status(7, 8, 30)))
    }

    @Test
    fun `names cross streets the short way when both are numbered`() {
        assertEquals("Between 10th and 11th", SpotFormat.between("EAST 10 STREET", "EAST 11 STREET"))
        assertEquals("Between 1st Ave and Park Ave", SpotFormat.between("1 AVENUE", "PARK AVENUE"))
        assertEquals("Between E 59th St and 60th Rd", SpotFormat.between("EAST 59 STREET", "60 ROAD"))
    }

    @Test
    fun `says when tickets are typically issued`() {
        val spot = createSpot(1, rule)
        fun text(days: Int, spot: ParkedSpot, failed: Boolean = false) =
            SpotFormat.ticketTimes(spot, DayHistory(rule, MONDAY, List(days) { listOf(6, 19) }), RiskLevel.FIVE, failed)
        assertEquals("Tickets are typically issued between 8:36 and 8:49 AM", text(10, spot))
        assertEquals("Ticket history isn't available for this spot.", text(0, spot))
        val located = spot.copy(address = ParkingAddress("110", "1 AVENUE", "Manhattan"))
        assertEquals("Loading ticket history…", text(0, located))
        assertEquals("Couldn't load ticket history.", text(0, located, failed = true))
        assertEquals(
            "Too few tickets on record to say when they're typically issued.",
            text(9, located.copy(historyFetchedAt = Instant.EPOCH))
        )
    }

    @Test
    fun `shortens street names from signs`() {
        mapOf(
            "EAST 10 STREET" to "E 10th St",
            "1 AVENUE" to "1st Ave",
            "WEST 112 STREET" to "W 112th St",
            "PARK AVENUE SOUTH" to "Park Ave S",
            "WEST END AVENUE" to "West End Ave",
            "WEST STREET" to "West St",
            "EAST BROADWAY" to "East Broadway",
            "CENTRAL PARK WEST" to "Central Park West",
            "AVENUE A" to "Avenue A"
        ).forEach { (sign, short) -> assertEquals(short, SpotFormat.street(sign)) }
    }
}
