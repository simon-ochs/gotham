package com.aurox.gotham.domain.parking

import com.aurox.gotham.domain.model.ParkedSpot

/** Shows parking notifications, unless the user has turned notifications off. */
interface ParkingNotifier {
    suspend fun alert(alert: DueAlert)
    suspend fun hoursChanged(spot: ParkedSpot)
}
