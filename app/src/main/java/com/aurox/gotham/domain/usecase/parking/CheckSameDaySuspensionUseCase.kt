package com.aurox.gotham.domain.usecase.parking

import com.aurox.gotham.domain.parking.DueAlert
import com.aurox.gotham.domain.parking.ParkingNotifier
import com.aurox.gotham.domain.parking.PostedWindows
import com.aurox.gotham.domain.repository.ParkedSpotRepository
import com.aurox.gotham.domain.repository.ParkingSettingsRepository
import com.aurox.gotham.domain.repository.SuspensionRepository
import kotlinx.coroutines.flow.first
import java.time.Clock
import java.time.LocalDateTime
import javax.inject.Inject

/** Asks 311 about today, and tells anyone who would have had to move. */
class CheckSameDaySuspensionUseCase @Inject constructor(
    private val spots: ParkedSpotRepository,
    private val suspensions: SuspensionRepository,
    private val settings: ParkingSettingsRepository,
    private val notifier: ParkingNotifier,
    private val clock: Clock
) {
    suspend operator fun invoke() {
        val learned = suspensions.checkToday() ?: return
        if (!settings.alerts.first().any) return
        val now = LocalDateTime.now(clock)
        spots.spots.first().forEach { spot ->
            PostedWindows.find(spot.blockFace.rules, now, emptySet())
                ?.takeIf { it.start.toLocalDate() == learned.date }
                ?.let { notifier.alert(DueAlert(spot, it, learned)) }
        }
    }
}
