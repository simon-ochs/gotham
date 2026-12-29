package com.aurox.gotham.data.local.dao

import androidx.room.Dao
import androidx.room.Query
import androidx.room.Upsert
import com.aurox.gotham.data.local.entity.ParkedSpotEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface ParkedSpotDao {
    @Query("SELECT * FROM parked_spot")
    fun observe(): Flow<ParkedSpotEntity?>

    @Upsert
    suspend fun save(spot: ParkedSpotEntity)

    /** Leaves the row alone if the spot moved to another address while its history was loading. */
    @Query(
        "UPDATE parked_spot SET ticket_times = :ticketTimes, history_fetched_at = :fetchedAt " +
            "WHERE house_number = :houseNumber " +
            "AND address_street = :street AND borough = :borough"
    )
    suspend fun saveHistory(
        houseNumber: String,
        street: String,
        borough: String,
        ticketTimes: String,
        fetchedAt: Long
    )

    /** Returns 0 if the spot has moved to another block. */
    @Query(
        "UPDATE parked_spot SET rules = :rules WHERE street = :street AND from_street = :fromStreet " +
            "AND to_street = :toStreet AND side = :side"
    )
    suspend fun saveRules(
        street: String,
        fromStreet: String,
        toStreet: String,
        side: String,
        rules: String
    ): Int

    /** Leaves the row alone if the spot moved to another block or already has an address. */
    @Query(
        "UPDATE parked_spot SET house_number = :houseNumber, address_street = :addressStreet, borough = :borough " +
            "WHERE street = :street AND from_street = :fromStreet " +
            "AND to_street = :toStreet AND side = :side " +
            "AND house_number IS NULL"
    )
    suspend fun saveAddress(
        street: String,
        fromStreet: String,
        toStreet: String,
        side: String,
        houseNumber: String,
        addressStreet: String,
        borough: String
    )

    @Query("DELETE FROM parked_spot")
    suspend fun delete()
}
