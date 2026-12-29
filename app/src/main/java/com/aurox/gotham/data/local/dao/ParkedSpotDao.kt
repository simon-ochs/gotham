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

    /** Returns 0 if the spot has moved to another block. */
    @Query(
        "UPDATE parked_spots SET rules = :rules WHERE vehicle_id = :vehicleId AND street = :street AND from_street = :fromStreet " +
            "AND to_street = :toStreet AND side = :side"
    )
    suspend fun saveRules(
        vehicleId: Long,
        street: String,
        fromStreet: String,
        toStreet: String,
        side: String,
        rules: String
    ): Int

    /** Leaves the row alone if the spot moved to another block or already has an address. */
    @Query(
        "UPDATE parked_spots SET house_number = :houseNumber, address_street = :addressStreet, borough = :borough " +
            "WHERE vehicle_id = :vehicleId AND street = :street AND from_street = :fromStreet " +
            "AND to_street = :toStreet AND side = :side " +
            "AND house_number IS NULL"
    )
    suspend fun saveAddress(
        vehicleId: Long,
        street: String,
        fromStreet: String,
        toStreet: String,
        side: String,
        houseNumber: String,
        addressStreet: String,
        borough: String
    )

    @Query("DELETE FROM parked_spots WHERE vehicle_id = :vehicleId")
    suspend fun delete(vehicleId: Long)
}
