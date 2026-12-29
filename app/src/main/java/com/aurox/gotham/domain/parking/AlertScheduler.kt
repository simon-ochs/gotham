package com.aurox.gotham.domain.parking

interface AlertScheduler {
    val canBeExact: Boolean

    /** Replaces any pending alert with the next one due for the saved spot. */
    suspend fun reschedule()
}
