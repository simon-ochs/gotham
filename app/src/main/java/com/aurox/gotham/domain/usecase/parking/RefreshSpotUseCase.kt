package com.aurox.gotham.domain.usecase.parking

import com.aurox.gotham.domain.model.ParkedSpot
import com.aurox.gotham.domain.parking.AlertScheduler
import com.aurox.gotham.domain.parking.Blocks
import com.aurox.gotham.domain.parking.ParkingNotifier
import com.aurox.gotham.domain.repository.ParkedSpotRepository
import com.aurox.gotham.domain.repository.SignRepository
import com.aurox.gotham.domain.repository.SuspensionRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.first
import javax.inject.Inject

/** Brings the saved spot's signs, ticket history and suspensions up to date. */
class RefreshSpotUseCase @Inject constructor(
    private val spots: ParkedSpotRepository,
    private val signs: SignRepository,
    private val findAddress: FindSpotAddressUseCase,
    private val refreshHistory: RefreshTicketHistoryUseCase,
    private val suspensions: SuspensionRepository,
    private val checkSuspension: CheckSameDaySuspensionUseCase,
    private val notifier: ParkingNotifier,
    private val alerts: AlertScheduler
) {
    /** False if any download failed. The rest is still saved. */
    suspend operator fun invoke(): Boolean {
        suspensions.refresh()
        val signsDone = attempt { spots.spot.first()?.let { refreshSigns(it) } }
        // Read again, since the signs may have filled in the address the history needs.
        val historyDone = attempt { spots.spot.first()?.let { refreshHistory(it) } }
        checkSuspension()
        alerts.reschedule()
        return signsDone && historyDone
    }

    /** Keeps the saved hours when the city lists none, since a gap in the data doesn't mean the signs are gone. */
    private suspend fun refreshSigns(spot: ParkedSpot) {
        val (block, side) = Blocks.find(signs.nearbyBlocks(spot.coordinates), spot.blockFace) ?: return
        if (side.rules.toSet() != spot.blockFace.rules.toSet()) {
            val changed = spot.copy(blockFace = spot.blockFace.copy(rules = side.rules))
            if (spots.saveRules(changed)) notifier.hoursChanged(changed)
        }
        if (spot.address == null) {
            findAddress(block, side, spot.coordinates)?.let { spots.saveAddress(spot, it) }
        }
    }

    private suspend fun attempt(action: suspend () -> Unit): Boolean = try {
        action()
        true
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        false
    }
}
