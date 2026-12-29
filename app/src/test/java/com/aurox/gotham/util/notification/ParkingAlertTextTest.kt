package com.aurox.gotham.util.notification

import com.aurox.gotham.domain.model.AlternateSideRule
import com.aurox.gotham.domain.model.PostedWindow
import com.aurox.gotham.domain.model.RiskLevel
import com.aurox.gotham.domain.model.Suspension
import com.aurox.gotham.domain.parking.DueAlert
import com.aurox.gotham.testutil.createSpot
import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.DayOfWeek.MONDAY
import java.time.LocalDate
import java.time.LocalTime

class ParkingAlertTextTest {
    private val monday = LocalDate.of(2026, 12, 7)
    private val rule = AlternateSideRule(setOf(MONDAY), LocalTime.of(8, 30), LocalTime.of(9, 0))
    private val window = PostedWindow(monday.atTime(8, 30), monday.atTime(9, 0), rule)
    private val alert = DueAlert(createSpot(1, rule), window, null)

    @Test
    fun `titles say which day`() {
        assertEquals("Parking restrictions begin tomorrow at 8:30 AM", ParkingAlertText.title(alert, monday.minusDays(1)))
        assertEquals("Parking restrictions begin at 8:30 AM", ParkingAlertText.title(alert, monday))
        assertEquals("Parking restrictions begin Mon, Dec 7 at 8:30 AM", ParkingAlertText.title(alert, monday.minusDays(2)))
        val suspended = alert.copy(suspension = Suspension(monday, "Snow"))
        assertEquals("Alternate side is suspended today", ParkingAlertText.title(suspended, monday))
        assertEquals("1st Ave, east side. Posted 8:30 \u2013 9:00 AM.", ParkingAlertText.body(alert, RiskLevel.FIVE))
        assertEquals(
            "Snow. 1st Ave, east side. Other parking rules may still apply.",
            ParkingAlertText.body(suspended, RiskLevel.FIVE)
        )
    }

    @Test
    fun `gives the ticket window when there is enough history`() {
        val times = (0L..9L).flatMap { week ->
            listOf(8 to 36, 8 to 49).map { (hour, minute) -> monday.minusWeeks(week).atTime(hour, minute) }
        }
        assertEquals(
            "1st Ave, east side. Tickets are typically issued between 8:36 and 8:49 AM.",
            ParkingAlertText.body(alert.copy(spot = alert.spot.copy(ticketTimes = times)), RiskLevel.FIVE)
        )
    }

    @Test
    fun `lists changed hours`() = assertEquals(
        "1st Ave, east side. Now Mon 8:30 \u2013 9:00 AM.",
        ParkingAlertText.hoursChanged(createSpot(1, rule))
    )
}
