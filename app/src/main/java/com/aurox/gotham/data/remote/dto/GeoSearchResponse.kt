package com.aurox.gotham.data.remote.dto

import com.squareup.moshi.JsonClass

@JsonClass(generateAdapter = true)
data class GeoSearchResponse(
    val features: List<Feature> = emptyList()
) {
    @JsonClass(generateAdapter = true)
    data class Feature(val geometry: Geometry?, val properties: Properties? = null)

    @JsonClass(generateAdapter = true)
    data class Properties(val housenumber: String?, val street: String?, val borough: String?)

    @JsonClass(generateAdapter = true)
    data class Geometry(val coordinates: List<Double> = emptyList())
}
