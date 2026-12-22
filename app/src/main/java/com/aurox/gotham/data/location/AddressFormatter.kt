package com.aurox.gotham.data.location

import java.util.Locale

object AddressFormatter {
    private val DIRECTIONS = mapOf(
        "EAST" to "E", "WEST" to "W", "NORTH" to "N", "SOUTH" to "S"
    )
    private val SUFFIXES = mapOf(
        "STREET" to "St", "AVENUE" to "Ave", "ROAD" to "Rd", "PLACE" to "Pl",
        "BOULEVARD" to "Blvd", "DRIVE" to "Dr", "LANE" to "Ln", "COURT" to "Ct",
        "PARKWAY" to "Pkwy", "TERRACE" to "Ter", "HIGHWAY" to "Hwy",
        "ST" to "St", "AVE" to "Ave", "RD" to "Rd", "PL" to "Pl", "BLVD" to "Blvd",
        "DR" to "Dr", "LN" to "Ln", "CT" to "Ct", "PKWY" to "Pkwy", "BL" to "Blvd"
    )

    fun normalizeStreet(raw: String): String {
        val tokens = raw.trim().split(Regex("\\s+")).filter { it.isNotEmpty() }
        if (tokens.isEmpty()) return ""
        return tokens.mapIndexed { index, token ->
            val upper = token.uppercase(Locale.US)
            when {
                index == 0 && tokens.size > 1 && upper in DIRECTIONS -> DIRECTIONS.getValue(upper)
                index == tokens.lastIndex && index > 0 && upper in SUFFIXES -> SUFFIXES.getValue(upper)
                upper.length == 1 || upper.firstOrNull()?.isDigit() == true -> upper.lowercaseOrdinal()
                else -> upper.lowercase(Locale.US).replaceFirstChar { it.titlecase(Locale.US) }
            }
        }.joinToString(" ")
    }

    fun boroughFor(county: String?): String? = when (county?.trim()?.uppercase(Locale.US)) {
        "NY", "MN", "NEW YORK", "MANHATTAN" -> "Manhattan"
        "BX", "BRONX" -> "Bronx"
        "K", "BK", "KINGS", "BROOKLYN" -> "Brooklyn"
        "Q", "QN", "QNS", "QUEENS" -> "Queens"
        "R", "ST", "RICH", "RICHMOND", "STATEN ISLAND" -> "Staten Island"
        else -> null
    }

    private fun String.lowercaseOrdinal(): String =
        if (length > 1 && first().isDigit()) lowercase(Locale.US) else this
}
