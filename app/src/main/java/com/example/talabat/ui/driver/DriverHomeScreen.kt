package com.example.talabat.ui.driver

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.example.talabat.data.OrderRepository
import com.example.talabat.model.Order
import com.google.firebase.auth.FirebaseAuth

@Composable
fun DriverHomeScreen() {
    var isOnline by remember { mutableStateOf(false) }
    var availableOrders by remember { mutableStateOf<List<Order>>(emptyList()) }
    var lastError by remember { mutableStateOf<String?>(null) }
    
    val repo = remember { OrderRepository() }
    
    // Listen for orders when Online
    DisposableEffect(isOnline) {
        if (isOnline) {
            val registration = repo.listenToPendingOrders(
                onOrdersUpdate = { orders ->
                    availableOrders = orders
                    lastError = null
                },
                onError = { e ->
                    lastError = "Error fetching orders: ${e.message}"
                }
            )
            onDispose { registration.remove() }
        } else {
            availableOrders = emptyList()
            onDispose { }
        }
    }

    Column(modifier = Modifier.fillMaxSize().padding(16.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("Driver Dashboard", style = MaterialTheme.typography.headlineMedium)
            Switch(
                checked = isOnline,
                onCheckedChange = { isOnline = it }
            )
        }
        Text(if (isOnline) "Status: Online 🟢" else "Status: Offline 🔴")
        
        Spacer(modifier = Modifier.height(16.dp))
        
        lastError?.let {
            Text(text = it, color = Color.Red)
            Spacer(modifier = Modifier.height(8.dp))
        }

        if (isOnline && availableOrders.isEmpty()) {
            Box(modifier = Modifier.fillMaxSize().weight(1f), contentAlignment = Alignment.Center) {
                Text("No pending orders nearby...")
            }
        } else {
            LazyColumn(modifier = Modifier.weight(1f)) {
                items(availableOrders) { order ->
                    OrderCard(order = order, onAccept = {
                        val driverId = FirebaseAuth.getInstance().currentUser?.uid ?: "driver_demo"
                        repo.updateOrderStatus(
                            docId = order.id, 
                            newStatus = "Accepted",
                            driverId = driverId,
                            onSuccess = { /* Removed from list automatically by listener */ },
                            onFailure = { lastError = "Failed to accept: ${it.message}" }
                        )
                    })
                    Spacer(modifier = Modifier.height(8.dp))
                }
            }
        }
    }
}

@Composable
fun OrderCard(order: Order, onAccept: () -> Unit) {
    Card(
        elevation = CardDefaults.cardElevation(defaultElevation = 4.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text("Order #${order.id.take(8)}", style = MaterialTheme.typography.titleMedium)
            Spacer(modifier = Modifier.height(4.dp))
            Text("From: ${order.pickup.address}")
            Text("To: ${order.dropoff.address}")
            Spacer(modifier = Modifier.height(8.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text("Earn: $${order.cost}", style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.primary)
                Text("${"%.1f".format(order.distanceKm)} km")
            }
            Spacer(modifier = Modifier.height(12.dp))
            Button(onClick = onAccept, modifier = Modifier.fillMaxWidth()) {
                Text("Accept Order")
            }
        }
    }
}
