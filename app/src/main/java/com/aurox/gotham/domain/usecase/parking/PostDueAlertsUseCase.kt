package com.aurox.gotham.domain.usecase.parking

import com.aurox.gotham.domain.parking.NextAlert
import com.aurox.gotham.domain.parking.ParkingNotifier
import com.aurox.gotham.domain.repository.ParkedSpotRepository
import com.aurox.gotham.domain.repository.ParkingSettingsRepository
import com.aurox.gotham.domain.repository.SuspensionRepository
import kotlinx.coroutines.flow.first
import java.time.Clock
import java.time.LocalDateTime
import javax.inject.Inject

/** Uses only what is saved on the phone, so a slow or failing network can never delay an alert. */
class PostDueAlertsUseCase @Inject constructor(
    private val spots: ParkedSpotRepository,
    private val suspensions: SuspensionRepository,
    private val settings: ParkingSettingsRepository,
    private val notifier: ParkingNotifier,
    private val clock: Clock
) {
    /** Posts what was due at [at], the time the alarm was set for. */
    suspend operator fun invoke(at: LocalDateTime) {
        NextAlert.find(
            spots.spots.first(),
            settings.alerts.first(),
            suspensions.suspensions.first(),
            after = at.minusNanos(1),
            now = LocalDateTime.now(clock)
        )?.takeIf { it.at == at }?.due?.forEach { notifier.alert(it) }
    }
}
