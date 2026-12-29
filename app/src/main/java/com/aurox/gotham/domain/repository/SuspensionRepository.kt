package com.aurox.gotham.domain.repository

import com.aurox.gotham.domain.model.Suspension
import kotlinx.coroutines.flow.Flow
import java.time.LocalDate

interface SuspensionRepository {
    /** What was last downloaded. */
    val suspensions: Flow<Map<LocalDate, Suspension>>

    /** Downloads the yearly calendars, keeping the last copy when the city is unreachable. */
    suspend fun refresh()

    /** Asks 311 about today. Returns a suspension only if it wasn't known before, and never throws for a bad feed. */
    suspend fun checkToday(): Suspension?
}
