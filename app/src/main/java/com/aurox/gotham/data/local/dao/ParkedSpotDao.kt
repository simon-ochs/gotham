package com.aurox.gotham.data.local.dao

import androidx.room.Dao
import androidx.room.Query
import androidx.room.Upsert
import com.aurox.gotham.data.local.entity.ParkedSpotEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface ParkedSpotDao {
    @Query("SELECT * FROM parked_spots")
    fun observeAll(): Flow<List<ParkedSpotEntity>>

    @Upsert
    suspend fun save(spot: ParkedSpotEntity)

    /** Leaves the row alone if the spot moved to another address while its history was loading. */
    @Query(
        "UPDATE parked_spots SET ticket_times = :ticketTimes, history_fetched_at = :fetchedAt " +
            "WHERE vehicle_id = :vehicleId AND house_number = :houseNumber " +
            "AND address_street = :street AND borough = :borough"
    )
    suspend fun saveHistory(
        vehicleId: Long,
        houseNumber: String,
        street: String,
        borough: String,
        ticketTimes: String,
        fetchedAt: Long
    )

    @Query("DELETE FROM parked_spots WHERE vehicle_id = :vehicleId")
    suspend fun delete(vehicleId: Long)
}
