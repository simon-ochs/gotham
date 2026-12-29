package com.aurox.gotham.data.parking

import com.aurox.gotham.data.location.AddressFormatter
import com.aurox.gotham.data.location.FiscalYearDatasets
import com.aurox.gotham.data.remote.ParkingApi
import com.aurox.gotham.domain.model.ParkingAddress
import com.aurox.gotham.domain.parking.TicketQuery
import com.aurox.gotham.domain.parking.TicketWindows
import com.aurox.gotham.domain.repository.TicketHistoryRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import java.time.Clock
import java.time.LocalDate
import java.time.LocalDateTime
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class TicketHistoryRepositoryImpl @Inject constructor(
    private val api: ParkingApi,
    private val clock: Clock
) : TicketHistoryRepository {

    override suspend fun ticketTimes(address: ParkingAddress): List<LocalDateTime> {
        val today = LocalDate.now(clock)
        val from = today.minusYears(YEARS)
        val county = when (AddressFormatter.boroughFor(address.borough)) {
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
            "upper(street_name) in(${quoted(TicketQuery.streetVariants(address.street))})",
            "house_number in(${quoted(TicketQuery.nearbyHouseNumbers(address.houseNumber))})"
        ).joinToString(" AND ")
        val tickets = coroutineScope {
            FiscalYearDatasets.datasetsBetween(from, today).map { download(it, where) }.awaitAll()
        }
        return tickets.flatten().mapNotNull {
            val date = it.issueDate?.take(10)?.let(LocalDate::parse) ?: return@mapNotNull null
            TicketWindows.parseTime(it.violationTime)?.let(date::atTime)
        }.filter { it.toLocalDate() in from..today }.sorted()
    }

    // Not inlined above: lint crashes on async inside map.
    private fun CoroutineScope.download(dataset: String, where: String) = async { api.getTickets(dataset, where) }

    private fun quoted(values: List<String>) =
        values.joinToString(",") { "'${it.replace("'", "''")}'" }

    private companion object {
        const val YEARS = 3L
    }
}
