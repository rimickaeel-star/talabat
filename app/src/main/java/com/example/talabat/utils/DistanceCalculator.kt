package com.example.talabat.utils

import kotlin.math.*

object DistanceCalculator {
    private const val EARTH_RADIUS_KM = 6371.0

    fun calculateDistance(lat1: Double, lon1: Double, lat2: Double, lon2: Double): Double {
        val dLat = Math.toRadians(lat2 - lat1)
        val dLon = Math.toRadians(lon2 - lon1)
        val a = sin(dLat / 2).pow(2) +
                cos(Math.toRadians(lat1)) * cos(Math.toRadians(lat2)) *
                sin(dLon / 2).pow(2)
        val c = 2 * atan2(sqrt(a), sqrt(1 - a))
        return EARTH_RADIUS_KM * c
    }

    fun calculateCost(distanceKm: Double, size: String): Double {
        val baseRate = 5.0 // Base currency unit
        val perKmRate = 2.0
        val sizeMultiplier = when (size) {
            "Small" -> 1.0
            "Medium" -> 1.5
            "Large" -> 2.0
            else -> 1.0
        }
        return (baseRate + (distanceKm * perKmRate)) * sizeMultiplier
    }
}
