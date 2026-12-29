package com.aurox.gotham.data.remote

import com.aurox.gotham.data.remote.dto.GeoSearchResponse
import retrofit2.http.GET
import retrofit2.http.Query

interface GeoSearchApi {
    @GET("search")
    suspend fun search(
        @Query("text") text: String,
        @Query("size") size: Int = 1
    ): GeoSearchResponse

    @GET("reverse")
    suspend fun reverse(
        @Query("point.lat") latitude: Double,
        @Query("point.lon") longitude: Double,
        @Query("size") size: Int = 1
    ): GeoSearchResponse
}
