package com.aurox.gotham.domain.parking

import com.aurox.gotham.domain.model.AlertSettings
import com.aurox.gotham.domain.model.ParkedSpot
import com.aurox.gotham.domain.model.Suspension
import java.time.LocalDate
import java.time.LocalDateTime

object SuspensionCheck {
    private const val HEAD_START_MINUTES = 15L

    /** When to next ask 311, shortly before the last alert. It only knows about the current day. */
    fun next(
        spots: List<ParkedSpot>,
        settings: AlertSettings,
        suspensions: Map<LocalDate, Suspension>,
        now: LocalDateTime
    ): LocalDateTime? {
        if (!settings.any) return null
        return spots.mapNotNull { spot ->
            PostedWindows.upcoming(spot.blockFace.rules, now, suspensions.keys)
                .map { it.start to it.start.minusMinutes(settings.leadMinutes + HEAD_START_MINUTES) }
                .firstOrNull { (start, check) -> check > now && check.toLocalDate() == start.toLocalDate() }
                ?.second
        }.minOrNull()
    }
}
