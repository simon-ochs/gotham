package com.aurox.gotham.data.remote.dto

import com.squareup.moshi.Json
import com.squareup.moshi.JsonClass

@JsonClass(generateAdapter = true)
data class ViolationAddressDto(
    @Json(name = "summons_number")
    val summonsNumber: String,

    @Json(name = "violation_county")
    val county: String?,

    @Json(name = "house_number")
    val houseNumber: String?,

    @Json(name = "street_name")
    val streetName: String?
)
