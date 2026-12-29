package com.aurox.gotham.domain.usecase.parking

import com.aurox.gotham.domain.model.AlternateSideRule
import com.aurox.gotham.domain.model.Block
import com.aurox.gotham.domain.model.BlockSide
import com.aurox.gotham.domain.model.GridPoint
import com.aurox.gotham.domain.model.ParkedSpot
import com.aurox.gotham.domain.model.ParkingAddress
import com.aurox.gotham.domain.parking.AlertScheduler
import com.aurox.gotham.domain.parking.StatePlane
import com.aurox.gotham.domain.repository.AddressRepository
import com.aurox.gotham.domain.repository.ParkedSpotRepository
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.mockk
import io.mockk.slot
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.io.IOException
import java.time.DayOfWeek
import java.time.LocalTime

class SaveSpotUseCaseTest {
    private val addresses = mockk<AddressRepository>()
    private val spots = mockk<ParkedSpotRepository>(relaxUnitFun = true)
    private val alerts = mockk<AlertScheduler>(relaxUnitFun = true)
    private val saveSpot = SaveSpotUseCase(FindSpotAddressUseCase(addresses), spots, alerts)

    private val side = BlockSide(
        "E",
        listOf(AlternateSideRule(setOf(DayOfWeek.MONDAY), LocalTime.of(8, 30), LocalTime.of(9, 0))),
        listOf(GridPoint(980659.0, 200214.0), GridPoint(980729.0, 200340.0))
    )
    private val block = Block("1 AVENUE", "EAST 10 STREET", "EAST 11 STREET", listOf(side), 0.0)

    private suspend fun save(): ParkedSpot {
        val saved = slot<ParkedSpot>()
        saveSpot(7, StatePlane.toLatLon(980690.0, 200280.0), block, side)
        coVerify { spots.save(capture(saved)) }
        coVerify { alerts.reschedule() }
        return saved.captured
    }

    @Test
    fun `takes the first address on the block's street`() = runTest {
        val match = ParkingAddress("110", "FIRST AVENUE", "Manhattan")
        coEvery { addresses.addressesAt(any()) } returns
            listOf(ParkingAddress("10", "EAST 11 STREET", "Manhattan"), match)
        assertEquals(match, save().address)
    }

    @Test
    fun `saves without an address rather than guess`() = runTest {
        coEvery { addresses.addressesAt(any()) } returns listOf(ParkingAddress("10", "EAST 11 STREET", "Manhattan"))
        assertNull(save().address)
    }

    @Test
    fun `a failing or hanging lookup does not lose the spot`() = runTest {
        coEvery { addresses.addressesAt(any()) } throws IOException()
        assertNull(save().address)
        coEvery { addresses.addressesAt(any()) } coAnswers { awaitCancellation() }
        saveSpot(8, StatePlane.toLatLon(980690.0, 200280.0), block, side)
        coVerify { spots.save(match { it.vehicleId == 8L && it.address == null }) }
    }
}
