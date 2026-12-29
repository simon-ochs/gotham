package com.aurox.gotham.data.local.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.PrimaryKey

/** The app tracks one vehicle, so the table never holds more than one row. */
@Entity(tableName = "vehicle")
data class VehicleEntity(
    @PrimaryKey
    val id: Int = 1,
    @ColumnInfo(name = "license_plate")
    val licensePlate: String,
    val state: String
)
