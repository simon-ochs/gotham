package com.aurox.gotham.data.repository

import com.aurox.gotham.data.local.dao.TicketDao
import com.aurox.gotham.data.local.entity.TicketEntity
import com.aurox.gotham.data.remote.GeoSearchApi
import com.aurox.gotham.data.remote.NycOpenDataApi
import com.aurox.gotham.data.remote.dto.GeoSearchResponse
import com.aurox.gotham.data.remote.dto.ViolationAddressDto
import io.mockk.coEvery
import io.mockk.coJustRun
import io.mockk.coVerify
import io.mockk.mockk
import kotlinx.coroutines.test.runTest
import org.junit.Before
import org.junit.Test
import java.io.IOException
import java.util.concurrent.TimeUnit

class TicketLocationRepositoryImplTest {

    private lateinit var ticketDao: TicketDao
    private lateinit var openDataApi: NycOpenDataApi
    private lateinit var geoSearchApi: GeoSearchApi
    private lateinit var repository: TicketLocationRepositoryImpl

    @Before
    fun setup() {
        ticketDao = mockk()
        openDataApi = mockk()
        geoSearchApi = mockk()
        coJustRun { ticketDao.updateLocation(any(), any(), any(), any(), any()) }
        repository = TicketLocationRepositoryImpl(ticketDao, openDataApi, geoSearchApi)
    }

    @Test
    fun `resolves ticket with geocoded coordinates`() = runTest {
        pending(ticket())
        coEvery { openDataApi.getViolationAddresses(any(), any(), any(), any()) } returns listOf(
            row(houseNumber = "123", street = "EAST 81 STREET", county = "NY")
        )
        coEvery { geoSearchApi.search("123 E 81 St, Manhattan", any()) } returns geo(-73.9, 40.7)

        repository.enrichPendingTickets()

        coVerify { ticketDao.updateLocation(SUMMONS, "123 E 81 St, Manhattan", 40.7, -73.9, "RESOLVED") }
    }

    @Test
    fun `queries the dataset for the ticket fiscal year`() = runTest {
        pending(ticket(issueDateTime = "2026-08-01T10:00"))
        coEvery { openDataApi.getViolationAddresses(any(), any(), any(), any()) } returns emptyList()

        repository.enrichPendingTickets()

        coVerify { openDataApi.getViolationAddresses("pvqr-7yc4", any(), "summons_number in ('$SUMMONS')", any()) }
    }

    @Test
    fun `unpublished recent ticket stays pending`() = runTest {
        pending(ticket())
        coEvery { openDataApi.getViolationAddresses(any(), any(), any(), any()) } returns emptyList()

        repository.enrichPendingTickets()

        coVerify(exactly = 0) { ticketDao.updateLocation(any(), any(), any(), any(), any()) }
    }

    @Test
    fun `unpublished ticket fails after retry window`() = runTest {
        pending(ticket(firstSeenAt = daysAgo(15)))
        coEvery { openDataApi.getViolationAddresses(any(), any(), any(), any()) } returns emptyList()

        repository.enrichPendingTickets()

        coVerify { ticketDao.updateLocation(SUMMONS, null, null, null, "FAILED") }
    }

    @Test
    fun `unknown fiscal year makes no request and stays pending`() = runTest {
        pending(ticket(issueDateTime = "2020-01-01T10:00"))

        repository.enrichPendingTickets()

        coVerify(exactly = 0) { openDataApi.getViolationAddresses(any(), any(), any(), any()) }
        coVerify(exactly = 0) { ticketDao.updateLocation(any(), any(), any(), any(), any()) }
    }

    @Test
    fun `unknown fiscal year fails after retry window`() = runTest {
        pending(ticket(issueDateTime = "2020-01-01T10:00", firstSeenAt = daysAgo(15)))

        repository.enrichPendingTickets()

        coVerify { ticketDao.updateLocation(SUMMONS, null, null, null, "FAILED") }
    }

