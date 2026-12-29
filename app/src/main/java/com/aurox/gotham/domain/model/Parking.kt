package com.aurox.gotham.domain.model

import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime

data class AlternateSideRule(val days: Set<DayOfWeek>, val start: LocalTime, val end: LocalTime)

/** A point in state plane feet, the grid DOT signs use. */
data class GridPoint(val x: Double, val y: Double)

/** Any posted sign. Only alternate side signs have a [rule]; the rest show which block is which. */
data class Sign(
    val street: String,
    val fromStreet: String,
    val toStreet: String,
    val side: String,
    val rule: AlternateSideRule?,
    val position: GridPoint
)

/** One side of a [Block]. Without rules, the city lists no alternate side signs there. */
data class BlockSide(val side: String, val rules: List<AlternateSideRule>, val signs: List<GridPoint>)

data class Block(
    val street: String,
    val fromStreet: String,
    val toStreet: String,
    val sides: List<BlockSide>,
    val distanceFeet: Double
) {
    val hasRules: Boolean get() = sides.any { it.rules.isNotEmpty() }
}

data class BlockFace(
    val street: String,
    val fromStreet: String,
    val toStreet: String,
    val side: String,
    val rules: List<AlternateSideRule>
)

/** A position and every name its street goes by. */
data class Place(val coordinates: Coordinates, val streets: List<String>)

data class ParkingAddress(val houseNumber: String, val street: String, val borough: String)

data class ParkedSpot(
    val vehicleId: Long,
    val coordinates: Coordinates,
    val blockFace: BlockFace,
    val address: ParkingAddress?,
    val ticketTimes: List<LocalDateTime> = emptyList(),
    val historyFetchedAt: Instant? = null
)

data class PostedWindow(val start: LocalDateTime, val end: LocalDateTime, val rule: AlternateSideRule)

data class SpotStatus(
    val spot: ParkedSpot,
    val window: PostedWindow?,
    val suspended: List<LocalDate>,
    val now: LocalDateTime
) {
    val underWay: Boolean get() = window != null && window.start <= now
}

data class DayHistory(val day: DayOfWeek, val bins: List<Int>, val dates: Int) {
    val tickets: Int get() = bins.sum()
}
