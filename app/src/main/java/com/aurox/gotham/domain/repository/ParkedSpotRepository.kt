package com.aurox.gotham.domain.repository

import com.aurox.gotham.domain.model.ParkedSpot
import kotlinx.coroutines.flow.Flow

interface ParkedSpotRepository {
    val spot: Flow<ParkedSpot?>
    suspend fun save(spot: ParkedSpot?)
}
