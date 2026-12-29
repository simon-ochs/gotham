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

    @Query("DELETE FROM parked_spots WHERE vehicle_id = :vehicleId")
    suspend fun delete(vehicleId: Long)
}
