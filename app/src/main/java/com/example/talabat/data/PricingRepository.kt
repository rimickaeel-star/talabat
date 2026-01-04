package com.example.talabat.data

import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.tasks.await

class PricingRepository {
    private val db = FirebaseFirestore.getInstance()

    suspend fun getCostPerKm(): Double {
        return try {
            val snapshot = db.collection("config").document("pricing").get().await()
            snapshot.getDouble("costPerKm") ?: 2.0 // Default to 2.0 if not found
        } catch (e: Exception) {
            2.0 // Fallback
        }
    }
}
