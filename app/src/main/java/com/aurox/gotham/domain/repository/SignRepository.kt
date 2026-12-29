package com.aurox.gotham.domain.repository

import com.aurox.gotham.domain.model.Block
import com.aurox.gotham.domain.model.Coordinates

interface SignRepository {
    /** Blocks with any signs near a point, nearest first. */
    suspend fun nearbyBlocks(coordinates: Coordinates): List<Block>
}
