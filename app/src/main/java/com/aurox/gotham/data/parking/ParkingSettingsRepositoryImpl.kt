package com.aurox.gotham.data.parking

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import com.aurox.gotham.domain.model.RiskLevel
import com.aurox.gotham.domain.repository.ParkingSettingsRepository
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class ParkingSettingsRepositoryImpl @Inject constructor(
    private val dataStore: DataStore<Preferences>
) : ParkingSettingsRepository {
    private val riskKey = intPreferencesKey("risk_percent")
    private val exactDeclinedKey = booleanPreferencesKey("exact_alerts_declined")

    override val riskLevel = dataStore.data
        .map { prefs -> RiskLevel.entries.find { it.percent == prefs[riskKey] } ?: RiskLevel.FIVE }
        .distinctUntilChanged()

    override suspend fun setRiskLevel(level: RiskLevel) {
        dataStore.edit { it[riskKey] = level.percent }
    }

    override val exactAlertsDeclined = dataStore.data.map { it[exactDeclinedKey] == true }.distinctUntilChanged()

    override suspend fun declineExactAlerts() {
        dataStore.edit { it[exactDeclinedKey] = true }
    }
}
