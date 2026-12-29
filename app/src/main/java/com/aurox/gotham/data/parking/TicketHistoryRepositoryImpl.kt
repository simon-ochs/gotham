package com.aurox.gotham.data.parking

import com.aurox.gotham.data.location.AddressFormatter
import com.aurox.gotham.data.location.FiscalYearDatasets
import com.aurox.gotham.data.remote.ParkingApi
import com.aurox.gotham.domain.model.AlternateSideRule
import com.aurox.gotham.domain.model.DayHistory
import com.aurox.gotham.domain.model.ParkingLocation
import com.aurox.gotham.domain.parking.TicketHistogram
import com.aurox.gotham.domain.parking.TicketQuery
import com.aurox.gotham.domain.repository.TicketHistoryRepository
import java.time.Clock
import java.time.LocalDate
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class TicketHistoryRepositoryImpl @Inject constructor(
    private val api: ParkingApi,
    private val clock: Clock
) : TicketHistoryRepository {

    override suspend fun ticketHistory(location: ParkingLocation, rule: AlternateSideRule): List<DayHistory> {
        val today = LocalDate.now(clock)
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
}
