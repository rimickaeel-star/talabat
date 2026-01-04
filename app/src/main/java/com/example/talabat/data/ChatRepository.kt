package com.example.talabat.data

import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.ListenerRegistration
import com.google.firebase.firestore.Query
import java.util.Date

data class ChatMessage(
    val id: String = "",
    val senderId: String = "",
    val text: String = "",
    val timestamp: Long = System.currentTimeMillis()
)

class ChatRepository {
    private val db = FirebaseFirestore.getInstance()

    fun sendMessage(orderId: String, message: ChatMessage, onSuccess: () -> Unit, onFailure: (Exception) -> Unit) {
        val ref = db.collection("orders").document(orderId).collection("messages").document()
        val msgWithId = message.copy(id = ref.id)
        ref.set(msgWithId)
            .addOnSuccessListener { onSuccess() }
            .addOnFailureListener { onFailure(it) }
    }

    fun getMessages(orderId: String, onMessagesUpdate: (List<ChatMessage>) -> Unit): ListenerRegistration {
        return db.collection("orders").document(orderId).collection("messages")
            .orderBy("timestamp", Query.Direction.ASCENDING)
            .addSnapshotListener { snapshot, e ->
                if (e != null) return@addSnapshotListener
                val messages = snapshot?.toObjects(ChatMessage::class.java) ?: emptyList()
                onMessagesUpdate(messages)
            }
    }
}
