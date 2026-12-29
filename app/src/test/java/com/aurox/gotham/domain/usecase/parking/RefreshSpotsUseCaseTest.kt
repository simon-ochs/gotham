package com.aurox.gotham.domain.usecase.parking

import com.aurox.gotham.domain.model.AlternateSideRule
import com.aurox.gotham.domain.model.Block
import com.aurox.gotham.domain.model.BlockSide
import com.aurox.gotham.domain.model.ParkingAddress
import com.aurox.gotham.domain.parking.AlertScheduler
import com.aurox.gotham.domain.parking.ParkingNotifier
import com.aurox.gotham.domain.repository.ParkedSpotRepository
import com.aurox.gotham.domain.repository.SignRepository
import com.aurox.gotham.domain.repository.SuspensionRepository
import com.aurox.gotham.testutil.createSpot
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.IOException
import java.time.DayOfWeek.MONDAY
import java.time.LocalTime

class RefreshSpotsUseCaseTest {
    private val rule = AlternateSideRule(setOf(MONDAY), LocalTime.of(8, 30), LocalTime.of(9, 0))
    private val changed = rule.copy(end = LocalTime.of(10, 0))
    private val spot = createSpot(1, rule)
    private val spots = mockk<ParkedSpotRepository>(relaxUnitFun = true) {
        every { spots } returns flowOf(listOf(spot))
        coEvery { saveRules(any()) } returns true
    }
    private val signs = mockk<SignRepository>()
    private val findAddress = mockk<FindSpotAddressUseCase> { coEvery { this@mockk(any(), any(), any()) } returns null }
    private val history = mockk<RefreshTicketHistoryUseCase>(relaxUnitFun = true)
    private val suspensions = mockk<SuspensionRepository>(relaxUnitFun = true)
    private val check = mockk<CheckSameDaySuspensionUseCase>(relaxUnitFun = true)
    private val notifier = mockk<ParkingNotifier>(relaxUnitFun = true)
    private val alerts = mockk<AlertScheduler>(relaxUnitFun = true)
    private val refresh = RefreshSpotsUseCase(spots, signs, findAddress, history, suspensions, check, notifier, alerts)

    private fun list(vararg rules: AlternateSideRule) = coEvery { signs.nearbyBlocks(any()) } returns listOf(
        Block("1 AVENUE", "EAST 11 STREET", "EAST 10 STREET", listOf(BlockSide("E", rules.toList(), emptyList())), 0.0)
    )

    @Test
    fun `saves changed hours and says so, even with the cross streets swapped`() = runTest {
        list(changed)
        assertTrue(refresh())
        coVerify { spots.saveRules(match { it.blockFace.rules == listOf(changed) }) }
        coVerify { notifier.hoursChanged(match { it.blockFace.rules == listOf(changed) }) }
        coVerify { alerts.reschedule() }
    }

    @Test
    fun `keeps the saved hours when nothing changed or no signs are listed`() = runTest {
        list(rule)
        refresh()
        list()
        refresh()
        coEvery { signs.nearbyBlocks(any()) } returns emptyList()
        refresh()
        coVerify(exactly = 0) { spots.saveRules(any()) }
        coVerify(exactly = 0) { notifier.hoursChanged(any()) }
    }

    @Test
    fun `stays quiet if the spot moved meanwhile`() = runTest {
        list(changed)
        coEvery { spots.saveRules(any()) } returns false
        refresh()
        coVerify(exactly = 0) { notifier.hoursChanged(any()) }
    }

    @Test
    fun `fills in a missing address`() = runTest {
        val address = ParkingAddress("110", "1 AVENUE", "Manhattan")
        list(rule)
        coEvery { findAddress(any(), any(), any()) } returns address
        refresh()
        coVerify { spots.saveAddress(spot, address) }
    }

    @Test
    fun `a failed download still refreshes the rest`() = runTest {
        coEvery { signs.nearbyBlocks(any()) } throws IOException()
        assertFalse(refresh())
        coVerify { history(spot) }
        coVerify { check() }
        coVerify { alerts.reschedule() }
    }
}
