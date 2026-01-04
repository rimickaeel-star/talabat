package com.example.talabat.ui.driver

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Email
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.talabat.data.AuthRepository
import com.example.talabat.data.OrderRepository
import com.example.talabat.model.Order
import com.example.talabat.ui.common.ChatScreen
import com.example.talabat.ui.theme.TalabatGray
import com.example.talabat.ui.theme.TalabatOrange
import com.example.talabat.ui.theme.TalabatSurface

@Composable
fun DriverHomeScreen() {
    val repo = remember { OrderRepository() }
    val authRepo = remember { AuthRepository() }
    val driverId = authRepo.getCurrentUser()?.uid ?: ""
    
    var selectedTab by remember { mutableStateOf(0) }
    var availableOrders by remember { mutableStateOf<List<Order>>(emptyList()) }
    var myOrders by remember { mutableStateOf<List<Order>>(emptyList()) }
    var errorMsg by remember { mutableStateOf<String?>(null) }
    
    var showChatOrderId by remember { mutableStateOf<String?>(null) }
    
    // Listeners
    DisposableEffect(Unit) {
        val availableRegistration = repo.getAvailableOrders(
            onOrdersUpdate = { availableOrders = it },
            onError = { errorMsg = it.message }
        )
        val myOrdersRegistration = repo.getDriverOrders(driverId,
            onOrdersUpdate = { myOrders = it.filter { order -> order.status != "Delivered" } },
            onError = { errorMsg = it.message }
        )
        
        onDispose {
            availableRegistration.remove()
            myOrdersRegistration.remove()
        }
    }

    if (showChatOrderId != null) {
        ChatScreen(orderId = showChatOrderId!!, onBack = { showChatOrderId = null })
        return
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        // Header
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(TalabatOrange)
                .padding(24.dp)
        ) {
            Column {
                Text("Driver Dashboard", color = Color.White, style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
                Text("Status: Online", color = Color.White.copy(alpha = 0.8f))
            }
        }

        // Tabs
        TabRow(
            selectedTabIndex = selectedTab,
            containerColor = TalabatSurface,
            contentColor = TalabatOrange
        ) {
            Tab(selected = selectedTab == 0, onClick = { selectedTab = 0 }, text = { Text("Available (${availableOrders.size})") })
            Tab(selected = selectedTab == 1, onClick = { selectedTab = 1 }, text = { Text("Active (${myOrders.size})") })
        }

        // Content
        if (errorMsg != null) {
            Text(text = "Error: $errorMsg", color = Color.Red, modifier = Modifier.padding(16.dp))
        }
        
        LazyColumn(
            contentPadding = PaddingValues(16.dp),
            modifier = Modifier.fillMaxSize()
        ) {
            val listToShow = if (selectedTab == 0) availableOrders else myOrders
            
            if (listToShow.isEmpty()) {
                item {
                    Box(modifier = Modifier.fillParentMaxSize(), contentAlignment = Alignment.Center) {
                        Text("No orders found", color = TalabatGray)
                    }
                }
            } else {
                items(listToShow) { order ->
                    DriverOrderCard(
                        order = order,
                        isMyOrder = selectedTab == 1,
                        onAccept = {
                             repo.acceptOrder(order.id, driverId, {}, { errorMsg = it.message })
                        },
                        onUpdateStatus = { newStatus ->
                             repo.updateStatus(order.id, newStatus, {}, { errorMsg = it.message })
                        },
                        onChat = {
                            showChatOrderId = order.id
                        }
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                }
            }
        }
    }
}

@Composable
fun DriverOrderCard(
    order: Order, 
    isMyOrder: Boolean, 
    onAccept: () -> Unit, 
    onUpdateStatus: (String) -> Unit,
    onChat: () -> Unit
) {
    Card(
        colors = CardDefaults.cardColors(containerColor = TalabatSurface),
        elevation = CardDefaults.cardElevation(defaultElevation = 4.dp),
        shape = RoundedCornerShape(12.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            // Header: ID and Cost
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text("Order #${order.id.take(5)}", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                Text("$${order.cost}", style = MaterialTheme.typography.titleLarge, color = TalabatOrange, fontWeight = FontWeight.Bold)
            }
            if (order.scheduledTime != null && order.scheduledTime > 0) {
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "Scheduled: ${java.text.SimpleDateFormat("dd/MM HH:mm").format(java.util.Date(order.scheduledTime))}",
                    color = Color.Blue,
                    fontWeight = FontWeight.Bold,
                    style = MaterialTheme.typography.bodyMedium
                )
            }
            Spacer(modifier = Modifier.height(8.dp))
            
            // Locations
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("PICKUP:", style = MaterialTheme.typography.labelSmall, color = TalabatGray)
                Spacer(modifier = Modifier.width(8.dp))
                Text(order.pickup.address.take(30), style = MaterialTheme.typography.bodyMedium, maxLines = 1)
            }
            Spacer(modifier = Modifier.height(4.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("DROP:", style = MaterialTheme.typography.labelSmall, color = TalabatGray)
                Spacer(modifier = Modifier.width(8.dp))
                Text(order.dropoff.address.take(30), style = MaterialTheme.typography.bodyMedium, maxLines = 1)
            }
            
            Spacer(modifier = Modifier.height(16.dp))
            
            // Payment Info & Chat
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Column {
                    Text(text = "Payment: ", style = MaterialTheme.typography.bodyMedium, color = TalabatGray)
                    Text(text = "${order.paymentMethod} (${if(order.isPaid) "PAID" else "Not Paid"})", fontWeight = FontWeight.SemiBold, color = if(order.isPaid) Color.Green else Color.Red)
                }
                
                if (isMyOrder) {
                    IconButton(onClick = onChat) {
                        Icon(Icons.Default.Email, contentDescription = "Chat", tint = TalabatOrange)
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Actions
            if (!isMyOrder) {
                Button(
                    onClick = onAccept,
                    modifier = Modifier.fillMaxWidth(),
                    colors = ButtonDefaults.buttonColors(containerColor = TalabatOrange),
                    shape = RoundedCornerShape(8.dp)
                ) {
                    Text("Accept Order")
                }
            } else {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    if (order.status == "Accepted") {
                        Button(
                            onClick = { onUpdateStatus("PickedUp") },
                            modifier = Modifier.weight(1f),
                            colors = ButtonDefaults.buttonColors(containerColor = TalabatOrange),
                            shape = RoundedCornerShape(8.dp)
                        ) {
                            Text("Confirm Pickup")
                        }
                    } else if (order.status == "PickedUp") {
                        Button(
                            onClick = { onUpdateStatus("Delivered") },
                            modifier = Modifier.weight(1f),
                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF2ECC71)), // Green
                            shape = RoundedCornerShape(8.dp)
                        ) {
                            Text("Complete Delivery")
                        }
                    }
                }
            }
        }
    }
}
