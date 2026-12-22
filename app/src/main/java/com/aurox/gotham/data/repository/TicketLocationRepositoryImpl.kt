package com.aurox.gotham.data.repository

import android.util.Log
import com.aurox.gotham.BuildConfig
import com.aurox.gotham.data.local.dao.TicketDao
import com.aurox.gotham.data.local.entity.TicketEntity
import com.aurox.gotham.data.location.AddressFormatter
import com.aurox.gotham.data.location.FiscalYearDatasets
import com.aurox.gotham.data.remote.GeoSearchApi
import com.aurox.gotham.data.remote.NycOpenDataApi
import com.aurox.gotham.data.remote.dto.ViolationAddressDto
import com.aurox.gotham.domain.model.LocationStatus
import com.aurox.gotham.domain.repository.TicketLocationRepository
import com.aurox.gotham.util.Constants
import kotlinx.coroutines.CancellationException
import java.time.LocalDate
import java.time.LocalDateTime
import java.util.concurrent.TimeUnit
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class TicketLocationRepositoryImpl @Inject constructor(
    private val ticketDao: TicketDao,
    private val openDataApi: NycOpenDataApi,
    private val geoSearchApi: GeoSearchApi
) : TicketLocationRepository {

    override suspend fun enrichPendingTickets() {
        val pending = ticketDao.getTicketsPendingLocation()
        if (pending.isEmpty()) return

        val byDataset = pending.groupBy { datasetIdFor(it) }
        for ((datasetId, tickets) in byDataset) {
            if (datasetId == null) {
                tickets.forEach { expireIfStale(it, "no dataset for fiscal year") }
                continue
            }
            tickets.chunked(Constants.LOCATION_QUERY_BATCH_SIZE).forEach { batch ->
                enrichBatch(datasetId, batch)
            }
        }
    }

    private suspend fun enrichBatch(datasetId: String, batch: List<TicketEntity>) {
        val rows = try {
            openDataApi.getViolationAddresses(
                datasetId = datasetId,
                whereClause = NycOpenDataApi.buildSummonsInClause(batch.map { it.summonsNumber })
            ).associateBy { it.summonsNumber }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            debug("address lookup failed for $datasetId: ${e.message}")
            return
        }

        for (ticket in batch) {
            val row = rows[ticket.summonsNumber]
            if (row == null) {
                expireIfStale(ticket, "not published yet")
            } else {
                resolve(ticket, row)
            }
        }
    }

    private suspend fun resolve(ticket: TicketEntity, row: ViolationAddressDto) {
        val houseNumber = row.houseNumber?.trim().orEmpty()
        val street = AddressFormatter.normalizeStreet(row.streetName.orEmpty())
        val borough = AddressFormatter.boroughFor(row.county)

        if (houseNumber.isEmpty() || street.isEmpty() || borough == null) {
            fail(ticket, row.streetName, "no usable address (house=$houseNumber street=${row.streetName} county=${row.county})")
            return
        }

        val address = "$houseNumber $street, $borough"
        val coordinates = try {
            geoSearchApi.search(address).features.firstOrNull()?.geometry?.coordinates
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            debug("${ticket.summonsNumber}: geocode error, will retry: ${e.message}")
            return
        }

        if (coordinates == null || coordinates.size < 2) {
            fail(ticket, address, "geocode returned no match for '$address'")
            return
        }

        ticketDao.updateLocation(
            ticket.summonsNumber, address, coordinates[1], coordinates[0], LocationStatus.RESOLVED.name
        )
        debug("${ticket.summonsNumber}: resolved '$address'")
    }

    private suspend fun fail(ticket: TicketEntity, address: String?, reason: String) {
        ticketDao.updateLocation(ticket.summonsNumber, address, null, null, LocationStatus.FAILED.name)
        debug("${ticket.summonsNumber}: failed, $reason")
    }

    private suspend fun expireIfStale(ticket: TicketEntity, reason: String) {
        val ageMillis = System.currentTimeMillis() - ticket.firstSeenAt
        if (ageMillis > TimeUnit.DAYS.toMillis(Constants.LOCATION_RETRY_DAYS)) {
            fail(ticket, null, "$reason, retry window over")
        } else {
            debug("${ticket.summonsNumber}: pending, $reason")
        }
    }

    private fun datasetIdFor(ticket: TicketEntity): String? = try {
        FiscalYearDatasets.datasetIdFor(LocalDateTime.parse(ticket.issueDateTime).toLocalDate())
    } catch (_: Exception) {
        null
    }

    private fun debug(message: String) {
        if (BuildConfig.DEBUG) Log.d(TAG, message)
    }

    private companion object {
        const val TAG = "TicketLocation"
    }
}
