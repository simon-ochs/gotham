package com.aurox.gotham.domain.parking

import com.aurox.gotham.domain.model.Coordinates
import kotlin.math.PI
import kotlin.math.atan
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.ln
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.math.tan

/** WGS84 to New York Long Island state plane feet (EPSG:2263), the grid DOT signs use. */
object StatePlane {
    private const val A = 6378137.0
    private val E = sqrt(0.00669438002290)
    private const val US_FOOT = 1200.0 / 3937.0
    private const val FALSE_EASTING = 300000.0

    private fun rad(degrees: Double) = degrees * PI / 180
    private fun m(phi: Double) = cos(phi) / sqrt(1 - (E * sin(phi)).pow(2))
    private fun t(phi: Double) =
        tan(PI / 4 - phi / 2) / ((1 - E * sin(phi)) / (1 + E * sin(phi))).pow(E / 2)

    private val phi1 = rad(40 + 40.0 / 60)
    private val phi2 = rad(41 + 2.0 / 60)
    private val n = (ln(m(phi1)) - ln(m(phi2))) / (ln(t(phi1)) - ln(t(phi2)))
    private val f = m(phi1) / (n * t(phi1).pow(n))
    private val rho0 = A * f * t(rad(40 + 10.0 / 60)).pow(n)

    fun fromLatLon(latitude: Double, longitude: Double): Pair<Double, Double> {
        val rho = A * f * t(rad(latitude)).pow(n)
        val theta = n * rad(longitude + 74.0)
        return (FALSE_EASTING + rho * sin(theta)) / US_FOOT to (rho0 - rho * cos(theta)) / US_FOOT
    }

    fun toLatLon(x: Double, y: Double): Coordinates {
        val east = x * US_FOOT - FALSE_EASTING
        val north = rho0 - y * US_FOOT
        val t = (hypot(east, north) / (A * f)).pow(1 / n)
        var phi = PI / 2 - 2 * atan(t)
        repeat(6) { phi = PI / 2 - 2 * atan(t * ((1 - E * sin(phi)) / (1 + E * sin(phi))).pow(E / 2)) }
        return Coordinates(phi * 180 / PI, atan2(east, north) / n * 180 / PI - 74.0)
    }
}
