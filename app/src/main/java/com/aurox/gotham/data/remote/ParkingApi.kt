package com.aurox.gotham.data.remote

import com.aurox.gotham.data.remote.dto.AlternateSideTicketDto
import com.aurox.gotham.data.remote.dto.CleaningSignDto
import retrofit2.http.GET
import retrofit2.http.Path
import retrofit2.http.Query

interface ParkingApi {
    @GET("nfid-uabd.json")
    suspend fun getCleaningSigns(
        @Query("\$where") whereClause: String,
        @Query("\$limit") limit: Int = 2000
    ): List<CleaningSignDto>

    @GET("{datasetId}.json")
    suspend fun getTickets(
        @Path("datasetId") datasetId: String,
        @Query("\$where") whereClause: String,
        @Query("\$select") select: String = "issue_date,violation_time",
        @Query("\$limit") limit: Int = 50000
    ): List<AlternateSideTicketDto>
}
