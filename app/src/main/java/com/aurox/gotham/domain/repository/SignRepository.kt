package com.aurox.gotham.domain.repository

import com.aurox.gotham.domain.model.BlockFace

interface SignRepository {
    suspend fun nearbyBlockFaces(latitude: Double, longitude: Double): List<BlockFace>
}
