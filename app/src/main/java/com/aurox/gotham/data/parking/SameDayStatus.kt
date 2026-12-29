package com.aurox.gotham.data.parking

import com.aurox.gotham.data.remote.dto.CityStatusDto
import com.squareup.moshi.JsonAdapter
import com.squareup.moshi.JsonDataException
import java.io.IOException
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter
import java.time.format.DateTimeParseException
import java.util.Locale

sealed interface SameDayStatus {
    data class Suspended(val reason: String?) : SameDayStatus
    data object InEffect : SameDayStatus

    /** Treated as in effect, without overruling a suspension that was already confirmed. */
    data class Unknown(val why: String) : SameDayStatus

    companion object {
        private val DATE = DateTimeFormatter.ofPattern("M/d/yyyy h:mm:ss a", Locale.US)

        /** Trusts the feed only if it was written on [today] in [zone]. Its own timestamp is in UTC. */
        fun read(json: String, adapter: JsonAdapter<CityStatusDto>, today: LocalDate, zone: ZoneId): SameDayStatus {
            val feed = try {
                adapter.fromJson(json)
            } catch (e: IOException) {
                null
            } catch (e: JsonDataException) {
                null
            } ?: return Unknown("unreadable feed")
            val date = try {
                LocalDateTime.parse(feed.date.orEmpty().trim(), DATE)
                    .atOffset(ZoneOffset.UTC).atZoneSameInstant(zone).toLocalDate()
            } catch (e: DateTimeParseException) {
                null
            }
            if (date != today) return Unknown("feed dated ${feed.date}")
            val entry = feed.results.orEmpty().find { it.name.equals("Alternate Side Parking", ignoreCase = true) }
                ?: return Unknown("no alternate side entry")
            return when (val status = entry.detailStatus.orEmpty().trim().uppercase(Locale.US)) {
                "SUSPENDED" -> Suspended(entry.detailName?.trim()?.ifEmpty { null })
                "", "IN EFFECT" -> InEffect
                else -> Unknown("unrecognized status $status")
            }
        }
    }
}
