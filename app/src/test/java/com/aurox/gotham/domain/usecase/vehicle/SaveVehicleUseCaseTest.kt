package com.aurox.gotham.domain.usecase.vehicle

import com.aurox.gotham.domain.model.UsState
import com.aurox.gotham.domain.model.Vehicle
import com.aurox.gotham.domain.repository.TicketRepository
import com.aurox.gotham.domain.repository.VehicleRepository
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertTrue
import org.junit.Test

class SaveVehicleUseCaseTest {
    private val vehicles = mockk<VehicleRepository>(relaxUnitFun = true)
    private val tickets = mockk<TicketRepository>(relaxUnitFun = true)
    private val save = SaveVehicleUseCase(vehicles, tickets)

    private fun saved(vehicle: Vehicle?) = every { vehicles.vehicle } returns flowOf(vehicle)

    @Test
    fun `saves a first vehicle with a tidied plate`() = runTest {
        saved(null)
        save(" abc1234 ", UsState.NY)
        coVerify { vehicles.save(Vehicle("ABC1234", UsState.NY)) }
        coVerify(exactly = 0) { tickets.deleteAllTickets() }
    }

    @Test
    fun `refuses a blank plate`() = runTest {
        saved(null)
        assertTrue(runCatching { save("  ", UsState.NY) }.exceptionOrNull() is IllegalArgumentException)
        coVerify(exactly = 0) { vehicles.save(any()) }
    }

    @Test
    fun `a new plate or state drops the old plate's tickets`() = runTest {
        saved(Vehicle("ABC1234", UsState.NY))
        save("XYZ9876", UsState.NY)
        save("ABC1234", UsState.NJ)
        coVerify(exactly = 2) { tickets.deleteAllTickets() }
    }

    @Test
    fun `saving without changes keeps the tickets`() = runTest {
        saved(Vehicle("ABC1234", UsState.NY))
        save("abc1234", UsState.NY)
        coVerify(exactly = 0) { tickets.deleteAllTickets() }
    }
}
