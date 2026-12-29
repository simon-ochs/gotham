package com.aurox.gotham.data.parking

import com.aurox.gotham.data.local.entity.ParkedSpotEntity
import com.aurox.gotham.domain.model.AlternateSideRule
import com.aurox.gotham.domain.model.BlockFace
import com.aurox.gotham.domain.model.Coordinates
import com.aurox.gotham.domain.model.ParkedSpot
import com.aurox.gotham.domain.model.ParkingAddress
import com.squareup.moshi.JsonClass
import com.squareup.moshi.Moshi
import com.squareup.moshi.Types
import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalDateTime
import java.time.LocalTime
import javax.inject.Inject

@JsonClass(generateAdapter = true)
data class StoredRule(val days: List<Int>, val start: String, val end: String)

class ParkedSpotMapper @Inject constructor(moshi: Moshi) {
    private val rulesAdapter = moshi.adapter<List<StoredRule>>(
        Types.newParameterizedType(List::class.java, StoredRule::class.java)
    )
    private val timesAdapter = moshi.adapter<List<String>>(
        Types.newParameterizedType(List::class.java, String::class.java)
    )

    fun timesToJson(times: List<LocalDateTime>): String = timesAdapter.toJson(times.map(LocalDateTime::toString))

    fun rulesToJson(rules: List<AlternateSideRule>): String = rulesAdapter.toJson(
        rules.map { rule -> StoredRule(rule.days.map { it.value }, rule.start.toString(), rule.end.toString()) }
    )

    fun toEntity(spot: ParkedSpot) = ParkedSpotEntity(
        vehicleId = spot.vehicleId,
        latitude = spot.coordinates.latitude,
        longitude = spot.coordinates.longitude,
        street = spot.blockFace.street,
        fromStreet = spot.blockFace.fromStreet,
        toStreet = spot.blockFace.toStreet,
        side = spot.blockFace.side,
        rules = rulesToJson(spot.blockFace.rules),
        houseNumber = spot.address?.houseNumber,
        addressStreet = spot.address?.street,
        borough = spot.address?.borough,
        ticketTimes = timesToJson(spot.ticketTimes),
        historyFetchedAt = spot.historyFetchedAt?.toEpochMilli()
    )

    fun toDomain(entity: ParkedSpotEntity) = ParkedSpot(
        vehicleId = entity.vehicleId,
        coordinates = Coordinates(entity.latitude, entity.longitude),
        blockFace = BlockFace(
            entity.street,
            entity.fromStreet,
            entity.toStreet,
            entity.side,
            rulesAdapter.fromJson(entity.rules).orEmpty().map { rule ->
                AlternateSideRule(
                    rule.days.map(DayOfWeek::of).toSet(),
                    LocalTime.parse(rule.start),
                    LocalTime.parse(rule.end)
                )
            }
        ),
        address = entity.houseNumber?.let {
            ParkingAddress(it, entity.addressStreet.orEmpty(), entity.borough.orEmpty())
        },
        ticketTimes = timesAdapter.fromJson(entity.ticketTimes).orEmpty().map(LocalDateTime::parse),
        historyFetchedAt = entity.historyFetchedAt?.let(Instant::ofEpochMilli)
    )
}
