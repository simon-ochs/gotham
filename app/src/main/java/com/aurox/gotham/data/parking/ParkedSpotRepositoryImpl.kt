package com.aurox.gotham.data.parking

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import com.aurox.gotham.domain.model.ParkedSpot
import com.aurox.gotham.domain.repository.ParkedSpotRepository
import com.squareup.moshi.Moshi
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class ParkedSpotRepositoryImpl @Inject constructor(
    private val dataStore: DataStore<Preferences>,
    moshi: Moshi
) : ParkedSpotRepository {
    private val adapter = moshi.adapter(StoredSpot::class.java)
    private val spotKey = stringPreferencesKey("parked_spot")

    override val spot = dataStore.data
        .map { it[spotKey] }
        .distinctUntilChanged()
        .map { json -> json?.let { runCatching { adapter.fromJson(it)?.toDomain() }.getOrNull() } }

    override suspend fun save(spot: ParkedSpot?) {
        dataStore.edit {
            if (spot == null) it.remove(spotKey) else it[spotKey] = adapter.toJson(StoredSpot.from(spot))
        }
    }
}
