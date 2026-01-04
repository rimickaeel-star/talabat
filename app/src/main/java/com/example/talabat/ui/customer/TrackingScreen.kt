package com.example.talabat.ui.customer

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Email
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.talabat.data.OrderRepository
import com.example.talabat.model.Order
import com.example.talabat.ui.common.ChatScreen
import com.example.talabat.ui.theme.TalabatOrange
import com.example.talabat.utils.NotificationHelper
import com.google.android.gms.maps.model.CameraPosition
import com.google.android.gms.maps.model.LatLng
import com.google.maps.android.compose.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TrackingScreen(orderId: String, onBack: () -> Unit) {
    val context = LocalContext.current
    val repo = remember { OrderRepository() }
    var order by remember { mutableStateOf<Order?>(null) }
    var showChat by remember { mutableStateOf(false) }
    
    // Notifications
    val notificationHelper = remember { NotificationHelper(context) }
    var lastStatus by remember { mutableStateOf("") }
    
    // Listen for real-time updates
    DisposableEffect(orderId) {
        val registration = repo.getOrderUpdates(orderId) { updatedOrder ->
            if (lastStatus.isNotEmpty() && updatedOrder.status != lastStatus) {
                notificationHelper.showNotification("Order Update", "Your order is now ${updatedOrder.status}")
            }
            lastStatus = updatedOrder.status
            order = updatedOrder
        }
        onDispose { registration.remove() }
    }
    
    if (showChat) {
        ChatScreen(orderId = orderId, onBack = { showChat = false })
        return
    }

    Scaffold(
        topBar = {
            TopAppBar(title = { Text("Tracking Order") }, navigationIcon = {
                Button(onClick = onBack) { Text("Back") }
            }, actions = {
                IconButton(onClick = { showChat = true }) {
                    Icon(Icons.Default.Email, "Chat")
                }
            })
        }
    ) { padding ->
        if (order == null) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
        } else {
            val currentOrder = order!!
            Column(Modifier.padding(padding).fillMaxSize()) {
                
                // Map Section
                Box(Modifier.weight(1f)) {
                    val driverLoc = currentOrder.driverLoc
                    val dropoff = currentOrder.dropoff
                    
                    val cameraPositionState = rememberCameraPositionState {
                        position = CameraPosition.fromLatLngZoom(LatLng(dropoff.lat, dropoff.lng), 14f)
                    }
                    
                    GoogleMap(
                        modifier = Modifier.fillMaxSize(),
                        cameraPositionState = cameraPositionState
                    ) {
                        // Dropoff Marker
                        Marker(
                            state = MarkerState(position = LatLng(dropoff.lat, dropoff.lng)),
                            title = "Your Location",
                            icon = com.google.android.gms.maps.model.BitmapDescriptorFactory.defaultMarker(com.google.android.gms.maps.model.BitmapDescriptorFactory.HUE_RED)
                        )
                        
                        // Driver Marker
                        if (driverLoc != null && driverLoc.lat != 0.0) {
                            Marker(
                                state = MarkerState(position = LatLng(driverLoc.lat, driverLoc.lng)),
                                title = "Driver",
                                icon = com.google.android.gms.maps.model.BitmapDescriptorFactory.defaultMarker(com.google.android.gms.maps.model.BitmapDescriptorFactory.HUE_AZURE)
                            )
                        }
                    }
                    
                    // Status Overlay
                    Box(
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .padding(16.dp)
                            .fillMaxWidth()
                            .background(Color.White, RoundedCornerShape(16.dp))
                            .padding(16.dp)
                    ) {
                        Column {
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                Text("Status: ${currentOrder.status}", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, color = TalabatOrange)
                                Button(onClick = { showChat = true }) { Text("Chat Driver") }
                            }
                            Spacer(Modifier.height(8.dp))
                            if (currentOrder.status == "PickedUp") {
                                Text("Driver is on the way!", style = MaterialTheme.typography.bodyMedium)
                            } else if (currentOrder.status == "Accepted") {
                                Text("Driver is heading to restaurant.", style = MaterialTheme.typography.bodyMedium)
                            } else {
                                Text("Waiting for updates...", style = MaterialTheme.typography.bodyMedium)
                            }
                        }
                    }
                }
            }
        }
    }
}
