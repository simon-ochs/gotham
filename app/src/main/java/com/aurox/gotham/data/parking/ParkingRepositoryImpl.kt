package com.aurox.gotham.data.parking

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import com.aurox.gotham.data.location.AddressFormatter
import com.aurox.gotham.data.location.FiscalYearDatasets
import com.aurox.gotham.data.remote.GeoSearchApi
import com.aurox.gotham.data.remote.ParkingApi
import com.aurox.gotham.domain.model.BlockFace
import com.aurox.gotham.domain.model.CleaningRule
import com.aurox.gotham.domain.model.DayHistory
import com.aurox.gotham.domain.model.ParkedSpot
import com.aurox.gotham.domain.model.ParkingLocation
import com.aurox.gotham.domain.parking.SignParser
import com.aurox.gotham.domain.parking.StatePlane
import com.aurox.gotham.domain.parking.SuspensionCalendar
import com.aurox.gotham.domain.parking.TicketHistogram
import com.aurox.gotham.domain.parking.TicketQuery
import com.aurox.gotham.domain.repository.ParkingRepository
import com.squareup.moshi.Moshi
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.IOException
import java.time.LocalDate
import java.util.concurrent.TimeUnit
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.math.hypot

@Singleton
class ParkingRepositoryImpl @Inject constructor(
    private val api: ParkingApi,
    private val geoSearch: GeoSearchApi,
    private val client: OkHttpClient,
    private val dataStore: DataStore<Preferences>,
    moshi: Moshi
) : ParkingRepository {
    private val adapter = moshi.adapter(StoredSpot::class.java)
    private val spotKey = stringPreferencesKey("parked_spot")
    private val suspendedKey = stringSetPreferencesKey("suspended_dates")

    override val spot = dataStore.data
        .map { it[spotKey] }
        .distinctUntilChanged()
        .map { json -> json?.let { runCatching { adapter.fromJson(it)?.toDomain() }.getOrNull() } }

    override suspend fun save(spot: ParkedSpot?) {
        dataStore.edit {
            if (spot == null) it.remove(spotKey) else it[spotKey] = adapter.toJson(StoredSpot.from(spot))
        }
    }

    override suspend fun locate(latitude: Double, longitude: Double): ParkingLocation {
        val address = geoSearch.reverse(latitude, longitude).features.firstOrNull()?.properties
        return ParkingLocation(
            latitude,
            longitude,
            address?.housenumber.orEmpty(),
            address?.street.orEmpty(),
            address?.borough.orEmpty()
        )
    }

    override suspend fun findAddress(address: String): ParkingLocation? {
        val match = geoSearch.search(address).features.firstOrNull() ?: return null
        val (longitude, latitude) = match.geometry?.coordinates?.takeIf { it.size == 2 } ?: return null
        val found = match.properties ?: return null
        return ParkingLocation(
            latitude,
            longitude,
            found.housenumber ?: return null,
            found.street ?: return null,
            found.borough.orEmpty()
        )
    }

    override suspend fun nearbyBlockFaces(latitude: Double, longitude: Double): List<BlockFace> {
        val (x, y) = StatePlane.fromLatLon(latitude, longitude)
        val where = "sign_description like '%BROOM%' AND record_type='Current' AND " +
            "sign_x_coord::number between ${(x - RADIUS_FEET).toInt()} and ${(x + RADIUS_FEET).toInt()} AND " +
            "sign_y_coord::number between ${(y - RADIUS_FEET).toInt()} and ${(y + RADIUS_FEET).toInt()}"
        return api.getCleaningSigns(where)
            .groupBy { listOf(it.onStreet, it.fromStreet, it.toStreet, it.side) }
            .mapNotNull { (key, signs) ->
                val rules = signs.mapNotNull { sign -> sign.description?.let(SignParser::parse) }.distinct()
                if (rules.isEmpty()) return@mapNotNull null
                val distance = signs.mapNotNull {
                    val signX = it.x?.toDoubleOrNull() ?: return@mapNotNull null
                    val signY = it.y?.toDoubleOrNull() ?: return@mapNotNull null
                    hypot(signX - x, signY - y)
                }.minOrNull() ?: return@mapNotNull null
                val (street, from, to, side) = key.map { it.orEmpty().replace(Regex("\\s+"), " ") }
                BlockFace(street, from, to, side, rules, distance)
            }
            .sortedBy { it.distanceFeet }
            .take(MAX_CHOICES)
    }

    /** Falls back to the last download when nyc.gov is unreachable, so alerts still fire. */
    override suspend fun suspendedDates(): Set<LocalDate> {
        val year = LocalDate.now().year
        val downloaded = listOf(year, year + 1).flatMap { download(it) }.map(LocalDate::toString).toSet()
        val cached = dataStore.data.first()[suspendedKey].orEmpty()
        val years = downloaded.map { it.take(4) }.toSet()
        val merged = downloaded + cached.filter { it.take(4) !in years && it >= "$year" }
        if (merged != cached) dataStore.edit { it[suspendedKey] = merged }
        return merged.map(LocalDate::parse).toSet()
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

    override suspend fun ticketHistory(location: ParkingLocation, rule: CleaningRule): List<DayHistory> {
        val today = LocalDate.now()
        val county = when (AddressFormatter.boroughFor(location.borough)) {
            "Manhattan" -> "'NY','MN'"
            "Bronx" -> "'BX'"
            "Brooklyn" -> "'K','BK','Kings'"
            "Queens" -> "'Q','QN','QNS'"
            "Staten Island" -> "'R','ST','Rich'"
            else -> null
        }
        val where = listOfNotNull(
            "violation_code='21'",
            county?.let { "violation_county in($it)" },
            "upper(street_name) in(${quoted(TicketQuery.streetVariants(location.street))})",
            "house_number in(${quoted(TicketQuery.nearbyHouseNumbers(location.houseNumber))})"
        ).joinToString(" AND ")
        val tickets = listOfNotNull(
            FiscalYearDatasets.datasetIdFor(today),
            FiscalYearDatasets.datasetIdFor(today.minusYears(1))
        ).flatMap { api.getTickets(it, where) }.mapNotNull {
            val date = it.issueDate?.take(10)?.let(LocalDate::parse) ?: return@mapNotNull null
            val time = TicketHistogram.parseTime(it.violationTime) ?: return@mapNotNull null
            date to time
        }.filter { it.first >= today.minusYears(1) && it.first <= today }
        return TicketHistogram.build(rule, tickets)
    }

    private fun quoted(values: List<String>) =
        values.joinToString(",") { "'${it.replace("'", "''")}'" }

    private companion object {
        const val RADIUS_FEET = 400
        const val MAX_CHOICES = 8
    }
}
