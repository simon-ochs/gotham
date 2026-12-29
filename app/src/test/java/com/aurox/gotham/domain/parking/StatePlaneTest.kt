package com.aurox.gotham.domain.parking

import org.junit.Assert.assertEquals
import org.junit.Test

class StatePlaneTest {
    @Test
    fun `converts coordinates to the sign grid`() {
        val (x, y) = StatePlane.fromLatLon(40.0 + 10.0 / 60, -74.0)
        assertEquals(984250.0, x, 1.0)
        assertEquals(0.0, y, 1.0)
    }
}