    @Test
    fun `camera ticket without house number fails without geocoding`() = runTest {
        pending(ticket())
        coEvery { openDataApi.getViolationAddresses(any(), any(), any(), any()) } returns listOf(
            row(houseNumber = null, street = "NB MILL AVE @ AVE U", county = "K")
        )

        repository.enrichPendingTickets()

        coVerify { ticketDao.updateLocation(SUMMONS, "NB MILL AVE @ AVE U", null, null, "FAILED") }
        coVerify(exactly = 0) { geoSearchApi.search(any(), any()) }
    }

    @Test
    fun `unknown borough fails without geocoding`() = runTest {
        pending(ticket())
        coEvery { openDataApi.getViolationAddresses(any(), any(), any(), any()) } returns listOf(
            row(houseNumber = "701", street = "ST NICHOLAS AVE", county = null)
        )

        repository.enrichPendingTickets()

        coVerify { ticketDao.updateLocation(SUMMONS, "ST NICHOLAS AVE", null, null, "FAILED") }
        coVerify(exactly = 0) { geoSearchApi.search(any(), any()) }
    }

    @Test
    fun `empty geocode result fails`() = runTest {
        pending(ticket())
        coEvery { openDataApi.getViolationAddresses(any(), any(), any(), any()) } returns listOf(row())
        coEvery { geoSearchApi.search(any(), any()) } returns GeoSearchResponse(emptyList())

        repository.enrichPendingTickets()

        coVerify { ticketDao.updateLocation(SUMMONS, "123 Main St, Manhattan", null, null, "FAILED") }
    }

    @Test
    fun `geocode network error leaves ticket pending`() = runTest {
        pending(ticket())
        coEvery { openDataApi.getViolationAddresses(any(), any(), any(), any()) } returns listOf(row())
        coEvery { geoSearchApi.search(any(), any()) } throws IOException("offline")

        repository.enrichPendingTickets()

        coVerify(exactly = 0) { ticketDao.updateLocation(any(), any(), any(), any(), any()) }
    }

    @Test
    fun `address lookup error leaves tickets pending`() = runTest {
        pending(ticket(firstSeenAt = daysAgo(30)))
        coEvery { openDataApi.getViolationAddresses(any(), any(), any(), any()) } throws IOException("offline")

        repository.enrichPendingTickets()

        coVerify(exactly = 0) { ticketDao.updateLocation(any(), any(), any(), any(), any()) }
    }

    private fun pending(vararg tickets: TicketEntity) {
        coEvery { ticketDao.getTicketsPendingLocation() } returns tickets.toList()
    }

    private fun daysAgo(days: Long) = System.currentTimeMillis() - TimeUnit.DAYS.toMillis(days)

    private fun row(
        houseNumber: String? = "123",
        street: String? = "MAIN ST",
        county: String? = "NY"
    ) = ViolationAddressDto(SUMMONS, county, houseNumber, street)

    private fun geo(lon: Double, lat: Double) = GeoSearchResponse(
        listOf(GeoSearchResponse.Feature(GeoSearchResponse.Geometry(listOf(lon, lat))))
    )

    private fun ticket(
        issueDateTime: String = "2026-01-15T14:30",
        firstSeenAt: Long = System.currentTimeMillis()
    ) = TicketEntity(
        summonsNumber = SUMMONS,
        vehicleId = 1L,
        plate = "ABC1234",
        state = "NY",
        licenseType = "PAS",
        issueDateTime = issueDateTime,
        violation = "NO PARKING",
        violationLocation = null,
        fineAmount = 65.0,
        amountDue = 65.0,
        adjudicationStatus = null,
        penaltyAmount = null,
        interestAmount = null,
        paymentAmount = null,
        firstSeenAt = firstSeenAt
    )

    private companion object {
        const val SUMMONS = "1234567890"
    }
}
