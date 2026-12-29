package com.aurox.gotham.domain.repository

import com.aurox.gotham.domain.model.RiskLevel
import kotlinx.coroutines.flow.Flow

interface ParkingSettingsRepository {
    val riskLevel: Flow<RiskLevel>
    suspend fun setRiskLevel(level: RiskLevel)

    /** Whether the user turned down the offer to allow exact alarms. */
    val exactAlertsDeclined: Flow<Boolean>
    suspend fun declineExactAlerts()
}
