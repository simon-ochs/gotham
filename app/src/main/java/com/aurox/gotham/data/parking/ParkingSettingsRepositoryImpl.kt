package com.aurox.gotham.data.parking

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import com.aurox.gotham.domain.model.AlertSettings
import com.aurox.gotham.domain.model.RiskLevel
import com.aurox.gotham.domain.repository.ParkingSettingsRepository
import com.aurox.gotham.util.Constants
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import java.time.LocalTime
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class ParkingSettingsRepositoryImpl @Inject constructor(
    private val dataStore: DataStore<Preferences>
) : ParkingSettingsRepository {
    private val riskKey = intPreferencesKey("risk_percent")
    private val exactDeclinedKey = booleanPreferencesKey("exact_alerts_declined")

    private val enabledKey = booleanPreferencesKey(Constants.PREF_NOTIFICATIONS_ENABLED)
    private val eveningKey = booleanPreferencesKey("evening_alert")
    private val eveningTimeKey = stringPreferencesKey("evening_alert_time")
    private val soonKey = booleanPreferencesKey("soon_alert")
    private val leadKey = intPreferencesKey("soon_alert_minutes")

    override val alerts = dataStore.data.map { prefs ->
        val default = AlertSettings()
        AlertSettings(
            prefs[enabledKey] ?: default.enabled,
            prefs[eveningKey] ?: default.evening,
            prefs[eveningTimeKey]?.let(LocalTime::parse) ?: default.eveningTime,
            prefs[soonKey] ?: default.soon,
            prefs[leadKey] ?: default.leadMinutes
        )
    }.distinctUntilChanged()

    override suspend fun setAlerts(settings: AlertSettings) {
        dataStore.edit {
            it[eveningKey] = settings.evening
            it[eveningTimeKey] = settings.eveningTime.toString()
            it[soonKey] = settings.soon
            it[leadKey] = settings.leadMinutes
        }
    }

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
