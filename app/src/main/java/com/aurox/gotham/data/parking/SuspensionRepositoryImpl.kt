package com.aurox.gotham.data.parking

import android.util.Log
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import com.aurox.gotham.BuildConfig
import com.aurox.gotham.data.remote.dto.CityStatusDto
import com.aurox.gotham.domain.model.Suspension
import com.aurox.gotham.domain.parking.SuspensionCalendar
import com.aurox.gotham.domain.repository.SuspensionRepository
import com.squareup.moshi.Moshi
import kotlinx.coroutines.Deferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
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
    private val clock: Clock,
    moshi: Moshi
) : SuspensionRepository {
    // Each entry is a date, then a "|" and the reason when there is one.
    private val calendarKey = stringSetPreferencesKey("suspended_dates")
    private val sameDayKey = stringPreferencesKey("same_day_suspension")
    private val statusAdapter = moshi.adapter(CityStatusDto::class.java)

    override val suspensions = dataStore.data
        .map { it[calendarKey].orEmpty() to it[sameDayKey] }
        .distinctUntilChanged()
        .map { (calendar, sameDay) ->
            (listOfNotNull(sameDay?.let { decode(it, true) }) + calendar.map { decode(it, false) }).associateBy { it.date }
        }

    override suspend fun refresh() {
        val year = LocalDate.now(clock).year
        val downloaded = coroutineScope { listOf(year, year + 1).map { calendar(it) }.awaitAll() }.flatten()
        val years = downloaded.map { "${it.date.year}" }.toSet()
        val entries = downloaded.map(::encode).toSet()
        val cached = dataStore.data.first()[calendarKey].orEmpty()
        val merged = entries + cached.filter { it.take(4) !in years && it >= "$year" }
        if (merged != cached) dataStore.edit { it[calendarKey] = merged }
    }

    override suspend fun checkToday(): Suspension? {
        val today = LocalDate.now(clock)
        val json = download("https://portal.311.nyc.gov/home-cal/") ?: return null
        when (val status = SameDayStatus.read(json, statusAdapter, today, clock.zone)) {
            is SameDayStatus.Suspended -> {
                if (today in suspensions.first()) return null
                val learned = Suspension(today, status.reason, sameDay = true)
                dataStore.edit { it[sameDayKey] = encode(learned) }
                return learned
            }
            SameDayStatus.InEffect -> dataStore.edit { it.remove(sameDayKey) }
            is SameDayStatus.Unknown -> if (BuildConfig.DEBUG) Log.w(TAG, "311: ${status.why}")
        }
        return null
    }

    private fun CoroutineScope.calendar(year: Int): Deferred<List<Suspension>> = async {
        download("https://www.nyc.gov/html/dot/downloads/misc/$year-alternate-side.ics")
            ?.let(SuspensionCalendar::parse).orEmpty()
    }

    private suspend fun download(url: String): String? = withContext(Dispatchers.IO) {
        val request = Request.Builder().url(url).header("User-Agent", "Mozilla/5.0").build()
        try {
            client.newBuilder().callTimeout(8, TimeUnit.SECONDS).build().newCall(request).execute()
                .use { if (it.isSuccessful) it.body?.string() else null }
        } catch (e: IOException) {
            null
        }
    }

    private fun encode(suspension: Suspension) = listOfNotNull(suspension.date, suspension.reason).joinToString("|")

    private fun decode(entry: String, sameDay: Boolean) = Suspension(
        LocalDate.parse(entry.substringBefore("|")),
        entry.substringAfter("|", "").ifEmpty { null },
        sameDay
    )

    private companion object {
        const val TAG = "Suspensions"
    }
}
