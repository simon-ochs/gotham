package com.aurox.gotham.data.local.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.PrimaryKey

@Entity(
    tableName = "parked_spots",
    foreignKeys = [
        ForeignKey(
            entity = VehicleEntity::class,
            parentColumns = ["id"],
            childColumns = ["vehicle_id"],
            onDelete = ForeignKey.CASCADE
        )
    ]
)
data class ParkedSpotEntity(
    @PrimaryKey
    @ColumnInfo(name = "vehicle_id")
    val vehicleId: Long,
    val latitude: Double,
    val longitude: Double,
    val street: String,
    @ColumnInfo(name = "from_street")
    val fromStreet: String,
    @ColumnInfo(name = "to_street")
    val toStreet: String,
    val side: String,
    /** JSON list of [com.aurox.gotham.data.parking.StoredRule] */
    val rules: String,
    @ColumnInfo(name = "house_number")
    val houseNumber: String?,
    @ColumnInfo(name = "address_street")
    val addressStreet: String?,
    val borough: String?,
    /** JSON list of ISO local date times */
    @ColumnInfo(name = "ticket_times")
    val ticketTimes: String,
    @ColumnInfo(name = "history_fetched_at")
    val historyFetchedAt: Long?
)
