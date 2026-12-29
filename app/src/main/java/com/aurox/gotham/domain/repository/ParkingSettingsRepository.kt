package com.aurox.gotham.domain.repository

import com.aurox.gotham.domain.model.AlertSettings
import com.aurox.gotham.domain.model.RiskLevel
import kotlinx.coroutines.flow.Flow

interface ParkingSettingsRepository {
    val alerts: Flow<AlertSettings>

    /** Saves everything except [AlertSettings.enabled], which is the switch for all notifications. */
    suspend fun setAlerts(settings: AlertSettings)

    val riskLevel: Flow<RiskLevel>
    suspend fun setRiskLevel(level: RiskLevel)

    /** Whether the user turned down the offer to allow exact alarms. */
    val exactAlertsDeclined: Flow<Boolean>
    suspend fun declineExactAlerts()
}
