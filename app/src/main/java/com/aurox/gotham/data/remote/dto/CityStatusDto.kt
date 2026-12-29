package com.aurox.gotham.data.remote.dto

import com.squareup.moshi.Json
import com.squareup.moshi.JsonClass

/** 311's undocumented feed of today's alternate side, collection and school status. */
@JsonClass(generateAdapter = true)
data class CityStatusDto(
    val date: String?,
    val results: List<CityCalendarDto>?
)

@JsonClass(generateAdapter = true)
data class CityCalendarDto(
    @Json(name = "CalendarName") val name: String?,
    @Json(name = "CalendarDetailName") val detailName: String?,
    @Json(name = "CalendarDetailStatus") val detailStatus: String?
)
