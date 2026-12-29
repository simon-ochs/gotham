package com.aurox.gotham.domain.parking

interface AlertScheduler {
    val canBeExact: Boolean

    /**
     * Replaces the pending alarms and daily refresh to match the saved spots and settings. An alert that came due
     * but never arrived, such as while the phone was off, is sent right away.
     */
    suspend fun reschedule()

    /** Like [reschedule], once the alert that came due has been handled. */
    suspend fun rescheduleAfterAlert()
}
