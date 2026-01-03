package com.example.talabat.ui.customer

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.talabat.data.OrderRepository
import com.example.talabat.model.Location
import com.example.talabat.model.Order
import com.example.talabat.utils.DistanceCalculator
import kotlin.random.Random
import java.util.UUID

@Composable
fun CustomerHomeScreen() {
    // State for inputs
    var pickupAddress by remember { mutableStateOf("") }
    var dropoffAddress by remember { mutableStateOf("") }
    var selectedSize by remember { mutableStateOf("Medium") }
    
    // Mock coordinates for demo (in real app, use Geocoder or Map click)
    var pickupLat by remember { mutableStateOf(30.0444) } // Example: Cairo
    var pickupLng by remember { mutableStateOf(31.2357) }
    var dropoffLat by remember { mutableStateOf(30.0500) }
    var dropoffLng by remember { mutableStateOf(31.2400) }

    // Calculated values
    var distance by remember { mutableStateOf(0.0) }
    var cost by remember { mutableStateOf(0.0) }
    var showConfirmation by remember { mutableStateOf(false) }
    
    // Order Status
    var orderStatus by remember { mutableStateOf("") }

    // Logic to calculate
    fun calculate() {
        // Randomize slightly for demo effect if addresses change
        if (pickupAddress.isNotEmpty() && dropoffAddress.isNotEmpty()) {
             val offset = 0.01 * Random.nextDouble()
             dropoffLat += offset 
        }
        
        distance = DistanceCalculator.calculateDistance(pickupLat, pickupLng, dropoffLat, dropoffLng)
        cost = DistanceCalculator.calculateCost(distance, selectedSize)
    }

    fun placeOrder() {
        val repo = OrderRepository()
        val order = Order(
            id = UUID.randomUUID().toString(),
            customerId = "temp-user-id", // formatted from Auth
            pickup = Location(pickupLat, pickupLng, pickupAddress),
            dropoff = Location(dropoffLat, dropoffLng, dropoffAddress),
            size = selectedSize,
            distanceKm = distance,
            cost = cost
        )
        
        try {
            repo.createOrder(
                order, 
                onSuccess = { 
                    orderStatus = "Success! Order sent to drivers."
                    showConfirmation = true 
                },
                onFailure = { 
                    orderStatus = "Error: ${it.message}. (Did you add google-services.json?)"
                    showConfirmation = true
                }
            )
        } catch (e: Exception) {
             orderStatus = "Error: ${e.message}. (Did you add google-services.json?)"
             showConfirmation = true
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp)
            .verticalScroll(rememberScrollState())
    ) {
        Text("Create New Order", style = MaterialTheme.typography.headlineMedium)
        
        Spacer(modifier = Modifier.height(16.dp))
        
        OutlinedTextField(
            value = pickupAddress,
            onValueChange = { pickupAddress = it },
            label = { Text("Pickup Address") },
            modifier = Modifier.fillMaxWidth()
        )
        
        Spacer(modifier = Modifier.height(8.dp))
        
        OutlinedTextField(
            value = dropoffAddress,
            onValueChange = { dropoffAddress = it },
            label = { Text("Dropoff Address") },
            modifier = Modifier.fillMaxWidth()
        )
        
        Spacer(modifier = Modifier.height(16.dp))
        Text("Package Size:")
        Row {
            listOf("Small", "Medium", "Large").forEach { size ->
                Row(verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
                    RadioButton(
                        selected = (selectedSize == size),
                        onClick = { selectedSize = size }
                    )
                    Text(size)
                }
                Spacer(modifier = Modifier.width(8.dp))
            }
        }

        Spacer(modifier = Modifier.height(16.dp))
        
        Button(
            onClick = { calculate() },
            modifier = Modifier.fillMaxWidth()
        ) {
            Text("Calculate Price")
        }
        
        if (distance > 0) {
            Spacer(modifier = Modifier.height(24.dp))
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text("Est. Distance: %.2f km".format(distance))
                    Text("Est. Cost: $%.2f".format(cost), style = MaterialTheme.typography.titleLarge)
                    
                    Spacer(modifier = Modifier.height(16.dp))
                    Button(onClick = { placeOrder() }) {
                        Text("Place Order Now")
                    }
                }
            }
        }
        
        if (showConfirmation) {
            AlertDialog(
                onDismissRequest = { showConfirmation = false },
                title = { Text("Order Status") },
                text = { Text(orderStatus) },
                confirmButton = {
                    Button(onClick = { showConfirmation = false }) {
                        Text("OK")
                    }
                }
            )
        }
    }
}

