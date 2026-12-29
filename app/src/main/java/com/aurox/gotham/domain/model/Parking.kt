package com.aurox.gotham.domain.model

import java.time.DayOfWeek
import java.time.LocalDateTime
import java.time.LocalTime

data class AlternateSideRule(val days: Set<DayOfWeek>, val start: LocalTime, val end: LocalTime)

data class BlockFace(
    val street: String,
    val fromStreet: String,
    val toStreet: String,
    val side: String,
    val rules: List<AlternateSideRule>,
    val distanceFeet: Double
)

data class ParkingLocation(
    val latitude: Double,
    val longitude: Double,
    val houseNumber: String,
    val street: String,
    val borough: String
)

data class ParkedSpot(val location: ParkingLocation, val blockFace: BlockFace)

data class PostedWindow(val start: LocalDateTime, val end: LocalDateTime, val rule: AlternateSideRule)

data class DayHistory(val day: DayOfWeek, val bins: List<Int>, val dates: Int) {
    val tickets: Int get() = bins.sum()
}
