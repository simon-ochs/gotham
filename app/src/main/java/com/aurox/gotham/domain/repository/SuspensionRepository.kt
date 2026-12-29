package com.aurox.gotham.domain.repository

import java.time.LocalDate

interface SuspensionRepository {
    suspend fun suspendedDates(): Set<LocalDate>
}
