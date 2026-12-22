package com.aurox.gotham.data.remote.dto

import com.squareup.moshi.JsonClass

@JsonClass(generateAdapter = true)
data class GeoSearchResponse(
    val features: List<Feature> = emptyList()
) {
    @JsonClass(generateAdapter = true)
    data class Feature(val geometry: Geometry?)

    @JsonClass(generateAdapter = true)
    data class Geometry(val coordinates: List<Double> = emptyList())
}
