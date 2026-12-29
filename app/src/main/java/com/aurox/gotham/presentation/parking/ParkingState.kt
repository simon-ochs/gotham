package com.aurox.gotham.presentation.parking

import com.aurox.gotham.domain.model.BlockFace
import com.aurox.gotham.domain.model.DayHistory
import com.aurox.gotham.domain.model.ParkedSpot
import com.aurox.gotham.domain.model.ParkingLocation
import com.aurox.gotham.domain.model.PostedWindow
import java.time.LocalDate

data class ParkingState(
    val loading: Boolean = true,
    val spot: ParkedSpot? = null,
    val draft: Draft? = null,
    val window: PostedWindow? = null,
    val underWay: Boolean = false,
    val skipped: List<LocalDate> = emptyList(),
    val history: List<DayHistory>? = null,
    val historyFailed: Boolean = false,
    val exactAlerts: Boolean = true,
    val error: String? = null
)

data class Draft(val location: ParkingLocation, val choices: List<BlockFace>)
