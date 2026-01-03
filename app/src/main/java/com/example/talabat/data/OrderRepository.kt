package com.example.talabat.data

import com.example.talabat.model.Order
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.ListenerRegistration
import com.example.talabat.model.Location

class OrderRepository {
    private val db = FirebaseFirestore.getInstance()
    
    fun createOrder(order: Order, onSuccess: () -> Unit, onFailure: (Exception) -> Unit) {
        // In a real app we would use data classes directly if configured with Proguard/Annotations
        // For safety/ MVP, map manually or use the object.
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
            "timestamp" to order.timestamp
        )

        db.collection("orders")
            .add(orderMap)
            .addOnSuccessListener { onSuccess() }
            .addOnFailureListener { onFailure(it) }
    }

    fun listenToPendingOrders(onOrdersUpdate: (List<Order>) -> Unit, onError: (Exception) -> Unit): ListenerRegistration {
        return db.collection("orders")
            .whereEqualTo("status", "Pending")
            .addSnapshotListener { snapshot, e ->
                if (e != null) {
                    onError(e)
                    return@addSnapshotListener
                }
                
                val orders = snapshot?.documents?.mapNotNull { doc ->
                    try {
                        val id = doc.getString("id") ?: ""
                        val customerId = doc.getString("customerId") ?: ""
                        val status = doc.getString("status") ?: ""
                        val cost = doc.getDouble("cost") ?: 0.0
                        val distanceKm = doc.getDouble("distanceKm") ?: 0.0
                        val size = doc.getString("size") ?: "Medium"
                        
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

                        Order(
                            id = id,
                            customerId = customerId,
                            status = status,
                            cost = cost,
                            distanceKm = distanceKm,
                            pickup = pickup,
                            dropoff = dropoff,
                            size = size
                        )
                    } catch (e: Exception) {
                        null
                    }
                } ?: emptyList()
                
                onOrdersUpdate(orders)
            }
    }

    fun updateOrderStatus(docId: String, newStatus: String, driverId: String, onSuccess: () -> Unit, onFailure: (Exception) -> Unit) {
        // Warning: In createOrder we used .add(orderMap) which creates a random Doc ID, 
        // but stored 'id' inside the map. Usually we need the Doc ID to update.
        // For this MVP, we will query by the internal ID or just hope we can get the document ID from the snapshot.
        // Update: In listenToPendingOrders, we mapped from 'doc'. We should probably store the Firestore Document ID too.
        // To keep it simple, let's query where 'id' == order.id if we don't have the doc id, 
        // OR better: In createOrder, let's set the document ID to match the Order ID for easier access.
        
        db.collection("orders").whereEqualTo("id", docId).get()
            .addOnSuccessListener { documents ->
                for (document in documents) {
                    db.collection("orders").document(document.id)
                        .update(mapOf(
                            "status" to newStatus,
                            "driverId" to driverId
                        ))
                        .addOnSuccessListener { onSuccess() }
                        .addOnFailureListener { onFailure(it) }
                }
            }
            .addOnFailureListener { onFailure(it) }
    }
}
