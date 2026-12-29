package com.aurox.gotham.domain.parking

import com.aurox.gotham.domain.model.AlertSettings
import com.aurox.gotham.domain.model.ParkedSpot
import com.aurox.gotham.domain.model.PostedWindow
import com.aurox.gotham.domain.model.Suspension
import java.time.LocalDate
import java.time.LocalDateTime

/** With a [suspension], tells the user the window is called off instead of warning about it. */
data class DueAlert(val spot: ParkedSpot, val window: PostedWindow, val suspension: Suspension?)

/** The next time any alert is due, and at most one alert per spot. */
data class NextAlert(val at: LocalDateTime, val due: List<DueAlert>) {
    companion object {
        /** The first alert after [after] for a window that hasn't started by [now]. */
        fun find(
            spots: List<ParkedSpot>,
            settings: AlertSettings,
            suspensions: Map<LocalDate, Suspension>,
            after: LocalDateTime,
            now: LocalDateTime = after
        ): NextAlert? =
            spots.flatMap { spot ->
                PostedWindows.upcoming(spot.blockFace.rules, now, emptySet())
                    .filter { it.start > now }
                    .flatMap { window ->
                        val suspension = suspensions[window.start.toLocalDate()]
                        val times = times(window, settings)
                        when {
                            suspension == null -> times
                            // Already announced when 311 was checked.
                            suspension.sameDay -> emptyList()
                            else -> times.take(1)
                        }.map { it to DueAlert(spot, window, suspension) }
                    }
                    .filter { (at, _) -> at > after }
            }
                .groupBy({ it.first }, { it.second })
                .minByOrNull { it.key }
                ?.let { (at, due) ->
                    NextAlert(at, due.sortedBy { it.window.start }.distinctBy { it.spot.vehicleId })
                }

        private fun times(window: PostedWindow, settings: AlertSettings): List<LocalDateTime> = listOfNotNull(
            window.start.toLocalDate().minusDays(1).atTime(settings.eveningTime).takeIf { settings.evening },
            window.start.minusMinutes(settings.leadMinutes.toLong()).takeIf { settings.soon }
        ).takeIf { settings.enabled }.orEmpty().sorted()
    }
}
