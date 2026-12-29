package com.aurox.gotham.data.remote

import com.aurox.gotham.data.remote.dto.AlternateSideTicketDto
import com.aurox.gotham.data.remote.dto.SignDto
import retrofit2.http.GET
import retrofit2.http.Path
import retrofit2.http.Query

interface ParkingApi {
    @GET("nfid-uabd.json")
    suspend fun getSigns(
        @Query("\$where") whereClause: String,
        @Query("\$select") select: String =
            "on_street,from_street,to_street,side_of_street,sign_description,sign_x_coord,sign_y_coord",
        @Query("\$limit") limit: Int = 5000
    ): List<SignDto>

    @GET("{datasetId}.json")
    suspend fun getTickets(
        @Path("datasetId") datasetId: String,
        @Query("\$where") whereClause: String,
        @Query("\$select") select: String = "issue_date,violation_time",
        @Query("\$limit") limit: Int = 50000
    ): List<AlternateSideTicketDto>
}
