package com.aurox.gotham.data.local.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.PrimaryKey

/** The app tracks one vehicle, so the table never holds more than one row. */
@Entity(tableName = "parked_spot")
data class ParkedSpotEntity(
    @PrimaryKey
    val id: Int = 1,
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
