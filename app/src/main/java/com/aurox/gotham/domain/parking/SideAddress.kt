package com.aurox.gotham.domain.parking

import com.aurox.gotham.domain.model.Block
import com.aurox.gotham.domain.model.Coordinates
import com.aurox.gotham.domain.model.GridPoint
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin

/**
 * Finds a point among the buildings on one side of a block. GPS often resolves to an address across
 * the street, whose house numbers, and so tickets, belong to the other side.
 */
object SideAddress {
    private const val STEP_FEET = 100.0
    private const val MIN_SPREAD_FEET = 25.0
    private val HEADINGS = mapOf(
        "N" to GridPoint(0.0, 1.0), "S" to GridPoint(0.0, -1.0),
        "E" to GridPoint(1.0, 0.0), "W" to GridPoint(-1.0, 0.0)
    )

    /** Null when the block has too few signs to tell which way it runs. */
    fun point(block: Block, side: String, near: Coordinates): Coordinates? {
        val heading = HEADINGS[side] ?: return null
        val sides = block.sides.map { it.signs }.filter { it.isNotEmpty() }
        // Each side is centered on its own, or signs on opposite curbs would tilt the line
        val offsets = sides.flatMap { signs -> center(signs).let { c -> signs.map { it - c } } }
        if (offsets.isEmpty() || offsets.maxOf { hypot(it.x, it.y) } * 2 < MIN_SPREAD_FEET) return null

        val angle = atan2(2 * offsets.sumOf { it.x * it.y }, offsets.sumOf { it.x * it.x - it.y * it.y }) / 2
        val along = GridPoint(cos(angle), sin(angle))
        val normal = GridPoint(-along.y, along.x)
        val step = if (normal.dot(heading) < 0) -STEP_FEET else STEP_FEET

        val middle = center(sides.map(::center))
        val extent = sides.flatten().map { (it - middle).dot(along) }
        val distance = (StatePlane.fromLatLon(near.latitude, near.longitude).let { (x, y) -> GridPoint(x, y) } - middle)
            .dot(along)
            .coerceIn(extent.min(), extent.max())
        return StatePlane.toLatLon(
            middle.x + along.x * distance + normal.x * step,
            middle.y + along.y * distance + normal.y * step
        )
    }

    private fun center(points: List<GridPoint>) =
        GridPoint(points.map { it.x }.average(), points.map { it.y }.average())

    private operator fun GridPoint.minus(other: GridPoint) = GridPoint(x - other.x, y - other.y)

    private fun GridPoint.dot(other: GridPoint) = x * other.x + y * other.y
}
