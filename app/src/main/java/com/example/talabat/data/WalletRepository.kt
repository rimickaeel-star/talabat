package com.example.talabat.data

import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.tasks.await
import java.util.Date

data class Transaction(
    val id: String = "",
    val type: String = "", // "TopUp" or "Payment"
    val amount: Double = 0.0,
    val date: Date = Date()
)

class WalletRepository {
    private val db = FirebaseFirestore.getInstance()

    suspend fun getBalance(userId: String): Double {
        return try {
            val snapshot = db.collection("users").document(userId).get().await()
            snapshot.getDouble("balance") ?: 0.0
        } catch (e: Exception) {
            0.0
        }
    }

    suspend fun topUp(userId: String, amount: Double) {
        val userRef = db.collection("users").document(userId)
        db.runTransaction { transaction ->
            val snapshot = transaction.get(userRef)
            val currentBalance = snapshot.getDouble("balance") ?: 0.0
            val newBalance = currentBalance + amount
            transaction.set(userRef, mapOf("balance" to newBalance), com.google.firebase.firestore.SetOptions.merge())
            
            // Add transaction record
            val transRef = userRef.collection("transactions").document()
            transaction.set(transRef, Transaction(
                id = transRef.id,
                type = "TopUp",
                amount = amount,
                date = Date()
            ))
        }.await()
    }

    suspend fun pay(userId: String, amount: Double): Boolean {
        val userRef = db.collection("users").document(userId)
        return try {
            db.runTransaction { transaction ->
                val snapshot = transaction.get(userRef)
                val currentBalance = snapshot.getDouble("balance") ?: 0.0
                if (currentBalance >= amount) {
                    val newBalance = currentBalance - amount
                    transaction.update(userRef, "balance", newBalance)
                     // Add transaction record
                    val transRef = userRef.collection("transactions").document()
                    transaction.set(transRef, Transaction(
                        id = transRef.id,
                        type = "Payment",
                        amount = amount,
                        date = Date()
                    ))
                    true
                } else {
                    false
                }
            }.await()
        } catch (e: Exception) {
            false
        }
    }
    
    suspend fun getTransactions(userId: String): List<Transaction> {
         return try {
            val snapshot = db.collection("users").document(userId)
                .collection("transactions")
                .orderBy("date", com.google.firebase.firestore.Query.Direction.DESCENDING)
                .get().await()
            snapshot.toObjects(Transaction::class.java)
        } catch (e: Exception) {
            emptyList()
        }
    }
}
