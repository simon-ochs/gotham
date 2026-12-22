package com.aurox.gotham.data.remote

import com.aurox.gotham.data.remote.dto.TicketDto
import com.aurox.gotham.data.remote.dto.ViolationAddressDto
import retrofit2.http.GET
import retrofit2.http.Path
import retrofit2.http.Query

interface NycOpenDataApi {
    @GET("nc67-uf89.json")
    suspend fun getTickets(
        @Query("\$where") whereClause: String,
        @Query("\$limit") limit: Int = 1000,
        @Query("\$offset") offset: Int = 0,
        @Query("\$order") order: String = "issue_date DESC"
    ): List<TicketDto>

    @GET("{datasetId}.json")
    suspend fun getViolationAddresses(
        @Path("datasetId") datasetId: String,
        @Query("\$select") select: String = "summons_number,violation_county,house_number,street_name",
        @Query("\$where") whereClause: String,
        @Query("\$limit") limit: Int = 1000
    ): List<ViolationAddressDto>

    companion object {
        const val BASE_URL = "https://data.cityofnewyork.us/resource/"

        fun buildWhereClause(plate: String, state: String): String {
            val normalizedPlate = plate.uppercase().trim()
            val normalizedState = state.uppercase().trim()
            return "plate='$normalizedPlate' AND state='$normalizedState'"
        }

        fun buildSummonsInClause(summonsNumbers: List<String>): String =
            "summons_number in (" + summonsNumbers.joinToString(",") { "'${it.trim()}'" } + ")"

        fun buildWhereClauseForMultiplePlates(plates: List<Pair<String, String>>): String {
            if (plates.isEmpty()) return ""

            val conditions = plates.map { (plate, state) ->
                val normalizedPlate = plate.uppercase().trim()
                val normalizedState = state.uppercase().trim()
                "(plate='$normalizedPlate' AND state='$normalizedState')"
            }

            return conditions.joinToString(" OR ")
        }
    }
}
