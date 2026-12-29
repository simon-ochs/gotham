package com.aurox.gotham.domain.repository

import kotlinx.coroutines.flow.Flow
import java.time.LocalDate

interface SuspensionRepository {
    /** What was last downloaded. */
    val dates: Flow<Set<LocalDate>>

    /** Keeps the last download when the city is unreachable. */
    suspend fun refresh()
}
