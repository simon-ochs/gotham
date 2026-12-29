package com.aurox.gotham.domain.parking

import com.aurox.gotham.domain.model.Coordinates

interface LocationProvider {
    /** The device's position now, or null when it cannot be determined. */
    suspend fun current(): Coordinates?
}
