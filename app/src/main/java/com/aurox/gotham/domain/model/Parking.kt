package com.aurox.gotham.domain.model

import java.time.DayOfWeek
import java.time.Duration
import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime

data class AlternateSideRule(val days: Set<DayOfWeek>, val start: LocalTime, val end: LocalTime) {
    /** Length of the posted window, which may cross midnight. */
    val minutes: Int
        get() = Duration.between(start, end).toMinutes().toInt().let { if (it > 0) it else it + 24 * 60 }
}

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

/** An alternate side suspension. [sameDay] ones were announced by 311 that day, not in the yearly calendar. */
data class Suspension(val date: LocalDate, val reason: String?, val sameDay: Boolean = false)

data class AlertSettings(
    val enabled: Boolean = true,
    val evening: Boolean = true,
    val eveningTime: LocalTime = LocalTime.of(20, 0),
    val soon: Boolean = true,
    val leadMinutes: Int = 30
) {
    val any: Boolean get() = enabled && (evening || soon)
}

data class SpotStatus(
    val spot: ParkedSpot,
    val window: PostedWindow?,
    val suspended: List<Suspension>,
    val now: LocalDateTime
) {
    val underWay: Boolean get() = window != null && window.start <= now
}

/** Past tickets inside [rule]'s posted window on one weekday. Each entry of [days] is one ticketed day, in minutes after the start. */
data class DayHistory(val rule: AlternateSideRule, val day: DayOfWeek, val days: List<List<Int>>)

data class TicketWindow(val start: LocalTime, val end: LocalTime)

/** The share of past ticketed days a driver accepts missing at each end of the ticket window. */
enum class RiskLevel(val percent: Int) { FIVE(5), TEN(10), TWENTY(20) }
