package com.aurox.gotham.data.remote.dto

import com.squareup.moshi.Json
import com.squareup.moshi.JsonClass

@JsonClass(generateAdapter = true)
data class AlternateSideSignDto(
    @Json(name = "on_street") val onStreet: String?,
    @Json(name = "from_street") val fromStreet: String?,
    @Json(name = "to_street") val toStreet: String?,
    @Json(name = "side_of_street") val side: String?,
    @Json(name = "sign_description") val description: String?,
    @Json(name = "sign_x_coord") val x: String?,
    @Json(name = "sign_y_coord") val y: String?
)

@JsonClass(generateAdapter = true)
data class AlternateSideTicketDto(
    @Json(name = "issue_date") val issueDate: String?,
    @Json(name = "violation_time") val violationTime: String?
)
