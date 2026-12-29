package com.aurox.gotham.data.parking

import com.aurox.gotham.domain.model.AlternateSideRule
import com.aurox.gotham.domain.model.BlockFace
import com.aurox.gotham.domain.model.ParkedSpot
import com.aurox.gotham.domain.model.ParkingLocation
import com.squareup.moshi.JsonClass
import java.time.DayOfWeek
import java.time.LocalTime

@JsonClass(generateAdapter = true)
data class StoredSpot(
    val latitude: Double,
    val longitude: Double,
    val houseNumber: String,
    val street: String,
    val borough: String,
    val signStreet: String,
    val fromStreet: String,
    val toStreet: String,
    val side: String,
    val rules: List<Rule>
) {
    @JsonClass(generateAdapter = true)
    data class Rule(val days: List<Int>, val start: String, val end: String)

    fun toDomain() = ParkedSpot(
        ParkingLocation(latitude, longitude, houseNumber, street, borough),
        BlockFace(
            signStreet, fromStreet, toStreet, side,
            rules.map { rule ->
                AlternateSideRule(
                    rule.days.map(DayOfWeek::of).toSet(),
                    LocalTime.parse(rule.start),
                    LocalTime.parse(rule.end)
                )
            },
            0.0
        )
    )

    companion object {
        fun from(spot: ParkedSpot) = with(spot) {
            StoredSpot(
                location.latitude, location.longitude, location.houseNumber, location.street,
                location.borough, blockFace.street, blockFace.fromStreet, blockFace.toStreet,
                blockFace.side,
                blockFace.rules.map { rule ->
                    Rule(rule.days.map { it.value }, rule.start.toString(), rule.end.toString())
                }
            )
        }
    }
}
