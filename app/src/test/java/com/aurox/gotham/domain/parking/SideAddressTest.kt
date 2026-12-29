package com.aurox.gotham.domain.parking

import com.aurox.gotham.domain.model.Block
import com.aurox.gotham.domain.model.BlockSide
import com.aurox.gotham.domain.model.GridPoint
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class SideAddressTest {
    private val base = GridPoint(980700.0, 200300.0)
    private val here = StatePlane.toLatLon(base.x, base.y + 50)

    private fun block(east: List<GridPoint>, west: List<GridPoint>) = Block(
        "1 AVENUE", "A", "B",
        listOf(BlockSide("W", emptyList(), west), BlockSide("E", emptyList(), east)), 0.0
    )
    private fun at(x: Double, y: Double) = GridPoint(base.x + x, base.y + y)
    private fun point(block: Block, side: String) =
        SideAddress.point(block, side, here)!!.let { StatePlane.fromLatLon(it.latitude, it.longitude) }

    @Test
    fun `steps toward the chosen side, level with the car`() {
        val block = block(east = listOf(at(30.0, 0.0), at(30.0, 100.0)), west = listOf(at(-30.0, 0.0), at(-30.0, 100.0)))
        val (eastX, eastY) = point(block, "E")
        assertEquals(base.x + 100, eastX, 0.1)
        assertEquals(base.y + 50, eastY, 0.1)
        assertEquals(base.x - 100, point(block, "W").first, 0.1)
    }

    @Test
    fun `opposite signs do not tilt the line`() {
        val block = block(east = listOf(at(30.0, 100.0)), west = listOf(at(-30.0, 0.0), at(-30.0, 60.0)))
        assertEquals(base.x + 100, point(block, "E").first, 0.1)
    }

    @Test
    fun `gives up when the block's direction is unknown`() {
        assertNull(SideAddress.point(block(listOf(at(30.0, 0.0)), listOf(at(-30.0, 0.0))), "E", here))
    }
}
