package com.aurox.gotham.data.parking

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringSetPreferencesKey
import com.aurox.gotham.domain.parking.SuspensionCalendar
import com.aurox.gotham.domain.repository.SuspensionRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.IOException
import java.time.Clock
import java.time.LocalDate
import java.util.concurrent.TimeUnit
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class SuspensionRepositoryImpl @Inject constructor(
    private val client: OkHttpClient,
    private val dataStore: DataStore<Preferences>,
    private val clock: Clock
) : SuspensionRepository {
    private val suspendedKey = stringSetPreferencesKey("suspended_dates")

    override val dates = dataStore.data
        .map { it[suspendedKey].orEmpty() }
        .distinctUntilChanged()
        .map { dates -> dates.map(LocalDate::parse).toSet() }

    override suspend fun refresh() {
        val year = LocalDate.now(clock).year
        val downloaded = listOf(year, year + 1).flatMap { download(it) }.map(LocalDate::toString).toSet()
        val cached = dataStore.data.first()[suspendedKey].orEmpty()
        val years = downloaded.map { it.take(4) }.toSet()
        val merged = downloaded + cached.filter { it.take(4) !in years && it >= "$year" }
        if (merged != cached) dataStore.edit { it[suspendedKey] = merged }
    }

    private suspend fun download(year: Int): Set<LocalDate> = withContext(Dispatchers.IO) {
        val request = Request.Builder()
            .url("https://www.nyc.gov/html/dot/downloads/misc/$year-alternate-side.ics")
            .header("User-Agent", "Mozilla/5.0")
            .build()
        try {
            client.newBuilder().callTimeout(8, TimeUnit.SECONDS).build().newCall(request).execute().use {
                if (it.isSuccessful) SuspensionCalendar.parse(it.body?.string().orEmpty()) else emptySet()
            }
        } catch (e: IOException) {
            emptySet()
        }
    }
}
