package com.example.qibla

import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

object QiblaCalculator {
    const val KAABA_LATITUDE = 21.422487
    const val KAABA_LONGITUDE = 39.826206
    private const val EARTH_RADIUS_KM = 6371.0

    /**
     * Computes great-circle initial bearing (degrees clockwise from True North, [0, 360))
     * from [latitude], [longitude] to the Kaaba in Makkah.
     */
    fun calculateQiblaBearing(latitude: Double, longitude: Double): Double {
        val lat1 = Math.toRadians(latitude)
        val lat2 = Math.toRadians(KAABA_LATITUDE)
        val deltaLon = Math.toRadians(KAABA_LONGITUDE - longitude)

        val y = sin(deltaLon) * cos(lat2)
        val x = cos(lat1) * sin(lat2) - sin(lat1) * cos(lat2) * cos(deltaLon)
        val bearingRad = atan2(y, x)
        return (Math.toDegrees(bearingRad) + 360.0) % 360.0
    }

    /**
     * Computes great-circle distance in kilometers from [latitude], [longitude] to the Kaaba.
     */
    fun calculateDistanceKm(latitude: Double, longitude: Double): Double {
        val lat1 = Math.toRadians(latitude)
        val lat2 = Math.toRadians(KAABA_LATITUDE)
        val dLat = Math.toRadians(KAABA_LATITUDE - latitude)
        val dLon = Math.toRadians(KAABA_LONGITUDE - longitude)

        val a = sin(dLat / 2.0) * sin(dLat / 2.0) +
            cos(lat1) * cos(lat2) * sin(dLon / 2.0) * sin(dLon / 2.0)
        val c = 2.0 * atan2(sqrt(a), sqrt(1.0 - a))
        return EARTH_RADIUS_KM * c
    }

    fun normalizeAngle(angle: Float): Float {
        val mod = angle % 360f
        return if (mod < 0f) mod + 360f else mod
    }

    /**
     * Signed shortest angular difference in [-180f, 180f] from [from] to [to].
     */
    fun shortestAngleDelta(from: Float, to: Float): Float {
        val diff = ((to - from + 540f) % 360f) - 180f
        return if (diff < -180f) diff + 360f else diff
    }

    /**
     * Wrap-safe low-pass filter on compass azimuth angles.
     */
    fun smoothAngle(current: Float, target: Float, alpha: Float = 0.15f): Float {
        val clampedAlpha = alpha.coerceIn(0.01f, 1f)
        val delta = shortestAngleDelta(current, target)
        return normalizeAngle(current + delta * clampedAlpha)
    }

    fun isAlignedWithQibla(
        headingDegrees: Float,
        qiblaBearingDegrees: Float,
        toleranceDegrees: Float = 5f
    ): Boolean {
        return abs(shortestAngleDelta(headingDegrees, qiblaBearingDegrees)) <= toleranceDegrees
    }

    fun cardinalDirection(degrees: Double): String {
        val directions = arrayOf(
            "N", "NNE", "NE", "ENE",
            "E", "ESE", "SE", "SSE",
            "S", "SSW", "SW", "WSW",
            "W", "WNW", "NW", "NNW"
        )
        val normalized = ((degrees % 360.0) + 360.0) % 360.0
        val index = ((normalized + 11.25) / 22.5).toInt() % directions.size
        return directions[index]
    }
}

object CityCoordinateFallback {
    private val knownCities: Map<String, Pair<Double, Double>> = mapOf(
        "mumbai" to (19.0760 to 72.8777),
        "delhi" to (28.6139 to 77.2090),
        "new delhi" to (28.6139 to 77.2090),
        "hyderabad" to (17.3850 to 78.4867),
        "bengaluru" to (12.9716 to 77.5946),
        "bangalore" to (12.9716 to 77.5946),
        "kolkata" to (22.5726 to 88.3639),
        "chennai" to (13.0827 to 80.2707),
        "pune" to (18.5204 to 73.8567),
        "ahmedabad" to (23.0225 to 72.5714),
        "lucknow" to (26.8467 to 80.9462),
        "karachi" to (24.8607 to 67.0011),
        "lahore" to (31.5204 to 74.3587),
        "islamabad" to (33.6844 to 73.0479),
        "dhaka" to (23.8103 to 90.4125),
        "dubai" to (25.2048 to 55.2708),
        "abu dhabi" to (24.4539 to 54.3773),
        "riyadh" to (24.7136 to 46.6753),
        "jeddah" to (21.4858 to 39.1925),
        "madinah" to (24.5247 to 39.5692),
        "medina" to (24.5247 to 39.5692),
        "cairo" to (30.0444 to 31.2357),
        "istanbul" to (41.0082 to 28.9784),
        "london" to (51.5072 to -0.1276),
        "birmingham" to (52.4862 to -1.8904),
        "paris" to (48.8566 to 2.3522),
        "new york" to (40.7128 to -74.0060),
        "chicago" to (41.8781 to -87.6298),
        "los angeles" to (34.0522 to -118.2437),
        "toronto" to (43.6532 to -79.3832),
        "kuala lumpur" to (3.1390 to 101.6869),
        "jakarta" to (-6.2088 to 106.8456),
        "singapore" to (1.3521 to 103.8198),
        "sydney" to (-33.8688 to 151.2093),
        "melbourne" to (-37.8136 to 144.9631)
    )

    fun resolve(city: String): Pair<Double, Double> {
        val key = city.trim().lowercase()
        return knownCities[key] ?: (19.0760 to 72.8777) // Default to Mumbai
    }
}
