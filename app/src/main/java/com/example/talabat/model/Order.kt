package com.example.talabat.model

data class Location(
    val lat: Double = 0.0,
    val lng: Double = 0.0,
    val address: String = ""
)

data class Order(
    val id: String = "",
    val customerId: String = "",
    val driverId: String? = null,
    val driverLoc: Location? = null, // For Live Tracking
    val scheduledTime: Long? = null, // Timestamp for scheduled orders (null = ASAP)
    val pickup: Location = Location(),
    val dropoff: Location = Location(),
    val size: String = "Medium", // Small, Medium, Large
    val distanceKm: Double = 0.0,
    val cost: Double = 0.0,
    val status: String = "Pending", // Pending, Accepted, PickedUp, Delivered
    val paymentMethod: String = "Cash", // Cash, Card
    val isPaid: Boolean = false,
    val timestamp: Long = System.currentTimeMillis()
)
