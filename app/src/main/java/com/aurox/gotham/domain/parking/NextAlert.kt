package com.aurox.gotham.domain.parking

import com.aurox.gotham.domain.model.ParkedSpot
import com.aurox.gotham.domain.model.PostedWindow
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime

data class DueAlert(val spot: ParkedSpot, val window: PostedWindow, val soon: Boolean)

/** The next time any alert is due, and every spot it is due for. */
data class NextAlert(val at: LocalDateTime, val due: List<DueAlert>) {
    companion object {
        private val EVENING: LocalTime = LocalTime.of(20, 0)
        private const val LEAD_MINUTES = 15L

        fun find(spots: List<ParkedSpot>, after: LocalDateTime, suspended: Set<LocalDate>): NextAlert? =
            spots.flatMap { spot ->
                PostedWindows.upcoming(spot.blockFace.rules, after, suspended).flatMap { window ->
                    sequenceOf(
                        window.start.toLocalDate().minusDays(1).atTime(EVENING) to DueAlert(spot, window, false),
                        window.start.minusMinutes(LEAD_MINUTES) to DueAlert(spot, window, true)
                    )
                }.filter { (at, _) -> at > after }
            }
                .groupBy({ it.first }, { it.second })
                .minByOrNull { it.key }
                ?.let { (at, due) -> NextAlert(at, due) }
    }
}
