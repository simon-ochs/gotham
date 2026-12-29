package com.aurox.gotham.domain.usecase.parking

import com.aurox.gotham.domain.model.SpotStatus
import com.aurox.gotham.domain.parking.PostedWindows
import com.aurox.gotham.domain.repository.ParkedSpotRepository
import com.aurox.gotham.domain.repository.SuspensionRepository
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flow
import java.time.Clock
import java.time.LocalDateTime
import javax.inject.Inject

/** The parked spot's next posted window, or null when nothing is saved. Kept current as time passes. */
class ObserveSpotStatusUseCase @Inject constructor(
    private val spots: ParkedSpotRepository,
    private val suspensions: SuspensionRepository,
    private val clock: Clock
) {
    operator fun invoke(): Flow<SpotStatus?> =
        combine(spots.spot, suspensions.suspensions, minutes()) { spot, suspended, now ->
            spot?.let {
                val rules = spot.blockFace.rules
                val window = PostedWindows.find(rules, now, suspended.keys)
                val skipped = window?.let { PostedWindows.skipped(rules, now, it, suspended.keys) }.orEmpty()
                SpotStatus(spot, window, skipped.map(suspended::getValue), now)
            }
        }

    private fun minutes() = flow {
        while (true) {
            emit(LocalDateTime.now(clock))
            delay(60_000L - clock.millis() % 60_000L)
        }
    }
}
