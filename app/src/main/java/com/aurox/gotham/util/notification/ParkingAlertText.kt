package com.aurox.gotham.util.notification

import com.aurox.gotham.domain.model.ParkedSpot
import com.aurox.gotham.domain.model.RiskLevel
import com.aurox.gotham.domain.parking.DueAlert
import com.aurox.gotham.domain.parking.TicketWindows
import com.aurox.gotham.presentation.spot.SpotFormat
import java.time.LocalDate

object ParkingAlertText {
    fun title(alert: DueAlert, today: LocalDate): String {
        val date = alert.window.start.toLocalDate()
        val day = when (date) {
            today -> null
            today.plusDays(1) -> "tomorrow"
            else -> date.format(SpotFormat.DATE)
        }
        if (alert.suspension != null) return "Alternate side is suspended ${day ?: "today"}"
        return "Parking restrictions begin ${day?.let { "$it " }.orEmpty()}at " +
            SpotFormat.time(alert.window.start.toLocalTime())
    }

    /** Falls back to the posted hours when there is too little ticket history. */
    fun body(alert: DueAlert, risk: RiskLevel): String {
        val place = place(alert.spot)
        alert.suspension?.let { suspension ->
            return listOfNotNull(suspension.reason, place, "Other parking rules may still apply").joinToString(". ") + "."
        }
        val rule = alert.window.rule
        val history = TicketWindows.history(listOf(rule), alert.spot.ticketTimes)
            .first { it.day == alert.window.start.dayOfWeek }
        val times = TicketWindows.find(history, risk)
            ?.let { "Tickets are typically issued between ${SpotFormat.hours(it.start, it.end, " and ")}" }
            ?: "Posted ${SpotFormat.hours(rule.start, rule.end)}"
        return "$place. $times."
    }

    fun hoursChanged(spot: ParkedSpot): String =
        "${place(spot)}. Now ${spot.blockFace.rules.joinToString("; ", transform = SpotFormat::describe)}."

    private fun place(spot: ParkedSpot) =
        "${SpotFormat.street(spot.blockFace.street)}, ${SpotFormat.side(spot.blockFace.side).lowercase()}"
}
