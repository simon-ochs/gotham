package com.aurox.gotham.data.local.dao

import androidx.room.Dao
import androidx.room.Query
import androidx.room.Upsert
import com.aurox.gotham.data.local.entity.VehicleEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface VehicleDao {
    @Query("SELECT * FROM vehicle")
    fun observe(): Flow<VehicleEntity?>

    @Upsert
    suspend fun save(vehicle: VehicleEntity)
}
