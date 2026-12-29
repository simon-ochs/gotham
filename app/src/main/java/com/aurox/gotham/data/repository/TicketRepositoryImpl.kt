package com.aurox.gotham.data.repository

import com.aurox.gotham.data.local.dao.TicketDao
import com.aurox.gotham.data.local.dao.DeadlineReminderEventDao
import com.aurox.gotham.data.local.entity.DeadlineReminderEventEntity
import com.aurox.gotham.data.remote.NycOpenDataApi
import com.aurox.gotham.data.repository.mapper.toDomain
import com.aurox.gotham.data.repository.mapper.toDomainList
import com.aurox.gotham.data.repository.mapper.toEntityList
import com.aurox.gotham.domain.model.Ticket
import com.aurox.gotham.domain.model.Vehicle
import com.aurox.gotham.domain.repository.TicketRepository
import com.aurox.gotham.domain.util.NetworkError
import com.aurox.gotham.domain.util.Result
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import retrofit2.HttpException
import java.io.IOException
import java.net.SocketTimeoutException
import java.time.LocalDate
import java.time.LocalDateTime
import com.aurox.gotham.util.Constants.PAYABLE_TICKET_AGE_DAYS
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class TicketRepositoryImpl @Inject constructor(
    private val ticketDao: TicketDao,
    private val deadlineReminderEventDao: DeadlineReminderEventDao,
    private val api: NycOpenDataApi
) : TicketRepository {

    override fun getAllTickets(): Flow<List<Ticket>> {
        return ticketDao.getAllTickets()
            .map { it.toDomainList() }
    }

    override fun getTicketsByVehicleId(vehicleId: Long): Flow<List<Ticket>> {
        return ticketDao.getTicketsByVehicleId(vehicleId)
            .map { it.toDomainList() }
    }

    override suspend fun getTicketBySummonsNumber(summonsNumber: String): Ticket? {
        return ticketDao.getTicketBySummonsNumber(summonsNumber)?.toDomain()
    }

    override fun observeTicketBySummonsNumber(summonsNumber: String): Flow<Ticket?> {
        return ticketDao.observeTicketBySummonsNumber(summonsNumber)
            .map { it?.toDomain() }
    }

    override fun getNewTickets(thresholdDate: LocalDateTime): Flow<List<Ticket>> {
        return ticketDao.getNewTickets(thresholdDate.toString())
            .map { it.toDomainList() }
    }

    override fun getNewTicketCount(thresholdDate: LocalDateTime): Flow<Int> {
        return ticketDao.getNewTicketCount(thresholdDate.toString())
    }

    override suspend fun markTicketAsSeen(summonsNumber: String) {
        ticketDao.markTicketAsSeen(summonsNumber)
    }

    override suspend fun markAllTicketsAsSeen() {
        ticketDao.markAllTicketsAsSeen()
    }

    override suspend fun deleteTicketsForVehicle(vehicleId: Long) {
        ticketDao.deleteTicketsByVehicleId(vehicleId)
    }

    override suspend fun fetchTicketsForVehicle(vehicle: Vehicle): Result<List<Ticket>> {
        return try {
            val whereClause = NycOpenDataApi.buildWhereClause(
                vehicle.licensePlate,
                vehicle.state.code
            )

            val ticketDtos = api.getTickets(whereClause = whereClause)
            val tickets = ticketDtos.toEntityList(vehicle.id).map { it.toDomain() }

            Result.Success(tickets)
        } catch (e: IOException) {
            Result.Error(NetworkError.NoInternet, e.message)
        } catch (e: SocketTimeoutException) {
            Result.Error(NetworkError.Timeout, e.message)
        } catch (e: HttpException) {
            val error = when (e.code()) {
                429 -> NetworkError.RateLimit
                401, 403 -> NetworkError.Unauthorized
                404 -> NetworkError.NotFound
                in 500..599 -> NetworkError.ServerError
                else -> NetworkError.Unknown(e.code())
            }
            Result.Error(error, e.message())
        } catch (e: Exception) {
            Result.Error(NetworkError.Unknown(), e.message)
        }
    }

    override suspend fun syncTicketsForVehicle(vehicle: Vehicle): Result<List<Ticket>> {
        return try {
            val whereClause = NycOpenDataApi.buildWhereClause(
                vehicle.licensePlate,
                vehicle.state.code
            )

            val ticketDtos = api.getTickets(whereClause = whereClause)

            val existingSummonsNumbers = ticketDao.getSummonsNumbersByVehicle(vehicle.id).toSet()

            val ticketEntities = ticketDtos.toEntityList(vehicle.id)

            val newTickets = mutableListOf<Ticket>()

            ticketEntities.forEach { ticketEntity ->
                if (ticketEntity.summonsNumber !in existingSummonsNumbers) {
                    val rowId = ticketDao.insertTicket(ticketEntity)
                    if (rowId > 0) {
                        newTickets.add(ticketEntity.toDomain())
                    }
                } else {
                    val existingTicket = ticketDao.getTicketBySummonsNumber(ticketEntity.summonsNumber)
                    if (existingTicket != null) {
                        val sourcePaid = ticketEntity.amountDue <= 0.0
                        val updatedTicket = ticketEntity.copy(
                            isNew = existingTicket.isNew,
                            isPaidOverride = if (sourcePaid) false else existingTicket.isPaidOverride,
                            paidOverrideAt = if (sourcePaid) null else existingTicket.paidOverrideAt,
                            firstSeenAt = existingTicket.firstSeenAt,
                            address = existingTicket.address,
                            latitude = existingTicket.latitude,
                            longitude = existingTicket.longitude,
                            locationStatus = existingTicket.locationStatus
                        )
                        ticketDao.updateTicket(updatedTicket)
                    }
                }
            }

            Result.Success(newTickets)
        } catch (e: IOException) {
            Result.Error(NetworkError.NoInternet, e.message)
        } catch (e: SocketTimeoutException) {
            Result.Error(NetworkError.Timeout, e.message)
        } catch (e: HttpException) {
            val error = when (e.code()) {
                429 -> NetworkError.RateLimit
                401, 403 -> NetworkError.Unauthorized
                404 -> NetworkError.NotFound
                in 500..599 -> NetworkError.ServerError
                else -> NetworkError.Unknown(e.code())
            }
            Result.Error(error, e.message())
        } catch (e: Exception) {
            Result.Error(NetworkError.Unknown(), e.message)
        }
    }

    override suspend fun checkForNewTickets(vehicles: List<Vehicle>): Result<List<Ticket>> {
        return try {
            val allNewTickets = mutableListOf<Ticket>()

            vehicles.forEach { vehicle ->
                when (val result = syncTicketsForVehicle(vehicle)) {
                    is Result.Success -> allNewTickets.addAll(result.data)
                    is Result.Error -> {
                        if (result.error is NetworkError.RateLimit) {
                            return result
                        }
                    }
                    is Result.Loading -> { }
                }
            }

            Result.Success(allNewTickets)
        } catch (e: Exception) {
            Result.Error(NetworkError.Unknown(), e.message)
        }
    }

    override suspend fun getUnpaidReminderTicketCount(): Int {
        val threshold = LocalDateTime.now().minusDays(PAYABLE_TICKET_AGE_DAYS).toString()
        return ticketDao.getUnpaidReminderTicketCount(threshold)
    }

    override suspend fun getUnpaidReminderTicketTotal(): Double {
        val threshold = LocalDateTime.now().minusDays(PAYABLE_TICKET_AGE_DAYS).toString()
        return ticketDao.getUnpaidReminderTicketTotal(threshold) ?: 0.0
    }

    override suspend fun setTicketPaidOverride(summonsNumber: String, isEnabled: Boolean) {
        ticketDao.updatePaidOverride(
            summonsNumber = summonsNumber,
            isPaidOverride = isEnabled,
            paidOverrideAt = if (isEnabled) System.currentTimeMillis() else null
        )
    }

    override suspend fun getDeadlineReminderCandidates(today: LocalDate): List<Ticket> {
        val threshold = today.minusDays(30).atStartOfDay().toString()
        val upperBound = today.atTime(23, 59).toString()
        return ticketDao.getDeadlineReminderCandidates(threshold, upperBound).toDomainList()
    }

    override suspend fun hasDeadlineReminderEvent(summonsNumber: String, milestoneDay: Int): Boolean {
        return deadlineReminderEventDao.hasEvent(summonsNumber, milestoneDay)
    }

    override suspend fun recordDeadlineReminderEvent(summonsNumber: String, milestoneDay: Int, sentAt: Long) {
        deadlineReminderEventDao.insertEvent(
            DeadlineReminderEventEntity(
                summonsNumber = summonsNumber,
                milestoneDay = milestoneDay,
                sentAt = sentAt
            )
        )
    }
}
