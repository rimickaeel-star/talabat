package com.example.talabat.data

import com.example.talabat.model.Order
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.ListenerRegistration
import com.example.talabat.model.Location
import com.google.android.gms.maps.model.LatLng

class OrderRepository {
    private val db = FirebaseFirestore.getInstance()
    
    fun createOrder(order: Order, onSuccess: () -> Unit, onFailure: (Exception) -> Unit) {
        val orderMap = hashMapOf(
            "id" to order.id,
            "customerId" to order.customerId,
            "status" to order.status,
            "cost" to order.cost,
            "distanceKm" to order.distanceKm,
            "pickup" to mapOf(
                "lat" to order.pickup.lat,
                "lng" to order.pickup.lng,
                "address" to order.pickup.address
            ),
            "dropoff" to mapOf(
                "lat" to order.dropoff.lat,
                "lng" to order.dropoff.lng,
                "address" to order.dropoff.address
            ),
            "size" to order.size,
            "paymentMethod" to order.paymentMethod,
            "isPaid" to order.isPaid,
            "timestamp" to order.timestamp,
            "scheduledTime" to order.scheduledTime,
            "driverId" to null,
            // New: Driver Location
            "driverLoc" to null 
        )

        db.collection("orders").document(order.id)
            .set(orderMap)
            .addOnSuccessListener { onSuccess() }
            .addOnFailureListener { onFailure(it) }
    }

    // ... (Existing getAvailableOrders, getDriverOrders, acceptOrder, updateStatus)

    fun getAvailableOrders(onOrdersUpdate: (List<Order>) -> Unit, onError: (Exception) -> Unit): ListenerRegistration {
        return db.collection("orders")
            .whereEqualTo("status", "Pending")
            .addSnapshotListener { snapshot, e ->
                if (e != null) { onError(e); return@addSnapshotListener }
                val orders = snapshot?.documents?.mapNotNull { doc -> parseOrder(doc) } ?: emptyList()
                onOrdersUpdate(orders)
            }
    }

    fun getDriverOrders(driverId: String, onOrdersUpdate: (List<Order>) -> Unit, onError: (Exception) -> Unit): ListenerRegistration {
        return db.collection("orders")
            .whereEqualTo("driverId", driverId)
            .addSnapshotListener { snapshot, e ->
                if (e != null) { onError(e); return@addSnapshotListener }
                val orders = snapshot?.documents?.mapNotNull { doc -> parseOrder(doc) } ?: emptyList()
                onOrdersUpdate(orders)
            }
    }

    fun acceptOrder(orderId: String, driverId: String, onSuccess: () -> Unit, onFailure: (Exception) -> Unit) {
        db.collection("orders").document(orderId)
            .update(mapOf(
                "status" to "Accepted",
                "driverId" to driverId
            ))
            .addOnSuccessListener { onSuccess() }
            .addOnFailureListener { onFailure(it) }
    }

    fun updateStatus(orderId: String, newStatus: String, onSuccess: () -> Unit, onFailure: (Exception) -> Unit) {
        db.collection("orders").document(orderId)
            .update("status", newStatus)
            .addOnSuccessListener { onSuccess() }
            .addOnFailureListener { onFailure(it) }
    }

    // --- NEW: Live Tracking Methods ---

    // For Driver: Update current location
    fun updateDriverLocation(orderId: String, lat: Double, lng: Double) {
        db.collection("orders").document(orderId)
            .update("driverLoc", mapOf("lat" to lat, "lng" to lng))
    }

    // For Customer: Listen to specific order for driver location
    fun getOrderUpdates(orderId: String, onOrderUpdate: (Order) -> Unit): ListenerRegistration {
         return db.collection("orders").document(orderId)
            .addSnapshotListener { snapshot, e ->
                if (e != null) return@addSnapshotListener
                if (snapshot != null && snapshot.exists()) {
                    val order = parseOrder(snapshot)
                    if (order != null) onOrderUpdate(order)
                }
            }
    }

    private fun parseOrder(doc: com.google.firebase.firestore.DocumentSnapshot): Order? {
        return try {
            val id = doc.getString("id") ?: ""
            val customerId = doc.getString("customerId") ?: ""
            val status = doc.getString("status") ?: ""
            val cost = doc.getDouble("cost") ?: 0.0
            val distanceKm = doc.getDouble("distanceKm") ?: 0.0
            val size = doc.getString("size") ?: "Medium"
            val paymentMethod = doc.getString("paymentMethod") ?: "Cash"
            val isPaid = doc.getBoolean("isPaid") ?: false
            val driverId = doc.getString("driverId")
            val scheduledTime = doc.getLong("scheduledTime")
            
            val pickupMap = doc.get("pickup") as? Map<String, Any>
            val pickup = Location(
                lat = pickupMap?.get("lat") as? Double ?: 0.0,
                lng = pickupMap?.get("lng") as? Double ?: 0.0,
                address = pickupMap?.get("address") as? String ?: ""
            )

            val dropoffMap = doc.get("dropoff") as? Map<String, Any>
            val dropoff = Location(
                lat = dropoffMap?.get("lat") as? Double ?: 0.0,
                lng = dropoffMap?.get("lng") as? Double ?: 0.0,
                address = dropoffMap?.get("address") as? String ?: ""
            )
            
            // Extract Driver Location if available
            // We don't store it in the Order model for listing, but we need it for tracking
            // Use a transient property or new model? For MVP, let's keep Order clean but exposing it might be tricky.
            // Let's rely on getOrderUpdates returning the Order, AND let's modify Order model to include driverLoc?
            // Actually, modifying model is safer. Let's do that in a separate step or assume it exists.
            // Wait, I need to update Order.kt first to allow driverLoc field.
            
            // Re-reading file showed I missed modifying Order.kt. I will do it next.
            // For now, let's return Order. 

            val driverLocMap = doc.get("driverLoc") as? Map<String, Any>
            val driverLoc = if (driverLocMap != null) {
                Location(
                    lat = driverLocMap["lat"] as? Double ?: 0.0,
                    lng = driverLocMap["lng"] as? Double ?: 0.0,
                    address = ""
                )
            } else null

            Order(
                id = id,
                customerId = customerId,
                status = status,
                cost = cost,
                distanceKm = distanceKm,
                pickup = pickup,
                dropoff = dropoff,
                size = size,
                paymentMethod = paymentMethod,
                isPaid = isPaid,
                driverId = driverId,
                driverLoc = driverLoc,
                scheduledTime = scheduledTime
            )
        } catch (e: Exception) {
            null
        }
    }
}
